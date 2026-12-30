package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.io.BufferedReader;
import java.io.FileReader;

/** Hooks HyprMX rewarded placements (e.g. Raft / Ocean Nomad). */
public class HyprMXHook extends BaseHook {
    private static final String PLACEMENT = "com.hyprmx.android.sdk.placement.Placement";
    private static final String SHOW_LISTENER = "com.hyprmx.android.sdk.placement.HyprMXShowListener";
    private static final String REWARDED_LISTENER = "com.hyprmx.android.sdk.placement.HyprMXRewardedShowListener";
    private static final String REWARD_FILE = "/data/local/tmp/rewardskip_hyprmx_reward.txt";

    private boolean observe;
    private boolean rewardedClassPresent;

    public HyprMXHook(Context context) {
        super(context);
    }

    @Override
    protected boolean isTarget() {
        return true;
    }

    @Override
    protected String targetPackageName() {
        return null;
    }

    /** Find the concrete class implementing Placement.showAd(HyprMXShowListener). */
    private Class<?> findPlacementImpl(Class<?> placement, Class<?> showListener) {
        String[] candidates = {"p", "a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k", "l", "m",
                "n", "o", "q", "r", "s", "t", "u", "v", "w", "x", "y", "z",
                "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M",
                "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z"};
        for (int i = 0; i < candidates.length; i++) {
            try {
                Class<?> c = XposedHelpers.findClass(
                        "com.hyprmx.android.sdk.placement." + candidates[i],
                        this.context.getClassLoader());
                if (placement.isAssignableFrom(c)) {
                    try {
                        c.getDeclaredMethod("showAd", showListener);
                        return c;
                    } catch (NoSuchMethodException ignore) {
                    }
                }
            } catch (Throwable ignore) {
            }
        }
        return null;
    }

    private String[] rewardArgs() {
        try {
            BufferedReader r = new BufferedReader(new FileReader(REWARD_FILE));
            String line = r.readLine();
            r.close();
            if (line != null && line.contains(":")) {
                String[] parts = line.split(":", 2);
                return new String[]{parts[0].trim(), parts[1].trim()};
            }
        } catch (Throwable ignore) {
        }
        return new String[]{"reward", "1"};
    }

    @Override
    protected void runHook() throws Throwable {
        Class<?> showListener = findClass(SHOW_LISTENER);
        if (showListener == null) {
            return;
        }
        Class<?> placement = findClass(PLACEMENT);
        if (placement == null) {
            return;
        }
        this.rewardedClassPresent = findClass(REWARDED_LISTENER) != null;
        this.observe = observeMode();
        if (this.observe) {
            XposedBridge.log("RewardSkip OBSERVE HyprMX ON for " + this.context.getPackageName());
        }

        Class<?> impl = findPlacementImpl(placement, showListener);
        if (impl == null) {
            XposedBridge.log("RewardSkip: HyprMX placement implementation not found");
            return;
        }
        XposedBridge.hookAllMethods(impl, "showAd", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) throws Throwable {
                if (param.args == null || param.args.length < 1 || param.args[0] == null) {
                    return;
                }
                final Object listener = param.args[0];
                final Object place = param.thisObject;
                final String listenerName = listener.getClass().getName();
                if (HyprMXHook.this.observe) {
                    XposedBridge.log("RewardSkip OBSERVE HyprMX showAd @" + (System.currentTimeMillis() % 1000000)
                            + " listener=" + listenerName + "#" + System.identityHashCode(listener)
                            + " — ad NOT cancelled");
                    if (HyprMXHook.this.isHooked(listenerName + "-hyprmx-obs")) {
                        return;
                    }
                    String[] names = {"onAdStarted", "onAdImpression", "onAdRewarded", "onAdClosed", "onAdDisplayError"};
                    for (int i = 0; i < names.length; i++) {
                        final String name = names[i];
                        XposedBridge.hookAllMethods(listener.getClass(), name, new XC_MethodHook() {
                            @Override
                            protected void afterHookedMethod(XC_MethodHook.MethodHookParam p) {
                                StringBuilder sb = new StringBuilder("RewardSkip OBSERVE HyprMX ")
                                        .append(name).append(" @").append(System.currentTimeMillis() % 1000000);
                                Object[] args = p.args;
                                if (args != null) {
                                    for (int j = 0; j < args.length; j++) {
                                        sb.append(" | arg").append(j).append('=')
                                                .append(args[j] == null ? "null" : args[j]);
                                    }
                                }
                                XposedBridge.log(sb.toString());
                            }
                        });
                    }
                    return;
                }
                final boolean hasReward = HyprMXHook.this.rewardedClassPresent
                        || hasMethod(listener, "onAdRewarded");
                final String[] reward = HyprMXHook.this.rewardArgs();
                final Runnable fire = new Runnable() {
                    @Override
                    public void run() {
                        HyprMXHook.this.callMethod(listener, "onAdStarted", place);
                        HyprMXHook.this.callMethod(listener, "onAdImpression", place);
                        if (hasReward) {
                            HyprMXHook.this.callMethod(listener, "onAdRewarded", place, reward[0],
                                    Integer.valueOf(reward[1]));
                        }
                        HyprMXHook.this.callMethod(listener, "onAdClosed", place, true);
                    }
                };
                if (HyprMXHook.this.delayedMode()) {
                    HyprMXHook.this.getHandler().postDelayed(fire, 5000L);
                } else {
                    fire.run();
                }
                HyprMXHook.this.armFailsafe("HyprMX", fire);
                param.setResult(null);
                XposedBridge.log("RewardSkip: HyprMX showAd cancelled | listener=" + listenerName
                        + " | reward=" + (hasReward ? reward[0] + ":" + reward[1] : "none"));
            }
        });
    }

    private static boolean hasMethod(Object obj, String name) {
        try {
            Class<?> c = obj.getClass();
            while (c != null) {
                java.lang.reflect.Method[] methods = c.getDeclaredMethods();
                for (int i = 0; i < methods.length; i++) {
                    if (methods[i].getName().equals(name)) {
                        return true;
                    }
                }
                Class<?>[] ifaces = c.getInterfaces();
                for (int i = 0; i < ifaces.length; i++) {
                    java.lang.reflect.Method[] ifaceMethods = ifaces[i].getMethods();
                    for (int j = 0; j < ifaceMethods.length; j++) {
                        if (ifaceMethods[j].getName().equals(name)) {
                            return true;
                        }
                    }
                }
                c = c.getSuperclass();
            }
        } catch (Throwable ignore) {
        }
        return false;
    }
}
