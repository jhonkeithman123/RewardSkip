package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

public class VungleAdHook extends BaseHook {
    public VungleAdHook(Context context) {
        super(context);
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected void runHook() throws Throwable {
        this.claza = findClass("com.vungle.warren.Vungle");
        this.clazb = findClass("com.vungle.warren.PlayAdCallback");
        if (this.claza == null || this.clazb == null) {
            return;
        }
        XposedBridge.hookAllMethods(this.claza, "playAd", new XC_MethodHook() {
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                String string = methodHookParam.args[0].toString();
                for (Object obj : methodHookParam.args) {
                    if (VungleAdHook.this.clazb.isInstance(obj)) {
                        VungleAdHook.this.callMethod(obj, "creativeId", string);
                        VungleAdHook.this.callMethod(obj, "onAdStart", string);
                        VungleAdHook.this.callMethod(obj, "onAdViewed", string);
                        VungleAdHook.this.callMethod(obj, "onAdRewarded", string);
                        VungleAdHook.this.callMethod(obj, "onAdEnd", string);
                        VungleAdHook.this.callMethod(obj, "onAdEnd", string, true, false);
                        methodHookParam.setResult((Object) null);
                        VungleAdHook.this.log("VungleAd - reward granted");
                    }
                }
            }
        });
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
