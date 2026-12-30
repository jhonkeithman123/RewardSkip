package dev.jhonkeithman123.skipreward;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;
import dev.jhonkeithman123.skipreward.hook.ApplovinAdHook;
import dev.jhonkeithman123.skipreward.hook.BaiduAdHook;
import dev.jhonkeithman123.skipreward.hook.FusionAdHook;
import dev.jhonkeithman123.skipreward.hook.GdtAdHook1;
import dev.jhonkeithman123.skipreward.hook.GdtAdHook2;
import dev.jhonkeithman123.skipreward.hook.GenericHook;
import dev.jhonkeithman123.skipreward.hook.GmaRewardedHook;
import dev.jhonkeithman123.skipreward.hook.GoogleAdHook1;
import dev.jhonkeithman123.skipreward.hook.HyprMXHook;
import dev.jhonkeithman123.skipreward.hook.KsAdHook;
import dev.jhonkeithman123.skipreward.hook.LevelPlayHook;
import dev.jhonkeithman123.skipreward.hook.MintegralAdHook;
import dev.jhonkeithman123.skipreward.hook.MetaRewardedHook;
import dev.jhonkeithman123.skipreward.hook.SigmobAdHook;
import dev.jhonkeithman123.skipreward.hook.TTAdHook;
import dev.jhonkeithman123.skipreward.hook.TapjoyHook;
import dev.jhonkeithman123.skipreward.hook.YandexRewardedHook;
import dev.jhonkeithman123.skipreward.hook.UnityAdHook1;
import dev.jhonkeithman123.skipreward.hook.UnityAdHook2;
import dev.jhonkeithman123.skipreward.hook.VungleAdHook;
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
        RewardWatchdog.startUnstickListener(context.getPackageName());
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
                    final Activity act = (Activity) param.thisObject;
                    String name = act.getClass().getName();
                    if (isKnownAdActivity(name)) {
                        RewardWatchdog.handleStuckActivity(act);
                        hookBackToUnstick(act);
                    }
                }
            });
        } catch (Throwable ignore) {
        }
    }

    private static final java.util.Set<String> backHookedClasses = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());

    private static boolean isKnownAdActivity(String name) {
        return name.equals("com.google.android.libraries.ads.mobile.sdk.common.AdActivity")
                || name.startsWith("com.hyprmx.android.sdk.activity.")
                || name.equals("com.facebook.ads.AudienceNetworkActivity")
                || name.equals("com.chartboost.sdk.CBImpressionActivity");
    }

    private static void hookBackToUnstick(final Activity act) {
        final String className = act.getClass().getName();
        if (!backHookedClasses.add(className)) return;
        try {
            final String pkg = act.getPackageName();
            XposedHelpers.findAndHookMethod(act.getClass(), "onBackPressed", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                    // Back acts as an "unstick" escape: close ad activity and refire last reward callback.
                    // Always allow back to close known ad activities (prevents stuck ad screens).
                    XposedBridge.log("RewardSkip: back-pressed on ad activity " + act.getClass().getName() + ", unsticking");
                    RewardWatchdog.unstick(pkg, "back-pressed");
                    try { act.finish(); } catch (Throwable ignore) { }
                    param.setResult(null);
                }
            });
        } catch (Throwable t) {
            // Some ad activities don't declare onBackPressed; fall back to dispatchKeyEvent hook.
            try {
                final String pkg = act.getPackageName();
                XposedHelpers.findAndHookMethod(act.getClass(), "dispatchKeyEvent", android.view.KeyEvent.class, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                        android.view.KeyEvent ev = (android.view.KeyEvent) param.args[0];
                        if (ev != null && ev.getKeyCode() == android.view.KeyEvent.KEYCODE_BACK && ev.getAction() == android.view.KeyEvent.ACTION_UP) {
                            XposedBridge.log("RewardSkip: back key on ad activity " + act.getClass().getName() + ", unsticking");
                            RewardWatchdog.unstick(pkg, "back-key");
                            try { act.finish(); } catch (Throwable ignore) { }
                            param.setResult(Boolean.TRUE);
                        }
                    }
                });
            } catch (Throwable ignore) {
            }
        }
    }
}
