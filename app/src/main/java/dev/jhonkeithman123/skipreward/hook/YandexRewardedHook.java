package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Hooks Yandex Ads RewardedAd (com.yandex.mobile.ads.rewarded). */
public class YandexRewardedHook extends BaseHook {
    private final Map<Object, Object> adToListeners = new ConcurrentHashMap<Object, Object>();
    private boolean observe;

    public YandexRewardedHook(Context context) {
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

    private Object makeReward(final Class<?> rewardClass) {
        return Proxy.newProxyInstance(rewardClass.getClassLoader(), new Class<?>[]{rewardClass},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if ("getType".equals(method.getName())) return "reward";
                        if ("getAmount".equals(method.getName())) return Integer.valueOf(1);
                        if ("toString".equals(method.getName())) return "RewardSkipReward";
                        if ("hashCode".equals(method.getName())) return Integer.valueOf(1);
                        if ("equals".equals(method.getName())) return Boolean.valueOf(proxy == args[0]);
                        return null;
                    }
                });
    }

    @Override
    protected void runHook() throws Throwable {
        final Class<?> loader = findClass("com.yandex.mobile.ads.rewarded.RewardedAdLoader");
        final Class<?> loadListener = findClass("com.yandex.mobile.ads.rewarded.RewardedAdLoadListener");
        final Class<?> rewarded = findClass("com.yandex.mobile.ads.rewarded.RewardedAd");
        final Class<?> eventListener = findClass("com.yandex.mobile.ads.rewarded.RewardedAdEventListener");
        final Class<?> rewardClass = findClass("com.yandex.mobile.ads.rewarded.Reward");
        if (loader == null || loadListener == null || rewarded == null || eventListener == null || rewardClass == null) {
            return;
        }
        this.observe = observeMode();

        XposedBridge.hookAllMethods(loader, "loadAd", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                Object[] args = param.args;
                if (args == null) return;
                for (int i = 0; i < args.length; i++) {
                    if (args[i] != null && loadListener.isInstance(args[i])
                            && !YandexRewardedHook.this.isHooked(args[i].getClass().getName() + "-yandex-load")) {
                        XposedBridge.hookAllMethods(args[i].getClass(), "onAdLoaded", new XC_MethodHook() {
                            @Override
                            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam loadParam) {
                                Object[] a = loadParam.args;
                                if (a == null || a.length < 1 || a[0] == null || !rewarded.isInstance(a[0])) {
                                    return;
                                }
                                final Object ad = a[0];
                                if (YandexRewardedHook.this.isHooked(ad.getClass().getName() + "-yandex-ad")) {
                                    return;
                                }
                                XposedBridge.hookAllMethods(ad.getClass(), "setAdEventListener", new XC_MethodHook() {
                                    @Override
                                    protected void beforeHookedMethod(XC_MethodHook.MethodHookParam p) {
                                        if (p.args != null && p.args.length > 0 && p.args[0] != null
                                                && eventListener.isInstance(p.args[0])) {
                                            YandexRewardedHook.this.adToListeners.put(ad, p.args[0]);
                                        }
                                    }
                                });
                                XposedBridge.hookAllMethods(ad.getClass(), "show", new XC_MethodHook() {
                                    @Override
                                    protected void beforeHookedMethod(XC_MethodHook.MethodHookParam showParam) {
                                        Object listener = YandexRewardedHook.this.adToListeners.get(ad);
                                        if (listener == null) return;
                                        if (YandexRewardedHook.this.observe) {
                                            XposedBridge.log("RewardSkip OBSERVE Yandex show @"
                                                    + (System.currentTimeMillis() % 1000000)
                                                    + " — ad NOT cancelled");
                                            return;
                                        }
                                        final Runnable fire = new Runnable() {
                                            @Override
                                            public void run() {
                                                YandexRewardedHook.this.callMethod(listener, "onAdShown");
                                                YandexRewardedHook.this.callMethod(listener, "onRewarded",
                                                        YandexRewardedHook.this.makeReward(rewardClass));
                                                YandexRewardedHook.this.callMethod(listener, "onAdDismissed");
                                            }
                                        };
                                        fire.run();
                                        YandexRewardedHook.this.armFailsafe("Yandex", fire);
                                        showParam.setResult(null);
                                        XposedBridge.log("RewardSkip: Yandex RewardedAd show cancelled | listener="
                                                + listener.getClass().getName());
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
