package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import android.os.Handler;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import java.lang.reflect.Field;
import java.util.HashMap;

public class GdtAdHook2 extends BaseHook {
    public GdtAdHook2(Context context) {
        super(context);
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected void runHook() throws Throwable {
        Field fieldFindFirstFieldByExactType;
        Object objNewInstance;
        this.claza = findClass("com.qq.e.ads.rewardvideo.RewardVideoAD");
        if (this.claza == null || (fieldFindFirstFieldByExactType = XposedHelpers.findFirstFieldByExactType(this.claza, findClass("com.qq.e.ads.rewardvideo.RewardVideoADListener"))) == null || (objNewInstance = XposedHelpers.newInstance(findClass("com.qq.e.comm.util.AdError"), new Object[0])) == null) {
            return;
        }
        XposedHelpers.findAndHookMethod(this.claza, "loadAD", new Object[]{new AnonymousClass1(fieldFindFirstFieldByExactType, objNewInstance)});
    }

    class AnonymousClass1 extends XC_MethodHook {
        final /* synthetic */ Object val$err;
        final /* synthetic */ Field val$targetField;

        AnonymousClass1(Field field, Object obj) {
            this.val$targetField = field;
            this.val$err = obj;
        }

        protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
            final Object objectField = XposedHelpers.getObjectField(methodHookParam.thisObject, this.val$targetField.getName());
            Handler handler = GdtAdHook2.this.getHandler();
            final Object obj = this.val$err;
            handler.post(new Runnable() {
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.m6x87fe075e(objectField, obj);
                }
            });
            methodHookParam.setResult((Object) null);
        }

        /* synthetic */ void m6x87fe075e(Object obj, Object obj2) {
            GdtAdHook2.this.callMethod(obj, "onADLoad", new Object[0]);
            GdtAdHook2.this.callMethod(obj, "onReward", new HashMap());
            GdtAdHook2.this.callMethod(obj, "onVideoComplete", new Object[0]);
            GdtAdHook2.this.callMethod(obj, "onADClose", new Object[0]);
            GdtAdHook2.this.callMethod(obj, "onError", obj2);
            GdtAdHook2.this.log("GDT2 - reward granted");
        }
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
