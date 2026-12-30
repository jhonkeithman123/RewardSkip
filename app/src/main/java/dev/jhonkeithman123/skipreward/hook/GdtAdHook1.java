package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import android.os.Handler;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import java.lang.reflect.Field;

public class GdtAdHook1 extends BaseHook {
    public GdtAdHook1(Context context) {
        super(context);
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected void runHook() throws Throwable {
        Field fieldFindFirstFieldByExactType;
        this.claza = findClass("com.qq.e.tg.rewardAD.TangramRewardAD");
        if (this.claza == null || (fieldFindFirstFieldByExactType = XposedHelpers.findFirstFieldByExactType(this.claza, findClass("com.qq.e.tg.rewardAD.TangramRewardADListener"))) == null) {
            return;
        }
        Object objNewInstance = XposedHelpers.newInstance(findClass("com.qq.e.tg.rewardAD.RewardResult"), new Object[0]);
        Object objNewInstance2 = XposedHelpers.newInstance(findClass("com.qq.e.comm.util.AdError"), new Object[0]);
        if (objNewInstance == null || objNewInstance2 == null) {
            return;
        }
        XposedHelpers.findAndHookMethod(this.claza, "loadAD", new Object[]{new AnonymousClass1(fieldFindFirstFieldByExactType, objNewInstance, objNewInstance2)});
    }

    class AnonymousClass1 extends XC_MethodHook {
        final /* synthetic */ Object val$err;
        final /* synthetic */ Object val$result;
        final /* synthetic */ Field val$targetField;

        AnonymousClass1(Field field, Object obj, Object obj2) {
            this.val$targetField = field;
            this.val$result = obj;
            this.val$err = obj2;
        }

        protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
            final Object objectField = XposedHelpers.getObjectField(methodHookParam.thisObject, this.val$targetField.getName());
            Handler handler = GdtAdHook1.this.getHandler();
            final Object obj = this.val$result;
            final Object obj2 = this.val$err;
            handler.post(new Runnable() {
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.m5x87fe039d(objectField, obj, obj2);
                }
            });
            methodHookParam.setResult((Object) null);
        }

        /* synthetic */ void m5x87fe039d(Object obj, Object obj2, Object obj3) {
            GdtAdHook1.this.callMethod(obj, "onADLoad", new Object[0]);
            GdtAdHook1.this.callMethod(obj, "onReward", new Object[0]);
            GdtAdHook1.this.callMethod(obj, "onReward", obj2);
            GdtAdHook1.this.callMethod(obj, "onVideoComplete", new Object[0]);
            GdtAdHook1.this.callMethod(obj, "onADClose", new Object[0]);
            GdtAdHook1.this.callMethod(obj, "onError", obj3);
            GdtAdHook1.this.log("GDT1 - reward granted");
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
