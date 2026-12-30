package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import java.lang.reflect.Field;

public class BaiduAdHook extends BaseHook {
    private Field adListener;
    private Field adProd;

    public BaiduAdHook(Context context) {
        super(context);
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected void runHook() throws Throwable {
        this.claza = findClass("com.baidu.mobads.sdk.api.RewardVideoAd");
        if (this.claza == null) {
            return;
        }
        if (this.adProd == null || this.adListener == null) {
            try {
                for (Field field : this.claza.getDeclaredFields()) {
                    if (field.getType().getName().startsWith("com.baidu.mobads.sdk.internal.")) {
                        this.adProd = field;
                        this.adProd.setAccessible(true);
                        for (Field field2 : field.getType().getDeclaredFields()) {
                            if (field2.getType().getName().endsWith("ScreenVideoAdListener")) {
                                this.adListener = field2;
                                this.adListener.setAccessible(true);
                                break;
                            }
                        }
                        break;
                    }
                }
                this.adProd.getClass();
                this.adListener.getClass();
            } catch (Throwable th) {
                return;
            }
        }
        XposedHelpers.findAndHookMethod(this.claza, "show", new Object[]{new XC_MethodHook() {
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                Object obj = BaiduAdHook.this.adListener.get(BaiduAdHook.this.adProd.get(methodHookParam.thisObject));
                if (obj != null) {
                    BaiduAdHook.this.callMethod(obj, "onRewardVerify", true);
                    BaiduAdHook.this.callMethod(obj, "playCompletion", new Object[0]);
                    BaiduAdHook.this.callMethod(obj, "onAdClose", Float.valueOf(1.0f));
                    BaiduAdHook.this.log("BD - reward granted");
                    methodHookParam.setResult((Object) null);
                }
            }
        }});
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
