package com.opencode.rewardskip;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;
import com.opencode.rewardskip.hook.ApplovinAdHook;
import com.opencode.rewardskip.hook.BaiduAdHook;
import com.opencode.rewardskip.hook.FusionAdHook;
import com.opencode.rewardskip.hook.GdtAdHook1;
import com.opencode.rewardskip.hook.GdtAdHook2;
import com.opencode.rewardskip.hook.GenericHook;
import com.opencode.rewardskip.hook.GmaRewardedHook;
import com.opencode.rewardskip.hook.GoogleAdHook1;
import com.opencode.rewardskip.hook.HyprMXHook;
import com.opencode.rewardskip.hook.KsAdHook;
import com.opencode.rewardskip.hook.LevelPlayHook;
import com.opencode.rewardskip.hook.MintegralAdHook;
import com.opencode.rewardskip.hook.MetaRewardedHook;
import com.opencode.rewardskip.hook.SigmobAdHook;
import com.opencode.rewardskip.hook.TTAdHook;
import com.opencode.rewardskip.hook.TapjoyHook;
import com.opencode.rewardskip.hook.YandexRewardedHook;
import com.opencode.rewardskip.hook.UnityAdHook1;
import com.opencode.rewardskip.hook.UnityAdHook2;
import com.opencode.rewardskip.hook.VungleAdHook;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.io.BufferedReader;
import java.io.FileReader;

public class Start implements IXposedHookLoadPackage {
    private int hash;
    private int loadedHooks;

    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam loadPackageParam) {
        if (!loadPackageParam.isFirstApplication) {
            return;
        }
        String str = (loadPackageParam.appInfo == null || loadPackageParam.appInfo.processName == null) ? loadPackageParam.packageName : loadPackageParam.appInfo.processName;
        if (str == null || !str.equals(loadPackageParam.processName)) {
            return;
        }
        if (disabledFor(str)) {
            XposedBridge.log("RewardSkip: skipped " + str + " (disabled by config)");
        } else {
            XposedHelpers.findAndHookMethod(Application.class, "attach", new Object[]{Context.class, new XC_MethodHook() {
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                    if (Start.this.hash == hashCode()) {
                        return;
                    }
                    Start.this.hash = hashCode();
                    Start.this.startHook((Context) methodHookParam.args[0]);
                }
            }});
        }
    }

    private static boolean disabledFor(String str) {
        String line;
        try {
            BufferedReader bufferedReader = new BufferedReader(new FileReader("/data/local/tmp/rewardskip_disabled_packages"));
            do {
                line = bufferedReader.readLine();
                if (line == null) {
                    bufferedReader.close();
                    return false;
                }
            } while (!line.trim().equals(str));
            bufferedReader.close();
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    private void safeHook(Runnable runnable, String str) {
        try {
            runnable.run();
            this.loadedHooks++;
        } catch (Throwable th) {
            XposedBridge.log("RewardSkip: hook " + str + " failed: " + th);
        }
    }

    public synchronized void startHook(final Context context) {
        this.loadedHooks = 0;
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$0(context);
            }
        }, "GdtAdHook1");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$1(context);
            }
        }, "GdtAdHook2");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$2(context);
            }
        }, "FusionAdHook");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$3(context);
            }
        }, "TTAdHook");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$4(context);
            }
        }, "BaiduAdHook");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$5(context);
            }
        }, "SigmobAdHook");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$6(context);
            }
        }, "MintegralAdHook");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$7(context);
            }
        }, "UnityAdHook1");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$8(context);
            }
        }, "UnityAdHook2");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$9(context);
            }
        }, "KsAdHook");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$10(context);
            }
        }, "VungleAdHook");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$11(context);
            }
        }, "GoogleAdHook1");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$12(context);
            }
        }, "ApplovinAdHook");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$13(context);
            }
        }, "LevelPlayHook");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$14(context);
            }
        }, "GenericHook");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$15(context);
            }
        }, "HyprMXHook");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$16(context);
            }
        }, "GmaRewardedHook");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$17(context);
            }
        }, "MetaRewardedHook");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$18(context);
            }
        }, "YandexRewardedHook");
        safeHook(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                Start.lambda$startHook$19(context);
            }
        }, "TapjoyHook");
        armAdActivityWatchdog();
        SelfCheck.report(context, this.loadedHooks, 20);
        LaunchNotice.show(context, this.loadedHooks, 20);
    }

    static /* synthetic */ void lambda$startHook$0(Context context) {
        new GdtAdHook1(context);
    }

    static /* synthetic */ void lambda$startHook$1(Context context) {
        new GdtAdHook2(context);
    }

    static /* synthetic */ void lambda$startHook$2(Context context) {
        new FusionAdHook(context);
    }

    static /* synthetic */ void lambda$startHook$3(Context context) {
        new TTAdHook(context);
    }

    static /* synthetic */ void lambda$startHook$4(Context context) {
        new BaiduAdHook(context);
    }

    static /* synthetic */ void lambda$startHook$5(Context context) {
        new SigmobAdHook(context);
    }

    static /* synthetic */ void lambda$startHook$6(Context context) {
        new MintegralAdHook(context);
    }

    static /* synthetic */ void lambda$startHook$7(Context context) {
        new UnityAdHook1(context);
    }

    static /* synthetic */ void lambda$startHook$8(Context context) {
        new UnityAdHook2(context);
    }

    static /* synthetic */ void lambda$startHook$9(Context context) {
        new KsAdHook(context);
    }

    static /* synthetic */ void lambda$startHook$10(Context context) {
        new VungleAdHook(context);
    }

    static /* synthetic */ void lambda$startHook$11(Context context) {
        new GoogleAdHook1(context);
    }

    static /* synthetic */ void lambda$startHook$12(Context context) {
        new ApplovinAdHook(context);
    }

    static /* synthetic */ void lambda$startHook$13(Context context) {
        new LevelPlayHook(context);
    }

    static /* synthetic */ void lambda$startHook$14(Context context) {
        new GenericHook(context);
    }

    static /* synthetic */ void lambda$startHook$15(Context context) {
        new HyprMXHook(context);
    }

    static /* synthetic */ void lambda$startHook$16(Context context) {
        new GmaRewardedHook(context);
    }

    static /* synthetic */ void lambda$startHook$17(Context context) {
        new MetaRewardedHook(context);
    }

    static /* synthetic */ void lambda$startHook$18(Context context) {
        new YandexRewardedHook(context);
    }

    static /* synthetic */ void lambda$startHook$19(Context context) {
        new TapjoyHook(context);
    }

    private void armAdActivityWatchdog() {
        try {
            XposedHelpers.findAndHookMethod(Activity.class, "onCreate", Bundle.class, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    Activity act = (Activity) param.thisObject;
                    String name = act.getClass().getName();
                    if (name.equals("com.google.android.libraries.ads.mobile.sdk.common.AdActivity")
                            || name.startsWith("com.hyprmx.android.sdk.activity.")
                            || name.equals("com.facebook.ads.AudienceNetworkActivity")
                            || name.equals("com.chartboost.sdk.CBImpressionActivity")) {
                        RewardWatchdog.handleStuckActivity(act);
                    }
                }
            });
        } catch (Throwable ignore) {
        }
    }
}
