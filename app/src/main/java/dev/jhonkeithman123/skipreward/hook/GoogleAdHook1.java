package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

public class GoogleAdHook1 extends BaseHook {
    private Class<?> clazc;
    private Object defReward;
    private Object listener;

    public GoogleAdHook1(Context context) {
        super(context);
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected void runHook() throws Throwable {
        try {
            this.defReward = findClass("com.google.android.gms.ads.rewarded.RewardItem").getDeclaredField("DEFAULT_REWARD").get(null);
            this.claza = findClass("com.google.android.gms.ads.rewarded.RewardedAd");
            this.clazb = findClass("com.google.android.gms.ads.rewarded.RewardedAdLoadCallback");
            this.clazc = findClass("com.google.android.gms.ads.OnUserEarnedRewardListener");
            if (this.claza == null || this.clazb == null || this.clazc == null) {
                return;
            }
            XposedBridge.hookAllMethods(this.claza, "load", new AnonymousClass1());
        } catch (Throwable th) {
        }
    }

    class AnonymousClass1 extends XC_MethodHook {
        AnonymousClass1() {
        }

        protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
            for (Object obj : methodHookParam.args) {
                if (GoogleAdHook1.this.clazb.isInstance(obj) && !GoogleAdHook1.this.isHooked(obj.getClass().getName())) {
                    XposedBridge.hookAllMethods(obj.getClass(), "onAdLoaded", new XC_MethodHook() {
                        protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam2) throws Throwable {
                            if (methodHookParam2.args.length == 0 || methodHookParam2.args[0] == null) {
                                return;
                            }
                            Class<?> cls = methodHookParam2.args[0].getClass();
                            if (GoogleAdHook1.this.isHooked(cls.getName())) {
                                return;
                            }
                            XposedBridge.hookAllMethods(cls, "setFullScreenContentCallback", new XC_MethodHook() {
                                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam3) throws Throwable {
                                    if (methodHookParam3.args.length == 1 && methodHookParam3.args[0] != null) {
                                        GoogleAdHook1.this.listener = methodHookParam3.args[0];
                                    }
                                }
                            });
                            XposedBridge.hookAllMethods(cls, "show", new XC_MethodHook() {
                                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam3) throws Throwable {
                                    if (GoogleAdHook1.this.listener != null) {
                                        for (Object obj2 : methodHookParam3.args) {
                                            if (GoogleAdHook1.this.clazc.isInstance(obj2)) {
                                                GoogleAdHook1.this.callMethod(GoogleAdHook1.this.listener, "onAdShowedFullScreenContent", new Object[0]);
                                                GoogleAdHook1.this.callMethod(obj2, "onUserEarnedReward", GoogleAdHook1.this.defReward);
                                                GoogleAdHook1.this.callMethod(GoogleAdHook1.this.listener, "onAdDismissedFullScreenContent", new Object[0]);
                                                methodHookParam3.setResult((Object) null);
                                                GoogleAdHook1.this.log("GoogleAd1 - reward granted");
                                            }
                                        }
                                    }
                                }
                            });
                        }
                    });
                    return;
                }
            }
        }
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected String targetPackageName() {
        return null;
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected boolean isTarget() {
        return true;
    }
}
