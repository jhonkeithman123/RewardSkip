package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import java.lang.reflect.Method;

public class UnityAdHook2 extends UnityAdHook1 {
    public UnityAdHook2(Context context) {
        super(context);
    }

    @Override // dev.jhonkeithman123.skipreward.hook.UnityAdHook1, dev.jhonkeithman123.skipreward.hook.BaseHook
    protected void runHook() throws Throwable {
        this.claza = findClass("com.unity3d.ads.UnityAds");
        this.clazb = findClass("com.unity3d.ads.IUnityAdsShowListener");
        Method openMethod = getOpenMethod();
        if (this.claza == null || this.clazb == null || openMethod == null || !getFakeEnum("com.unity3d.ads.UnityAds$UnityAdsShowCompletionState")) {
            return;
        }
        XposedBridge.hookAllMethods(this.claza, "show", new XC_MethodHook() {
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                for (Object obj : methodHookParam.args) {
                    if (UnityAdHook2.this.clazb.isInstance(obj)) {
                        UnityAdHook2.this.listener = obj;
                        return;
                    }
                }
            }
        });
        XposedBridge.hookMethod(openMethod, new XC_MethodHook() {
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                if (UnityAdHook2.this.listener == null) {
                    return;
                }
                for (int i = 0; i < methodHookParam.args.length - 1; i++) {
                    if (methodHookParam.args[i] instanceof Boolean) {
                        int i2 = i + 1;
                        if ((methodHookParam.args[i2] instanceof Boolean) && ((Boolean) methodHookParam.args[i]).booleanValue() && !((Boolean) methodHookParam.args[i2]).booleanValue()) {
                            UnityAdHook2.this.callMethod(UnityAdHook2.this.listener, "onUnityAdsShowStart", "rewardedVideo");
                            UnityAdHook2.this.callMethod(UnityAdHook2.this.listener, "onUnityAdsShowComplete", "rewardedVideo", UnityAdHook2.this.fakeEnum);
                            if (methodHookParam.args[0] instanceof Integer) {
                                methodHookParam.args[0] = null;
                            }
                            UnityAdHook2.this.log("UnityAd2 - reward granted");
                        }
                    }
                }
            }
        });
    }
}
