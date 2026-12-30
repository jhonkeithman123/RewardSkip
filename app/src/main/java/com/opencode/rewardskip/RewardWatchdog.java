package com.opencode.rewardskip;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import de.robv.android.xposed.XposedBridge;
import java.io.BufferedReader;
import java.io.FileReader;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Opt-in fail-safe for interrupted rewards, stuck ad screens and ads that never finish.
 *
 * Config: /data/local/tmp/rewardskip_failsafe.txt
 *   <package>=<timeoutSeconds>[,<retries>]   (e.g. com.example.game=20,3)
 *
 * When a hook cancels an ad it arms the watchdog with the exact callback sequence it fired.
 * If no reward success signal is seen before the timeout, the watchdog re-fires the callbacks
 * up to `retries` times (2s, 5s, 10s apart) and reports each attempt in the framework log.
 */
public final class RewardWatchdog {
    private static final String CONFIG = "/data/local/tmp/rewardskip_failsafe.txt";
    private static final long[] RETRY_DELAYS_MS = {2000L, 5000L, 10000L};

    private static final Map<String, Long> lastSuccess = new ConcurrentHashMap<String, Long>();
    private static final Map<String, Long> armedAt = new ConcurrentHashMap<String, Long>();
    private static Handler handler;

    private RewardWatchdog() {
    }

    private static Handler handler() {
        if (handler == null) {
            handler = new Handler(Looper.getMainLooper());
        }
        return handler;
    }

    /** Called by hooks when they observe a reward/success signal. */
    public static void markSuccess(String pkg) {
        if (pkg != null) {
            lastSuccess.put(pkg, Long.valueOf(System.currentTimeMillis()));
        }
    }

    public static boolean hasSuccessSince(String pkg, long sinceMs) {
        Long t = lastSuccess.get(pkg);
        return t != null && t.longValue() >= sinceMs;
    }

    /** Returns {timeoutSeconds, retries} for pkg, or null if fail-safe is disabled. */
    public static int[] configFor(String pkg) {
        try {
            BufferedReader r = new BufferedReader(new FileReader(CONFIG));
            String line;
            while ((line = r.readLine()) != null) {
                String s = line.trim();
                if (s.length() == 0 || s.startsWith("#")) continue;
                String[] parts = s.split("=");
                if (parts.length != 2 || !parts[0].trim().equals(pkg)) continue;
                String[] vals = parts[1].trim().split(",");
                int timeout = Integer.parseInt(vals[0].trim());
                int retries = vals.length > 1 ? Integer.parseInt(vals[1].trim()) : 2;
                r.close();
                if (timeout <= 0) return null;
                return new int[]{timeout, Math.max(0, Math.min(retries, 3))};
            }
            r.close();
        } catch (Throwable ignore) {
        }
        return null;
    }

    /** Arm a retry watchdog for a cancelled ad. `refire` must be idempotent. */
    public static void arm(final String pkg, final String sdk, final Runnable refire) {
        final int[] cfg = configFor(pkg);
        if (cfg == null || refire == null) return;
        final long startedAt = System.currentTimeMillis();
        armedAt.put(pkg, Long.valueOf(startedAt));
        final long timeoutMs = cfg[0] * 1000L;
        final int maxRetries = cfg[1];
        handler().postDelayed(new Runnable() {
            int attempt = 0;
            @Override
            public void run() {
                if (hasSuccessSince(pkg, armedAt.get(pkg) == null ? startedAt : armedAt.get(pkg).longValue())) {
                    XposedBridge.log("RewardSkip FAILSAFE: success seen, disarming for " + pkg);
                    return;
                }
                if (attempt >= maxRetries) {
                    XposedBridge.log("RewardSkip FAILSAFE: exhausted retries for " + pkg + " (" + sdk + ")");
                    return;
                }
                attempt++;
                try {
                    refire.run();
                    XposedBridge.log("RewardSkip FAILSAFE: retry " + attempt + "/" + maxRetries
                            + " for " + pkg + " (" + sdk + ") @" + (System.currentTimeMillis() % 1000000)
                            + " elapsed=" + ((System.currentTimeMillis() - startedAt) / 1000L) + "s");
                } catch (Throwable t) {
                    XposedBridge.log("RewardSkip FAILSAFE: retry failed: " + t);
                }
                if (attempt < maxRetries) {
                    handler().postDelayed(this, RETRY_DELAYS_MS[Math.min(attempt - 1, RETRY_DELAYS_MS.length - 1)]);
                }
            }
        }, timeoutMs);
    }

    /** Called when a known ad activity opens; finishes it if still stuck after the timeout. */
    public static boolean handleStuckActivity(final android.app.Activity activity) {
        final String pkg = activity.getPackageName();
        final int[] cfg = configFor(pkg);
        if (cfg == null) return false;
        final long createdAt = System.currentTimeMillis();
        final long timeoutMs = cfg[0] * 1000L;
        handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                if (hasSuccessSince(pkg, createdAt)) return;
                if (!activity.isFinishing() && !activity.isDestroyed()) {
                    XposedBridge.log("RewardSkip FAILSAFE: finishing stuck ad activity "
                            + activity.getClass().getName() + " for " + pkg);
                    activity.finish();
                }
            }
        }, timeoutMs);
        return true;
    }
}
