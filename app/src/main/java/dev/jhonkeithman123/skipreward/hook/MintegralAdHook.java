package dev.jhonkeithman123.skipreward.hook;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

public class MintegralAdHook extends BaseHook {
    private XC_MethodHook callbackHook;
    private Object fakeReward;
    private XC_MethodHook setListenerHook;
    private Object tempListener;
    private Object tempParam;

    public MintegralAdHook(Context context) {
        super(context);
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected void runHook() throws Throwable {
        this.claza = findClass("com.mbridge.msdk.reward.player.MBRewardVideoActivity");
        this.clazb = findClass("com.mbridge.msdk.out.RewardInfo");
        if (this.claza == null || this.clazb == null) {
            return;
        }
        try {
            this.fakeReward = XposedHelpers.newInstance(this.clazb, new Object[]{true, 0});
        } catch (Throwable th) {
            try {
                this.fakeReward = XposedHelpers.newInstance(this.clazb, new Object[0]);
            } catch (Throwable th2) {
            }
        }
        XposedHelpers.findAndHookMethod(this.claza, "onCreate", new Object[]{Bundle.class, new XC_MethodHook() {
            protected void afterHookedMethod(final XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                if (MintegralAdHook.this.tempListener == null || MintegralAdHook.this.tempParam == null) {
                    return;
                }
                Runnable runnable = new Runnable() {
                    @Override // java.lang.Runnable
                    public void run() {
                        MintegralAdHook.this.callMethod(MintegralAdHook.this.tempListener, "onVideoComplete", MintegralAdHook.this.tempParam);
                        MintegralAdHook.this.callMethod(MintegralAdHook.this.tempListener, "onAdClose", MintegralAdHook.this.tempParam, MintegralAdHook.this.fakeReward);
                        ((Activity) methodHookParam.thisObject).finish();
                    }
                };
                if (!MintegralAdHook.this.delayedMode()) {
                    runnable.run();
                } else {
                    MintegralAdHook.this.getHandler().postDelayed(runnable, 5000L);
                }
            }
        }});
        hook(findClass("com.mbridge.msdk.out.MBBidRewardVideoHandler"));
        hook(findClass("com.mbridge.msdk.out.MBRewardVideoHandler"));
    }

    private void hook(Class<?> cls) {
        if (cls == null) {
            return;
        }
        if (this.callbackHook == null) {
            this.callbackHook = new XC_MethodHook() {
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                    if (methodHookParam.args.length > 0 && methodHookParam.args[0] != null) {
                        MintegralAdHook.this.tempListener = methodHookParam.thisObject;
                        MintegralAdHook.this.tempParam = methodHookParam.args[0];
                    }
                }
            };
        }
        if (this.setListenerHook == null) {
            this.setListenerHook = new XC_MethodHook() {
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                    if (methodHookParam.args.length > 0) {
                        if (methodHookParam.args[0] == null) {
                            return;
                        }
                        for (Object obj : methodHookParam.args) {
                            if (obj != null && !MintegralAdHook.this.isHooked(obj.getClass().getName())) {
                                XposedBridge.hookAllMethods(obj.getClass(), "onLoadSuccess", MintegralAdHook.this.callbackHook);
                            }
                        }
                    }
                }
            };
        }
        XposedBridge.hookAllMethods(cls, "setRewardVideoListener", this.setListenerHook);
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
