package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.util.List;

public class KsAdHook extends BaseHook {
    private Class<?> clazc;
    private Object listener;
    private XC_MethodHook showRewardHook;

    public KsAdHook(Context context) {
        super(context);
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected void runHook() throws Throwable {
        this.claza = findClass("com.kwad.sdk.KsAdSDKImpl");
        this.clazb = findClass("com.kwad.sdk.api.KsLoadManager$RewardVideoAdListener");
        this.clazc = findClass("com.kwad.sdk.api.KsRewardVideoAd$RewardAdInteractionListener");
        if (this.claza == null || this.clazb == null || this.clazc == null) {
            return;
        }
        this.showRewardHook = new XC_MethodHook() {
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                if (KsAdHook.this.listener != null) {
                    KsAdHook.this.callMethod(KsAdHook.this.listener, "onVideoPlayStart", new Object[0]);
                    KsAdHook.this.callMethod(KsAdHook.this.listener, "onRewardVerify", new Object[0]);
                    KsAdHook.this.callMethod(KsAdHook.this.listener, "onRewardStepVerify", 0, 0);
                    KsAdHook.this.callMethod(KsAdHook.this.listener, "onExtraRewardVerify", 0);
                    KsAdHook.this.callMethod(KsAdHook.this.listener, "onVideoPlayEnd", new Object[0]);
                    KsAdHook.this.callMethod(KsAdHook.this.listener, "onPageDismiss", new Object[0]);
                    methodHookParam.setResult((Object) null);
                    KsAdHook.this.log("KsAd - reward granted");
                }
            }
        };
        XposedHelpers.findAndHookMethod(this.claza, "getAdManager", new Object[]{new AnonymousClass2()});
    }

    class AnonymousClass2 extends XC_MethodHook {
        AnonymousClass2() {
        }

        protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
            Object result = methodHookParam.getResult();
            if (result == null || KsAdHook.this.isHooked(result.getClass().getName())) {
                return;
            }
            XposedBridge.hookAllMethods(result.getClass(), "loadRewardVideoAd", new AnonymousClass1());
        }

        class AnonymousClass1 extends XC_MethodHook {
            AnonymousClass1() {
            }

            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                for (Object obj : methodHookParam.args) {
                    if (KsAdHook.this.clazb.isInstance(obj) && !KsAdHook.this.isHooked(obj.getClass().getName())) {
                        XposedHelpers.findAndHookMethod(obj.getClass(), "onRewardVideoAdLoad", new Object[]{List.class, new XC_MethodHook() {
                            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam2) throws Throwable {
                                if ((methodHookParam2.args[0] instanceof List) && !((List) methodHookParam2.args[0]).isEmpty()) {
                                    Class<?> cls = ((List) methodHookParam2.args[0]).get(0).getClass();
                                    if (KsAdHook.this.isHooked(cls.getName())) {
                                        return;
                                    }
                                    XposedBridge.hookAllMethods(cls, "setRewardAdInteractionListener", new XC_MethodHook() {
                                        protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam3) throws Throwable {
                                            for (Object obj2 : methodHookParam3.args) {
                                                if (KsAdHook.this.clazc.isInstance(obj2)) {
                                                    KsAdHook.this.listener = obj2;
                                                    return;
                                                }
                                            }
                                        }
                                    });
                                    XposedBridge.hookAllMethods(cls, "showRewardVideoAd", KsAdHook.this.showRewardHook);
                                }
                            }
                        }});
                        return;
                    }
                }
            }
        }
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
