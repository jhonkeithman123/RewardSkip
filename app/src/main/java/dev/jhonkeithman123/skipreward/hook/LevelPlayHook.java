package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class LevelPlayHook extends BaseHook {
    private Object adInfo;
    private final Map<Object, Object> adInstanceToAdInfo;
    private final Map<Object, Object> adInstanceToListeners;
    private Object listener;
    private boolean observe;

    public LevelPlayHook(Context context) {
        super(context);
        this.adInstanceToListeners = new ConcurrentHashMap();
        this.adInstanceToAdInfo = new ConcurrentHashMap();
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected void runHook() throws Throwable {
        this.claza = findClass("com.unity3d.mediation.rewarded.LevelPlayRewardedAd");
        if (this.claza == null) {
            return;
        }
        this.observe = observeMode();
        if (this.observe) {
            XposedBridge.log("RewardSkip OBSERVE LevelPlay ON for " + this.context.getPackageName());
            XposedBridge.hookAllConstructors(this.claza, new XC_MethodHook() {
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                    XposedBridge.log("RewardSkip OBSERVE LevelPlayRewardedAd created @" + (System.currentTimeMillis() % 1000000) + " #" + System.identityHashCode(methodHookParam.thisObject));
                }
            });
        }
        XposedBridge.hookAllMethods(this.claza, "setListener", new XC_MethodHook() {
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                if (methodHookParam.args.length == 1) {
                    if (methodHookParam.args[0] == null) {
                        return;
                    }
                    Object obj = methodHookParam.args[0];
                    LevelPlayHook.this.listener = obj;
                    Object obj2 = methodHookParam.thisObject;
                    if (obj2 != null) {
                        LevelPlayHook.this.adInstanceToListeners.put(obj2, obj);
                    }
                    boolean zIsHooked = LevelPlayHook.this.isHooked(obj.getClass().getName() + "-lp");
                    if (LevelPlayHook.this.observe) {
                        XposedBridge.log("RewardSkip OBSERVE LP setListener @" + (System.currentTimeMillis() % 1000000) + " listener=" + obj.getClass().getName() + "#" + System.identityHashCode(obj) + " adInstance=#" + System.identityHashCode(obj2));
                    }
                    if (zIsHooked) {
                        return;
                    }
                    XposedBridge.hookAllMethods(obj.getClass(), "onAdLoaded", new XC_MethodHook() {
                        protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam2) throws Throwable {
                            if (methodHookParam2.args.length >= 1 && methodHookParam2.args[0] != null) {
                                LevelPlayHook.this.adInfo = methodHookParam2.args[0];
                                Object objAdInstanceFor = LevelPlayHook.this.adInstanceFor(methodHookParam2.thisObject);
                                if (objAdInstanceFor != null) {
                                    LevelPlayHook.this.adInstanceToAdInfo.put(objAdInstanceFor, methodHookParam2.args[0]);
                                }
                            }
                            if (LevelPlayHook.this.observe) {
                                LevelPlayHook.this.logCallback("onAdLoaded", methodHookParam2);
                            }
                        }
                    });
                    if (LevelPlayHook.this.observe) {
                        String[] strArr = {"onAdLoaded", "onAdLoadFailed", "onAdDisplayed", "onAdDisplayFailed", "onAdClosed", "onAdClicked", "onAdRewarded", "onRewarded", "onAdShowFailed", "onAdOpened"};
                        for (int i = 0; i < 10; i++) {
                            final String str = strArr[i];
                            XposedBridge.hookAllMethods(obj.getClass(), str, new XC_MethodHook() {
                                protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam2) throws Throwable {
                                    LevelPlayHook.this.logCallback(str, methodHookParam2);
                                }
                            });
                        }
                    }
                }
            }
        });
        XposedBridge.hookAllMethods(this.claza, "showAd", new XC_MethodHook() {
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                Object objCallMethod;
                Object obj = methodHookParam.thisObject;
                Object obj2 = LevelPlayHook.this.adInstanceToAdInfo.get(obj);
                if (obj2 != null) {
                    LevelPlayHook.this.adInfo = obj2;
                }
                Object obj3 = LevelPlayHook.this.adInstanceToListeners.get(obj);
                if (obj3 != null) {
                    LevelPlayHook.this.listener = obj3;
                }
                if (!LevelPlayHook.this.observe) {
                    if (LevelPlayHook.this.listener == null || LevelPlayHook.this.adInfo == null) {
                        return;
                    }
                    try {
                        objCallMethod = XposedHelpers.callMethod(methodHookParam.thisObject, "getReward", new Object[0]);
                    } catch (Throwable th) {
                        objCallMethod = null;
                    }
                    if (LevelPlayHook.this.delayedMode()) {
                        LevelPlayHook.this.delayedFinish(LevelPlayHook.this.listener, LevelPlayHook.this.adInfo, objCallMethod);
                        return;
                    }
                    LevelPlayHook.this.callMethod(LevelPlayHook.this.listener, "onAdDisplayed", LevelPlayHook.this.adInfo);
                    if (objCallMethod != null) {
                        LevelPlayHook.this.callMethod(LevelPlayHook.this.listener, "onAdRewarded", objCallMethod);
                    }
                    LevelPlayHook.this.callMethod(LevelPlayHook.this.listener, "onAdClosed", LevelPlayHook.this.adInfo);
                    methodHookParam.setResult((Object) null);
                    return;
                }
                XposedBridge.log("RewardSkip OBSERVE LP showAd @" + (System.currentTimeMillis() % 1000000) + " adInstance=#" + System.identityHashCode(obj) + " listener=" + (LevelPlayHook.this.listener == null ? "null" : LevelPlayHook.this.listener.getClass().getName() + "#" + System.identityHashCode(LevelPlayHook.this.listener)) + " — ad NOT cancelled");
            }
        });
    }

    public Object adInstanceFor(Object obj) {
        for (Map.Entry<Object, Object> entry : this.adInstanceToListeners.entrySet()) {
            if (entry.getValue() == obj) {
                return entry.getKey();
            }
        }
        return null;
    }

    public void logCallback(String str, XC_MethodHook.MethodHookParam methodHookParam) {
        StringBuilder sbAppend = new StringBuilder("RewardSkip OBSERVE LP ").append(str).append(" @").append(System.currentTimeMillis() % 1000000).append(" #").append(System.identityHashCode(methodHookParam.thisObject));
        Object[] objArr = methodHookParam.args;
        int length = objArr.length;
        for (int i = 0; i < length; i++) {
            Object obj = objArr[i];
            sbAppend.append(" | arg=").append(obj == null ? "null" : obj.getClass().getSimpleName());
        }
        XposedBridge.log(sbAppend.toString());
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
