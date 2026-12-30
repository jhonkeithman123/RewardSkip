package com.opencode.rewardskip.hook;

import android.content.Context;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/** Hooks the newer Google Mobile Ads (GMA) SDK RewardedAd. */
public class GmaRewardedHook extends BaseHook {
    private static final String REWARDED_AD = "com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd";
    private static final String LOAD_CALLBACK = "com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback";
    private static final String EARNED_LISTENER = "com.google.android.libraries.ads.mobile.sdk.rewarded.OnUserEarnedRewardListener";

    private boolean observe;

    public GmaRewardedHook(Context context) {
        super(context);
    }

    @Override
    protected boolean isTarget() {
        return true;
    }

    @Override
    protected String targetPackageName() {
        return null;
    }

    @Override
    protected void runHook() throws Throwable {
        final Class<?> rewardedAd = findClass(REWARDED_AD);
        final Class<?> loadCallback = findClass(LOAD_CALLBACK);
        final Class<?> earnedListener = findClass(EARNED_LISTENER);
        if (rewardedAd == null || loadCallback == null || earnedListener == null) {
            return;
        }
        this.observe = observeMode();
        if (this.observe) {
            XposedBridge.log("RewardSkip OBSERVE GMA ON for " + this.context.getPackageName());
        }

        XposedBridge.hookAllMethods(rewardedAd, "load", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) throws Throwable {
                Object[] args = param.args;
                if (args == null) {
                    return;
                }
                for (int i = 0; i < args.length; i++) {
                    if (args[i] != null && loadCallback.isInstance(args[i])
                            && !GmaRewardedHook.this.isHooked(args[i].getClass().getName() + "-gma-load")) {
                        XposedBridge.hookAllMethods(args[i].getClass(), "onAdLoaded", new XC_MethodHook() {
                            @Override
                            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam loadParam) {
                                Object[] a = loadParam.args;
                                if (a == null || a.length < 1 || a[0] == null || !rewardedAd.isInstance(a[0])) {
                                    return;
                                }
                                final Object ad = a[0];
                                String name = ad.getClass().getName();
                                if (GmaRewardedHook.this.isHooked(name + "-gma-show")) {
                                    return;
                                }
                                if (GmaRewardedHook.this.observe) {
                                    XposedBridge.log("RewardSkip OBSERVE GMA loaded " + name);
                                }
                                XposedBridge.hookAllMethods(ad.getClass(), "show", new XC_MethodHook() {
                                    @Override
                                    protected void beforeHookedMethod(XC_MethodHook.MethodHookParam showParam) {
                                        if (showParam.args == null || showParam.args.length < 2) {
                                            return;
                                        }
                                        Object listener = showParam.args[1];
                                        Object callback = GmaRewardedHook.this.callMethod(ad, "getAdEventCallback");
                                        Object reward = GmaRewardedHook.this.callMethod(ad, "getRewardItem");
                                        if (GmaRewardedHook.this.observe) {
                                            XposedBridge.log("RewardSkip OBSERVE GMA show @" + (System.currentTimeMillis() % 1000000)
                                                    + " callback=" + (callback == null ? "null" : callback.getClass().getName())
                                                    + " reward=" + reward + " — ad NOT cancelled");
                                            return;
                                        }
                                        if (callback == null) {
                                            return;
                                        }
                                        GmaRewardedHook.this.callMethod(callback, "onAdShowedFullScreenContent");
                                        GmaRewardedHook.this.callMethod(callback, "onAdImpression");
                                        if (reward != null && listener != null && earnedListener.isInstance(listener)) {
                                            GmaRewardedHook.this.callMethod(listener, "onUserEarnedReward", reward);
                                        }
                                        GmaRewardedHook.this.callMethod(callback, "onAdDismissedFullScreenContent");
                                        showParam.setResult(null);
                                        XposedBridge.log("RewardSkip: GMA RewardedAd show cancelled | reward=" + reward);
                                    }
                                });
                            }
                        });
                    }
                }
            }
        });
    }
}
