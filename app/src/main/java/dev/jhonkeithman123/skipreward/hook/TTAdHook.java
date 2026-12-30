package dev.jhonkeithman123.skipreward.hook;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

public class TTAdHook extends BaseHook {
    private static final String BASE_ACT = "TTBaseVideoActivity";
    private static final String REWARD_ACT_1 = "TTRewardVideoActivity";
    private static final String REWARD_ACT_2 = "TTRewardVideoLandscapeActivity";
    private Bundle fakeBundle;
    private int hash;
    private Method listener;
    private Method upload;

    public TTAdHook(Context context) {
        super(context);
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected void runHook() throws Throwable {
        if (findClass("com.bytedance.sdk.openadsdk.TTRewardVideoAd") == null) {
            return;
        }
        this.fakeBundle = new Bundle();
        this.fakeBundle.putBoolean("callback_extra_key_reward_valid", true);
        this.fakeBundle.putBoolean("callback_extra_key_video_complete_reward", true);
        XposedHelpers.findAndHookMethod(ClassLoader.class, "loadClass", new Object[]{String.class, new XC_MethodHook() {
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                if (((String) methodHookParam.args[0]).endsWith(TTAdHook.BASE_ACT)) {
                    XposedBridge.hookAllMethods((Class) methodHookParam.getResult(), "onStart", new XC_MethodHook() {
                        protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam2) throws Throwable {
                            int iHashCode;
                            String name = methodHookParam2.thisObject.getClass().getName();
                            if ((name.endsWith(TTAdHook.REWARD_ACT_1) || name.endsWith(TTAdHook.REWARD_ACT_2)) && (iHashCode = methodHookParam2.thisObject.hashCode()) != TTAdHook.this.hash) {
                                TTAdHook.this.hash = iHashCode;
                                TTAdHook.this.callReward((Activity) methodHookParam2.thisObject);
                            }
                        }
                    });
                }
            }
        }});
    }

    public boolean callReward(Activity activity) {
        try {
            if (this.upload == null || this.listener == null) {
                this.claza = activity.getClass();
                boolean zEndsWith = this.claza.getName().endsWith(REWARD_ACT_1);
                do {
                    if (zEndsWith) {
                        for (Method method : this.claza.getDeclaredMethods()) {
                            if (Modifier.isPrivate(method.getModifiers())) {
                                Class<?>[] parameterTypes = method.getParameterTypes();
                                if (parameterTypes.length == 2 && String.class.isAssignableFrom(parameterTypes[0]) && Bundle.class.isAssignableFrom(parameterTypes[1])) {
                                    this.listener = method;
                                    this.listener.setAccessible(true);
                                } else if (parameterTypes.length == 1 && Integer.TYPE.isAssignableFrom(parameterTypes[0])) {
                                    this.upload = method;
                                    this.upload.setAccessible(true);
                                }
                            }
                        }
                        break;
                    }
                    this.claza = this.claza.getSuperclass();
                    zEndsWith = this.claza != null && this.claza.getName().endsWith(REWARD_ACT_1);
                } while (this.claza != null);
            }
            if (this.listener != null) {
                this.listener.invoke(activity, "onAdShow", null);
                if (this.upload != null) {
                    this.upload.invoke(activity, 0);
                }
                this.fakeBundle.putInt("callback_extra_key_reward_type", 0);
                this.listener.invoke(activity, "onRewardVerify", this.fakeBundle);
                this.fakeBundle.putInt("callback_extra_key_reward_type", 1);
                this.listener.invoke(activity, "onRewardArrived", this.fakeBundle);
                this.listener.invoke(activity, "onVideoComplete", null);
                this.listener.invoke(activity, "onAdClose", null);
                activity.finish();
                log("TTAd - reward granted");
                return true;
            }
        } catch (Throwable th) {
        }
        return false;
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
