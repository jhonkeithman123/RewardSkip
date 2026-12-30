package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import java.lang.reflect.Method;

public class UnityAdHook1 extends BaseHook {
    protected Object fakeEnum;
    protected Object listener;

    public UnityAdHook1(Context context) {
        super(context);
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected void runHook() throws Throwable {
        this.claza = findClass("com.unity3d.ads.properties.AdsProperties");
        this.clazb = findClass("com.unity3d.ads.IUnityAdsListener");
        Method openMethod = getOpenMethod();
        if (this.claza == null || this.clazb == null || openMethod == null || !getFakeEnum("com.unity3d.ads.UnityAds$FinishState")) {
            return;
        }
        XC_MethodHook xC_MethodHook = new XC_MethodHook() {
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                for (Object obj : methodHookParam.args) {
                    if (UnityAdHook1.this.clazb.isInstance(obj)) {
                        UnityAdHook1.this.listener = obj;
                        return;
                    }
                }
            }
        };
        XposedBridge.hookAllMethods(this.claza, "setListener", xC_MethodHook);
        XposedBridge.hookAllMethods(this.claza, "addListener", xC_MethodHook);
        XposedBridge.hookMethod(openMethod, new XC_MethodHook() {
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                if (UnityAdHook1.this.listener == null) {
                    return;
                }
                for (int i = 0; i < methodHookParam.args.length - 1; i++) {
                    if (methodHookParam.args[i] instanceof Boolean) {
                        int i2 = i + 1;
                        if ((methodHookParam.args[i2] instanceof Boolean) && ((Boolean) methodHookParam.args[i]).booleanValue() && !((Boolean) methodHookParam.args[i2]).booleanValue()) {
                            UnityAdHook1.this.callMethod(UnityAdHook1.this.listener, "onUnityAdsReady", "rewardedVideo");
                            UnityAdHook1.this.callMethod(UnityAdHook1.this.listener, "onUnityAdsStart", "rewardedVideo");
                            UnityAdHook1.this.callMethod(UnityAdHook1.this.listener, "onUnityAdsFinish", "rewardedVideo", UnityAdHook1.this.fakeEnum);
                            if (methodHookParam.args[0] instanceof Integer) {
                                methodHookParam.args[0] = null;
                            }
                            UnityAdHook1.this.log("UnityAd1 - reward granted");
                        }
                    }
                }
            }
        });
    }

    protected boolean getFakeEnum(String str) {
        Class<?> clsFindClass = findClass(str);
        if (clsFindClass.isEnum()) {
            for (Object obj : clsFindClass.getEnumConstants()) {
                if ("COMPLETED".equals(obj.toString())) {
                    this.fakeEnum = obj;
                    return true;
                }
            }
        }
        return this.fakeEnum == null;
    }

    protected Method getOpenMethod() {
        Class<?> clsFindClass = findClass("com.unity3d.services.ads.api.AdUnit");
        Method method = null;
        if (clsFindClass == null) {
            return null;
        }
        for (Method method2 : clsFindClass.getDeclaredMethods()) {
            if ("open".equals(method2.getName()) && (method == null || method.getParameterTypes().length < method2.getParameterTypes().length)) {
                method = method2;
            }
        }
        return method;
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected boolean isTarget() {
        return true;
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected String targetPackageName() {
        return null;
    }
}
