package dev.jhonkeithman123.skipreward;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import de.robv.android.xposed.XposedBridge;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Opt-in fail-safe for interrupted rewards, stuck ad screens and ads that never finish.
 *
 * Config: /data/local/tmp/rewardskip_failsafe.txt
 *   <package>=<timeoutSeconds>[,<retries>]   (e.g. com.example.game=20,3)
 *   *=<timeoutSeconds>[,<retries>]           (fallback for any package)
 *
 * Manual unstick (works even when no Java show() was called, e.g. native/IL2CPP mod loaders):
 *   touch /data/local/tmp/rewardskip_unstick
 * or press Back while an ad is stuck. This finishes any tracked ad activity, injects a synthetic
 * Back key into the current activity (dismissing in-app ad/loading overlays), and re-fires the
 * last Java reward callback (if any).
 */
public final class RewardWatchdog {
    private static final String CONFIG = "/data/local/tmp/rewardskip_failsafe.txt";
    private static final String UNSTICK_FILE = "/data/local/tmp/rewardskip_unstick";
    private static final String CANCEL_FILE = "/data/local/tmp/rewardskip_cancel_ad";
    private static final long[] RETRY_DELAYS_MS = {2000L, 5000L, 10000L};

    private static final Map<String, Long> lastSuccess = new ConcurrentHashMap<String, Long>();
    private static final Map<String, Long> armedAt = new ConcurrentHashMap<String, Long>();
    private static final Map<String, Runnable> lastRefire = new ConcurrentHashMap<String, Runnable>();
    private static final Map<String, WeakReference<Activity>> currentAdActivity = new ConcurrentHashMap<String, WeakReference<Activity>>();
    private static final Map<String, WeakReference<Activity>> topActivity = new ConcurrentHashMap<String, WeakReference<Activity>>();
    private static volatile long lastUnstickMtime;
    private static volatile long lastCancelMtime;
    private static volatile boolean unstickPolling;
    private static volatile boolean injectingBack;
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
        String spec = null;
        try {
            BufferedReader r = new BufferedReader(new FileReader(CONFIG));
            String line;
            while ((line = r.readLine()) != null) {
                String s = line.trim();
                if (s.length() == 0 || s.startsWith("#")) continue;
                String[] parts = s.split("=");
                if (parts.length != 2) continue;
                String key = parts[0].trim();
                if (key.equals(pkg)) {
                    spec = parts[1].trim();
                    break;
                }
                if ((key.equals("*") || key.equals("default")) && spec == null) {
                    spec = parts[1].trim();
                }
            }
            r.close();
        } catch (Throwable ignore) {
        }
        if (spec == null) return null;
        try {
            String[] vals = spec.split(",");
            int timeout = Integer.parseInt(vals[0].trim());
            int retries = vals.length > 1 ? Integer.parseInt(vals[1].trim()) : 2;
            if (timeout <= 0) return null;
            return new int[]{timeout, Math.max(0, Math.min(retries, 3))};
        } catch (Throwable ignore) {
            return null;
        }
    }

    /** Arm a retry watchdog for a cancelled ad. `refire` must be idempotent. */
    public static void arm(final String pkg, final String sdk, final Runnable refire) {
        final int[] cfg = configFor(pkg);
        if (cfg == null || refire == null) return;
        final long startedAt = System.currentTimeMillis();
        armedAt.put(pkg, Long.valueOf(startedAt));
        lastRefire.put(pkg, refire);
        ensureUnstickPolling(pkg);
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
                    dismissStuckAd(pkg, "failsafe-retry " + attempt + " (" + sdk + ")");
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

    /** Called when an ad-like activity opens; finishes it if still stuck after the timeout. */
    public static boolean handleStuckActivity(final Activity activity) {
        final String pkg = activity.getPackageName();
        final int[] cfg = configFor(pkg);
        if (cfg == null) return false;
        trackAdActivity(pkg, activity);
        ensureUnstickPolling(pkg);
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

    /** Track the current ad activity so manual unstick/back can close it. */
    public static void trackAdActivity(String pkg, Activity activity) {
        if (pkg == null || activity == null) return;
        currentAdActivity.put(pkg, new WeakReference<Activity>(activity));
        topActivity.put(pkg, new WeakReference<Activity>(activity));
    }

    /** Track the top resumed activity (including Unity/game main activity). */
    public static void trackTopActivity(String pkg, Activity activity) {
        if (pkg == null || activity == null) return;
        topActivity.put(pkg, new WeakReference<Activity>(activity));
    }

    /** Finish the tracked ad activity if it is still on screen. */
    public static void finishTrackedActivity(final String pkg, final String reason) {
        WeakReference<Activity> ref = currentAdActivity.get(pkg);
        final Activity act = ref == null ? null : ref.get();
        if (act == null) return;
        handler().post(new Runnable() {
            @Override
            public void run() {
                try {
                    if (!act.isFinishing() && !act.isDestroyed()) {
                        XposedBridge.log("RewardSkip UNSTICK: finishing " + act.getClass().getName()
                                + " for " + pkg + " (" + reason + ")");
                        act.finish();
                    }
                } catch (Throwable t) {
                    XposedBridge.log("RewardSkip UNSTICK: finish failed: " + t);
                }
            }
        });
    }

    /** Inject a synthetic Back key into the current activity to dismiss in-app ad/loading overlays. */
    public static void injectBack(final String pkg, final String reason) {
        WeakReference<Activity> ref = topActivity.get(pkg);
        final Activity act = ref == null ? null : ref.get();
        if (act == null) return;
        handler().post(new Runnable() {
            @Override
            public void run() {
                if (injectingBack) return;
                try {
                    if (act.isFinishing() || act.isDestroyed()) return;
                    injectingBack = true;
                    android.view.View decor = act.getWindow() == null ? null : act.getWindow().getDecorView();
                    if (decor != null) {
                        long now = System.currentTimeMillis();
                        decor.dispatchKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK, 0));
                        decor.dispatchKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK, 0));
                        XposedBridge.log("RewardSkip UNSTICK: injected Back key into "
                                + act.getClass().getName() + " for " + pkg + " (" + reason + ")");
                    }
                } catch (Throwable t) {
                    XposedBridge.log("RewardSkip UNSTICK: Back injection failed: " + t);
                } finally {
                    injectingBack = false;
                }
            }
        });
    }

    /** Dismiss stuck ad activity and/or in-app ad/loading overlay. */
    public static void dismissStuckAd(String pkg, String reason) {
        finishTrackedActivity(pkg, reason);
        injectBack(pkg, reason);
    }

    /** Re-fire last reward callback for pkg (manual recovery). */
    public static void refireLast(final String pkg, final String reason) {
        final Runnable refire = lastRefire.get(pkg);
        if (refire == null) {
            XposedBridge.log("RewardSkip UNSTICK: no pending Java callback to refire for " + pkg);
            return;
        }
        handler().post(new Runnable() {
            @Override
            public void run() {
                try {
                    refire.run();
                    XposedBridge.log("RewardSkip UNSTICK: refired last callback for " + pkg + " (" + reason + ")");
                } catch (Throwable t) {
                    XposedBridge.log("RewardSkip UNSTICK: refire failed: " + t);
                }
            }
        });
    }

    /** Called on Back key while an ad is stuck; lets us clean up rather than letting the game freeze. */
    public static void onBackPressed(String pkg, Activity activity, String reason) {
        if (configFor(pkg) == null) return;
        trackTopActivity(pkg, activity);
        unstick(pkg, reason);
    }

    /** Manual unstick: finish stuck ad activity, inject Back, re-fire last reward callback. */
    public static void unstick(String pkg, String reason) {
        XposedBridge.log("RewardSkip UNSTICK: requested for " + pkg + " (" + reason + ")");
        dismissStuckAd(pkg, reason);
        refireLast(pkg, reason);
    }

    /** Start listening for /data/local/tmp/rewardskip_unstick and /data/local/tmp/rewardskip_cancel_ad. */
    public static void startUnstickListener(final String pkg) {
        if (pkg == null) return;
        ensureUnstickPolling(pkg);
        XposedBridge.log("RewardSkip: unstick listener active for " + pkg
                + " (touch " + UNSTICK_FILE + " or " + CANCEL_FILE + ", or press Back on a stuck ad)");
    }

    private static void ensureUnstickPolling(final String pkg) {
        if (unstickPolling) return;
        unstickPolling = true;
        lastUnstickMtime = new File(UNSTICK_FILE).lastModified();
        lastCancelMtime = new File(CANCEL_FILE).lastModified();
        handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    long m = new File(UNSTICK_FILE).lastModified();
                    if (m != lastUnstickMtime && m > 0) {
                        lastUnstickMtime = m;
                        unstick(pkg, "trigger-file");
                    }
                    long c = new File(CANCEL_FILE).lastModified();
                    if (c != lastCancelMtime && c > 0) {
                        lastCancelMtime = c;
                        unstick(pkg, "cancel-ad-file");
                    }
                } catch (Throwable ignore) {
                }
                handler().postDelayed(this, 1000L);
            }
        }, 1000L);
    }
}
