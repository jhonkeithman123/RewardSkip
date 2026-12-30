package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

public class FusionAdHook extends BaseHook {
    public FusionAdHook(Context context) {
        super(context);
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected void runHook() throws Throwable {
        this.claza = findClass("com.leyou.fusionsdk.FusionAdSDK");
        this.clazb = findClass("com.leyou.fusionsdk.ads.rewardvideo.RewardVideoAdListener");
        if (this.claza == null || this.clazb == null) {
            return;
        }
        XposedBridge.hookAllMethods(this.claza, "loadRewardVideoAd", new XC_MethodHook() {
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                for (Object obj : methodHookParam.args) {
                    if (FusionAdHook.this.clazb.isInstance(obj)) {
                        FusionAdHook.this.callMethod(obj, "onReward", "");
                        FusionAdHook.this.log("Fusion - reward granted");
                        methodHookParam.setResult((Object) null);
                        return;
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
