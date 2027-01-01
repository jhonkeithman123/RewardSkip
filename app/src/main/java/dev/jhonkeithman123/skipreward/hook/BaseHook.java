package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import dev.jhonkeithman123.skipreward.RewardWatchdog;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public abstract class BaseHook {
    private StringBuffer buffer;
    protected Class<?> claza;
    protected Class<?> clazb;
    private Set<String> clsSet;
    protected Context context;
    private Handler handler;

    protected abstract void runHook() throws Throwable;

    protected abstract String targetPackageName();

    public BaseHook(Context context) {
        this.context = context;
        try {
            if (isTarget()) {
                runHook();
            }
        } catch (Throwable th) {
            log(th.getMessage());
        }
    }

    protected boolean isTarget() {
        return targetPackageName().equals(this.context.getPackageName());
    }

    protected boolean isDebug() {
        return false;
    }

    protected final boolean isHooked(String str) {
        if (this.clsSet == null) {
            this.clsSet = Collections.newSetFromMap(new ConcurrentHashMap(6));
        } else if (this.clsSet.contains(str)) {
            return true;
        }
        this.clsSet.add(str);
        return false;
    }

    protected final boolean callMethod(Object obj, String str, Object... objArr) {
        try {
            XposedHelpers.callMethod(obj, str, objArr);
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    /** Invoke an interface default method (XposedHelpers.callMethod does not search interfaces). */
    protected final boolean callInterfaceMethod(Object obj, String iface, String method, Object... args) {
        try {
            Class<?> c = XposedHelpers.findClassIfExists(iface, this.context.getClassLoader());
            if (c == null || obj == null || !c.isInstance(obj)) return false;
            Class<?>[] types = new Class<?>[args.length];
            for (int i = 0; i < args.length; i++) {
                types[i] = args[i] == null ? Object.class : args[i].getClass();
            }
            java.lang.reflect.Method m = null;
            for (java.lang.reflect.Method candidate : c.getMethods()) {
                if (!candidate.getName().equals(method) || candidate.getParameterTypes().length != args.length) continue;
                m = candidate;
                break;
            }
            if (m == null) return false;
            m.setAccessible(true);
            m.invoke(obj, args);
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    protected final void log(Object... objArr) {
        splitLog("", objArr);
    }

    protected final void splitLog(String str, Object... objArr) {
        if (!isDebug()) {
            return;
        }
        if (this.buffer == null) {
            this.buffer = new StringBuffer();
        } else {
            this.buffer.setLength(0);
        }
        int length = objArr.length;
        int i = 1;
        for (Object obj : objArr) {
            this.buffer.append(obj);
            if (i >= length) {
                break;
            }
            this.buffer.append(str);
            i++;
        }
        XposedBridge.log(this.buffer.toString());
    }

    protected final void armFailsafe(String sdk, Runnable refire) {
        RewardWatchdog.arm(this.context.getPackageName(), sdk, refire);
    }

    protected final void markRewardSuccess() {
        RewardWatchdog.markSuccess(this.context.getPackageName());
    }

    protected final Handler getHandler() {
        if (this.handler == null) {
            this.handler = new Handler(Looper.getMainLooper());
        }
        return this.handler;
    }

    protected final Class<?> findClass(String str) {
        return XposedHelpers.findClassIfExists(str, this.context.getClassLoader());
    }

    protected final int[] backendDelays() {
        String[] strArr = {"/data/local/tmp/rewardskip_backend_delay.txt", "/data/local/tmp/rewardskip_fastforward.txt"};
        for (int i = 0; i < 2; i++) {
            try {
                BufferedReader bufferedReader = new BufferedReader(new FileReader(strArr[i]));
                while (true) {
                    String line = bufferedReader.readLine();
                    if (line != null) {
                        String[] strArrSplit = line.trim().split("=");
                        if (strArrSplit.length == 2 && strArrSplit[0].trim().equals(this.context.getPackageName())) {
                            bufferedReader.close();
                            String[] strArrSplit2 = strArrSplit[1].trim().split(",");
                            int[] iArr = new int[strArrSplit2.length];
                            for (int i2 = 0; i2 < strArrSplit2.length; i2++) {
                                iArr[i2] = Integer.parseInt(strArrSplit2[i2].trim());
                            }
                            return iArr;
                        }
                    } else {
                        bufferedReader.close();
                        break;
                    }
                }
            } catch (Throwable th) {
            }
        }
        return new int[0];
    }

    protected final int earlyGuardSeconds() {
        try {
            BufferedReader bufferedReader = new BufferedReader(new FileReader("/data/local/tmp/rewardskip_early_guard.txt"));
            while (true) {
                String line = bufferedReader.readLine();
                if (line != null) {
                    String[] strArrSplit = line.trim().split("=");
                    if (strArrSplit.length == 2 && strArrSplit[0].trim().equals(this.context.getPackageName())) {
                        bufferedReader.close();
                        return Integer.parseInt(strArrSplit[1].trim());
                    }
                    if (strArrSplit.length == 1 && strArrSplit[0].trim().length() > 0) {
                        bufferedReader.close();
                        return Integer.parseInt(strArrSplit[0].trim());
                    }
                } else {
                    bufferedReader.close();
                    return 10;
                }
            }
        } catch (Throwable th) {
            return 10;
        }
    }

    protected final boolean observeMode() {
        String line;
        try {
            BufferedReader bufferedReader = new BufferedReader(new FileReader("/data/local/tmp/rewardskip_observe"));
            do {
                line = bufferedReader.readLine();
                if (line == null) {
                    bufferedReader.close();
                    return false;
                }
            } while (!line.trim().equals(this.context.getPackageName()));
            bufferedReader.close();
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    protected final boolean autoMode() {
        boolean otherPackagesSeen = false;
        try {
            BufferedReader bufferedReader = new BufferedReader(new FileReader("/data/local/tmp/rewardskip_auto"));
            while (true) {
                String line = bufferedReader.readLine();
                if (line == null) {
                    bufferedReader.close();
                    return !otherPackagesSeen;
                }
                String pkg = line.trim();
                if (pkg.length() == 0) {
                    continue;
                }
                if (pkg.equals("*") || pkg.equals(this.context.getPackageName())) {
                    bufferedReader.close();
                    return true;
                }
                otherPackagesSeen = true;
            }
        } catch (Throwable th) {
            return true;
        }
    }

    protected final boolean delayedMode() {
        String str = "delayed";
        try {
            Class<?> cls = Class.forName("de.robv.android.xposed.XSharedPreferences");
            String str2 = (String) cls.getMethod("getString", String.class, String.class).invoke(cls.getConstructor(String.class, String.class).newInstance("dev.jhonkeithman123.skipreward", "rewardskip"), "mode", "instant");
            if (str2 != null) {
                return str2.trim().equals("delayed");
            }
        } catch (Throwable th) {
        }
        String[] strArr = {"/data/local/tmp/skip_mode.txt"};
        for (int i = 0; i < 1; i++) {
            try {
                File file = new File(strArr[i]);
                if (file.exists() && file.canRead()) {
                    BufferedReader bufferedReader = new BufferedReader(new FileReader(file));
                    String line = bufferedReader.readLine();
                    bufferedReader.close();
                    return line != null && line.trim().equals(str);
                }
            } catch (Throwable th2) {
            }
        }
        return false;
    }

    protected final void delayedFinish(final Object obj, final Object obj2, final Object obj3) {
        getHandler().postDelayed(new Runnable() {
            @Override // java.lang.Runnable
            public void run() {
                BaseHook.this.callMethod(obj, "onAdDisplayed", obj2);
                BaseHook.this.callMethod(obj, "onRewardedVideoStarted", obj2);
                if (obj3 != null) {
                    BaseHook.this.callMethod(obj, "onUserRewarded", obj2, obj3);
                }
                BaseHook.this.callMethod(obj, "onRewardedVideoCompleted", obj2);
                BaseHook.this.callMethod(obj, "onAdHidden", obj2);
            }
        }, 5000L);
    }
}
