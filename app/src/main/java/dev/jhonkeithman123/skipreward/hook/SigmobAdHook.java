package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

public class SigmobAdHook extends BaseHook {
    private String adId;
    private Object rewardInfo;

    public SigmobAdHook(Context context) {
        super(context);
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected void runHook() throws Throwable {
        this.claza = findClass("com.sigmob.windad.rewardVideo.WindRewardVideoAd");
        this.clazb = findClass("com.sigmob.windad.rewardVideo.WindRewardInfo");
        if (this.claza == null || this.clazb == null) {
            return;
        }
        this.rewardInfo = XposedHelpers.newInstance(this.clazb, new Object[]{true});
        XposedHelpers.findAndHookMethod(this.claza, "onVideoAdLoadSuccess", new Object[]{String.class, new XC_MethodHook() {
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                SigmobAdHook.this.adId = (String) methodHookParam.args[0];
            }
        }});
        XposedBridge.hookAllMethods(this.claza, "show", new XC_MethodHook() {
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                SigmobAdHook.this.callMethod(methodHookParam.thisObject, "onVideoAdPlayStart", SigmobAdHook.this.adId);
                SigmobAdHook.this.callMethod(methodHookParam.thisObject, "onVideoAdPlayComplete", SigmobAdHook.this.rewardInfo, SigmobAdHook.this.adId);
                SigmobAdHook.this.callMethod(methodHookParam.thisObject, "onVideoAdPlayEnd", SigmobAdHook.this.adId);
                SigmobAdHook.this.callMethod(methodHookParam.thisObject, "onVideoAdClosed", SigmobAdHook.this.adId);
                SigmobAdHook.this.log("SigmobAd - reward granted");
                methodHookParam.setResult(true);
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
