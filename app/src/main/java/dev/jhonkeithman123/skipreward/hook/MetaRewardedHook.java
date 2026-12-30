package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Hooks Meta Audience Network RewardedVideoAd. */
public class MetaRewardedHook extends BaseHook {
    private final Map<Object, Object> adToListeners = new ConcurrentHashMap<Object, Object>();
    private boolean observe;

    public MetaRewardedHook(Context context) {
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
        final Class<?> rewarded = findClass("com.facebook.ads.RewardedVideoAd");
        final Class<?> listenerClass = findClass("com.facebook.ads.RewardedVideoAdListener");
        if (rewarded == null || listenerClass == null) {
            return;
        }
        this.observe = observeMode();

        XposedBridge.hookAllMethods(rewarded, "buildLoadAdConfig", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) throws Throwable {
                final Object ad = param.thisObject;
                final Object builder = param.getResult();
                if (builder == null || this.isHooked(builder.getClass().getName() + "-meta-builder")) {
                    return;
                }
                XposedBridge.hookAllMethods(builder.getClass(), "withAdListener", new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(XC_MethodHook.MethodHookParam p) {
                        if (p.args != null && p.args.length > 0 && p.args[0] != null
                                && listenerClass.isInstance(p.args[0])) {
                            MetaRewardedHook.this.adToListeners.put(ad, p.args[0]);
                            if (MetaRewardedHook.this.observe) {
                                XposedBridge.log("RewardSkip OBSERVE Meta withAdListener "
                                        + p.args[0].getClass().getName());
                            }
                        }
                    }
                });
            }

            private boolean isHooked(String name) {
                return MetaRewardedHook.this.isHooked(name);
            }
        });

        XposedBridge.hookAllMethods(rewarded, "show", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                Object ad = param.thisObject;
                Object listener = MetaRewardedHook.this.adToListeners.get(ad);
                if (listener == null) {
                    return;
                }
                if (MetaRewardedHook.this.observe) {
                    XposedBridge.log("RewardSkip OBSERVE Meta show @" + (System.currentTimeMillis() % 1000000)
                            + " listener=" + listener.getClass().getName() + " — ad NOT cancelled");
                    return;
                }
                final Runnable fire = new Runnable() {
                    @Override
                    public void run() {
                        MetaRewardedHook.this.callMethod(listener, "onLoggingImpression", ad);
                        MetaRewardedHook.this.callMethod(listener, "onRewardedVideoCompleted");
                        MetaRewardedHook.this.callMethod(listener, "onRewardedVideoClosed");
                    }
                };
                fire.run();
                MetaRewardedHook.this.armFailsafe("Meta", fire);
                param.setResult(Boolean.TRUE);
                XposedBridge.log("RewardSkip: Meta RewardedVideoAd show cancelled | listener="
                        + listener.getClass().getName());
            }
        });
    }
}
