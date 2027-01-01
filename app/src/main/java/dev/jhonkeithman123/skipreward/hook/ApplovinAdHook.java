package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import dev.jhonkeithman123.skipreward.MethodDatabase;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ApplovinAdHook extends BaseHook {
    private final Map<Object, List<Object>> adInstanceToListeners;
    private final Map<Object, Object> adInstanceToMaxAd;
    private boolean auto;
    private int autoJsCount;
    private int[] backendDelays;
    private Object defReward;
    private int guardSeconds;
    private long lastFailureToast;
    private long launchedAt;
    private boolean learnClicked;
    private long learnDisplayed;
    private boolean learnRewarded;
    private boolean learnScheduled;
    private boolean learning;
    private final Map<Object, Object> listenerToAdInstance;
    private final List<Object> listeners;
    private int loadCount;
    private Object maxAd;
    private boolean observe;
    private volatile boolean rewardPending;
    private XC_MethodHook showAdHook;
    private String strategy;
    private boolean strategyClick;
    private int strategyDelay;

    static /* synthetic */ int access$408(ApplovinAdHook applovinAdHook) {
        int i = applovinAdHook.autoJsCount;
        applovinAdHook.autoJsCount = i + 1;
        return i;
    }

    static /* synthetic */ int access$908(ApplovinAdHook applovinAdHook) {
        int i = applovinAdHook.loadCount;
        applovinAdHook.loadCount = i + 1;
        return i;
    }

    public ApplovinAdHook(Context context) {
        super(context);
        this.listeners = new ArrayList();
        this.listenerToAdInstance = new ConcurrentHashMap();
        this.adInstanceToMaxAd = new ConcurrentHashMap();
        this.adInstanceToListeners = new ConcurrentHashMap();
        this.backendDelays = new int[0];
        this.strategy = "instant";
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected void runHook() throws Throwable {
        this.claza = findClass("com.applovin.mediation.ads.MaxRewardedAd");
        if (this.claza == null) {
            return;
        }
        Class<?> clsFindClass = findClass("com.applovin.mediation.MaxAdFormat");
        if (clsFindClass != null) {
            XposedBridge.hookAllMethods(clsFindClass, "formatFromString", new XC_MethodHook() {
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                    if (methodHookParam.args.length < 1 || !(methodHookParam.args[0] instanceof String)) {
                        return;
                    }
                    String str = (String) methodHookParam.args[0];
                    if ("REWARDED_INTER".equalsIgnoreCase(str) || "REWARDED_INTERSTITIAL".equalsIgnoreCase(str)) {
                        methodHookParam.args[0] = "REWARDED";
                        XposedBridge.log("RewardSkip ADS: mapped unsupported ad format " + str + " -> REWARDED");
                    }
                }
            });
        }
        XposedBridge.hookAllMethods(this.claza, "loadAd", new XC_MethodHook() {
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                final Object obj = methodHookParam.thisObject;
                final long jCurrentTimeMillis = System.currentTimeMillis();
                ApplovinAdHook.this.getHandler().postDelayed(new Runnable() {
                    @Override // java.lang.Runnable
                    public void run() {
                        if (ApplovinAdHook.this.adInstanceToMaxAd.get(obj) == null && System.currentTimeMillis() - jCurrentTimeMillis >= 30000) {
                            long jCurrentTimeMillis2 = System.currentTimeMillis();
                            if (jCurrentTimeMillis2 - ApplovinAdHook.this.lastFailureToast < 30000) {
                                return;
                            }
                            ApplovinAdHook.this.lastFailureToast = jCurrentTimeMillis2;
                            ApplovinAdHook.this.showToast("RewardSkip: ad did not load (no fill) — nothing to skip. Try again later.");
                        }
                    }
                }, 30000L);
            }
        });
        this.launchedAt = System.currentTimeMillis();
        this.guardSeconds = earlyGuardSeconds();
        this.observe = observeMode();
        this.backendDelays = backendDelays();
        this.auto = !this.observe && autoMode();
        if (this.observe || this.auto) {
            XposedBridge.log("RewardSkip " + (this.observe ? "OBSERVE" : "AUTO") + " mode ON for " + this.context.getPackageName());
            Class<?> clsFindClass2 = findClass("com.fattoy.swordhunter.FattoyPlatforms");
            if (clsFindClass2 != null) {
                XposedBridge.hookAllMethods(clsFindClass2, "diapatchEventToJs", new XC_MethodHook() {
                    protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                        StringBuilder sbAppend = new StringBuilder("RewardSkip ").append(ApplovinAdHook.this.observe ? "OBSERVE" : "AUTO").append(" JS_EVENT @").append(System.currentTimeMillis() % 1000000);
                        Object[] objArr = methodHookParam.args;
                        int length = objArr.length;
                        boolean z = false;
                        for (int i = 0; i < length; i++) {
                            Object obj = objArr[i];
                            String string = obj == null ? "null" : obj.toString();
                            sbAppend.append(" | ").append(string);
                            if (string.toUpperCase(Locale.ROOT).contains("REWARD")) {
                                z = true;
                            }
                        }
                        if (z) {
                            ApplovinAdHook.access$408(ApplovinAdHook.this);
                        }
                        if (ApplovinAdHook.this.observe || z) {
                            XposedBridge.log(sbAppend.toString());
                        }
                    }
                });
            }
        }
        try {
            Class<?> clsFindClass3 = findClass("com.applovin.impl.mediation.MaxRewardImpl");
            if (clsFindClass3 == null) {
                return;
            }
            try {
                this.defReward = clsFindClass3.getDeclaredMethod("create", Integer.TYPE, String.class).invoke(null, 1, "");
            } catch (Throwable th) {
                this.defReward = clsFindClass3.getDeclaredMethod("createDefault", new Class[0]).invoke(null, new Object[0]);
                try {
                    Field declaredField = this.defReward.getClass().getDeclaredField("amount");
                    declaredField.setAccessible(true);
                    declaredField.setInt(this.defReward, 1);
                } catch (Throwable th2) {
                }
            }
            if (this.auto) {
                initAuto();
            }
            if (this.backendDelays.length > 0) {
                StringBuilder sb = new StringBuilder("RewardSkip BACKEND-DELAY checkpoints [");
                for (int i : this.backendDelays) {
                    sb.append(i).append('s').append(' ');
                }
                XposedBridge.log(sb.append("] for ").append(this.context.getPackageName()).toString());
            }
            XposedBridge.hookAllMethods(this.claza, "setListener", new XC_MethodHook() {
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                    if (methodHookParam.args.length == 1) {
                        if (methodHookParam.args[0] == null) {
                            return;
                        }
                        Object obj = methodHookParam.args[0];
                        boolean zIsHooked = ApplovinAdHook.this.isHooked(obj.getClass().getName() + "-ap");
                        if (!ApplovinAdHook.this.listeners.contains(obj)) {
                            ApplovinAdHook.this.listeners.add(obj);
                        }
                        Object obj2 = methodHookParam.thisObject;
                        if (obj2 != null) {
                            ApplovinAdHook.this.listenerToAdInstance.put(obj, obj2);
                            List arrayList = (List) ApplovinAdHook.this.adInstanceToListeners.get(obj2);
                            if (arrayList == null) {
                                arrayList = new ArrayList();
                                ApplovinAdHook.this.adInstanceToListeners.put(obj2, arrayList);
                            }
                            if (!arrayList.contains(obj)) {
                                arrayList.add(obj);
                            }
                            if (ApplovinAdHook.this.showAdHook != null && !ApplovinAdHook.this.isHooked(obj2.getClass().getName() + "-apshow")) {
                                XposedBridge.hookAllMethods(obj2.getClass(), "showAd", ApplovinAdHook.this.showAdHook);
                            }
                        }
                        if (zIsHooked) {
                            return;
                        }
                        ApplovinAdHook.this.hookNamedMethods(obj.getClass(), "onAdLoaded", new XC_MethodHook() {
                            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam2) throws Throwable {
                                ApplovinAdHook.access$908(ApplovinAdHook.this);
                                if (methodHookParam2.args.length >= 1 && methodHookParam2.args[0] != null) {
                                    Object obj3 = methodHookParam2.args[0];
                                    ApplovinAdHook.this.maxAd = obj3;
                                    Object obj4 = ApplovinAdHook.this.listenerToAdInstance.get(methodHookParam2.thisObject);
                                    if (obj4 != null) {
                                        ApplovinAdHook.this.adInstanceToMaxAd.put(obj4, obj3);
                                    }
                                }
                                if (ApplovinAdHook.this.observe || ApplovinAdHook.this.auto) {
                                    XposedBridge.log("RewardSkip " + (ApplovinAdHook.this.observe ? "OBSERVE" : "AUTO-CB") + " onAdLoaded @" + (System.currentTimeMillis() % 1000000) + " listener=" + methodHookParam2.thisObject.getClass().getName() + "#" + System.identityHashCode(methodHookParam2.thisObject));
                                }
                            }
                        });
                        if (ApplovinAdHook.this.observe || ApplovinAdHook.this.auto) {
                            String[] strArr = {"onAdLoaded", "onAdLoadFailed", "onAdDisplayed", "onAdDisplayFailed", "onAdHidden", "onAdClicked", "onUserRewarded", "onRewardedVideoStarted", "onRewardedVideoCompleted"};
                            for (int i2 = 0; i2 < 9; i2++) {
                                final String str = strArr[i2];
                                ApplovinAdHook.this.hookNamedMethods(obj.getClass(), str, new XC_MethodHook() {
                                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam methodHookParam2) throws Throwable {
                                        StringBuilder sbAppend = new StringBuilder("RewardSkip ").append(ApplovinAdHook.this.observe ? "OBSERVE " : "AUTO-CB ").append(str).append(" @").append(System.currentTimeMillis() % 1000000).append(" listener=").append(methodHookParam2.thisObject.getClass().getSimpleName()).append('#').append(System.identityHashCode(methodHookParam2.thisObject));
                                        Object[] objArr = methodHookParam2.args;
                                        int length = objArr.length;
                                        for (int i3 = 0; i3 < length; i3++) {
                                            Object obj3 = objArr[i3];
                                            sbAppend.append(" | arg=").append(obj3 == null ? "null" : obj3.getClass().getSimpleName());
                                        }
                                        XposedBridge.log(sbAppend.toString());
                                        if (!ApplovinAdHook.this.observe && ("onAdLoadFailed".equals(str) || "onAdDisplayFailed".equals(str))) {
                                            long jCurrentTimeMillis = System.currentTimeMillis();
                                            if (jCurrentTimeMillis - ApplovinAdHook.this.lastFailureToast > 30000) {
                                                ApplovinAdHook.this.lastFailureToast = jCurrentTimeMillis;
                                                String strValueOf = (methodHookParam2.args.length <= 1 || methodHookParam2.args[1] == null) ? "no fill" : String.valueOf(methodHookParam2.args[1]);
                                                if (strValueOf.length() > 120) {
                                                    strValueOf = strValueOf.substring(0, 120);
                                                }
                                                ApplovinAdHook.this.showToast("RewardSkip: ad failed to load (" + strValueOf + ") — no ad to skip. Try again later.");
                                            }
                                        }
                                        if (ApplovinAdHook.this.auto && ApplovinAdHook.this.learning) {
                                            ApplovinAdHook.this.recordLearning(str);
                                        }
                                    }
                                });
                            }
                        }
                    }
                }
            });
            this.showAdHook = new XC_MethodHook() {
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) throws Throwable {
                    int i2;
                    if (ApplovinAdHook.this.observe || ApplovinAdHook.this.auto) {
                        XposedBridge.log("RewardSkip " + (ApplovinAdHook.this.observe ? "OBSERVE" : "AUTO") + " showAd ENTER @" + (System.currentTimeMillis() % 1000000) + " inst=#" + System.identityHashCode(methodHookParam.thisObject) + " maxAd=" + (ApplovinAdHook.this.maxAd == null ? "null" : "set"));
                    }
                    if (!ApplovinAdHook.this.rewardPending) {
                        if (!ApplovinAdHook.this.observe) {
                            Object resolvedAd = ApplovinAdHook.this.adInstanceToMaxAd.get(methodHookParam.thisObject);
                            final Object maxAd = resolvedAd != null ? resolvedAd : ApplovinAdHook.this.maxAd;
                            Object[] array = ApplovinAdHook.this.listeners.toArray();
                            if (maxAd == null && ApplovinAdHook.this.guardSeconds > 0 && System.currentTimeMillis() - ApplovinAdHook.this.launchedAt < ((long) ApplovinAdHook.this.guardSeconds) * 1000) {
                                methodHookParam.setResult((Object) null);
                                ApplovinAdHook.this.showToast("Ad is still loading — please wait 5–30 seconds, then try again.");
                                XposedBridge.log("RewardSkip EARLY-GUARD: ad requested before load, blocked");
                                return;
                            }
                            if (array.length != 0 && maxAd != null) {
                                if (ApplovinAdHook.this.auto) {
                                    if (!ApplovinAdHook.this.learning) {
                                        if (!"observe".equals(ApplovinAdHook.this.strategy)) {
                                            ApplovinAdHook.this.autoSkip(methodHookParam, array, maxAd);
                                            return;
                                        } else {
                                            XposedBridge.log("RewardSkip AUTO: no working method learned — letting the real ad play");
                                            return;
                                        }
                                    }
                                    XposedBridge.log("RewardSkip AUTO: letting a real ad play to learn the reward flow");
                                    ApplovinAdHook.this.scheduleLearnTimeout();
                                    ApplovinAdHook.this.showToast("RewardSkip: please watch this ad once so the module can learn the reward flow.");
                                    return;
                                }
                                int i3 = 1;
                                if (ApplovinAdHook.this.backendDelays.length > 0) {
                                    for (Object obj2 : array) {
                                        ApplovinAdHook.this.callMethod(obj2, "onAdDisplayed", maxAd);
                                        ApplovinAdHook.this.callMethod(obj2, "onRewardedVideoStarted", maxAd);
                                    }
                                    methodHookParam.setResult((Object) null);
                                    ApplovinAdHook.this.rewardPending = true;
                                    ApplovinAdHook.this.showDelayNotice();
                                    final Object[] checkpointListeners = array;
                                    ApplovinAdHook.this.armFailsafe("AppLovin", new Runnable() {
                                        @Override
                                        public void run() {
                                            for (Object listener : checkpointListeners) {
                                                ApplovinAdHook.this.fireRewardCallbacks(listener, maxAd);
                                            }
                                        }
                                    });
                                    ApplovinAdHook.this.fireCheckpoint(array, 0);
                                    return;
                                }
                                methodHookParam.setResult((Object) null);
                                StringBuilder sb2 = new StringBuilder("RewardSkip: AppLovin showAd cancelled | ");
                                int length = array.length;
                                int i4 = 0;
                                while (i4 < length) {
                                    final Object obj3 = array[i4];
                                    sb2.append('[').append(obj3.getClass().getName()).append(' ');
                                    ApplovinAdHook applovinAdHook = ApplovinAdHook.this;
                                    Object[] objArr = new Object[i3];
                                    objArr[0] = maxAd;
                                    boolean zCallMethod = applovinAdHook.callMethod(obj3, "onAdDisplayed", objArr);
                                    ApplovinAdHook applovinAdHook2 = ApplovinAdHook.this;
                                    Object[] objArr2 = new Object[i3];
                                    objArr2[0] = maxAd;
                                    applovinAdHook2.callMethod(obj3, "onRewardedVideoStarted", objArr2);
                                    if (!ApplovinAdHook.this.delayedMode()) {
                                        if (ApplovinAdHook.this.defReward != null) {
                                            ApplovinAdHook applovinAdHook3 = ApplovinAdHook.this;
                                            Object obj4 = ApplovinAdHook.this.defReward;
                                            Object[] objArr3 = new Object[2];
                                            objArr3[0] = maxAd;
                                            objArr3[i3] = obj4;
                                            if (applovinAdHook3.callMethod(obj3, "onUserRewarded", objArr3)) {
                                                i2 = 1;
                                            } else {
                                                i2 = 0;
                                            }
                                        } else {
                                            i2 = 0;
                                        }
                                        ApplovinAdHook applovinAdHook4 = ApplovinAdHook.this;
                                        Object[] objArr4 = new Object[i3];
                                        objArr4[0] = maxAd;
                                        boolean zCallMethod2 = applovinAdHook4.callMethod(obj3, "onRewardedVideoCompleted", objArr4)
                                                || applovinAdHook4.callInterfaceMethod(obj3,
                                                        "com.applovin.mediation.MaxRewardedAdListener",
                                                        "onRewardedVideoCompleted", maxAd);
                                        ApplovinAdHook applovinAdHook5 = ApplovinAdHook.this;
                                        Object[] objArr5 = new Object[i3];
                                        objArr5[0] = maxAd;
                                        sb2.append(" r=").append(i2).append(" c=").append(zCallMethod2 ? 1 : 0).append(" h=").append(applovinAdHook5.callMethod(obj3, "onAdHidden", objArr5) ? 1 : 0);
                                        if (i2 == 1) {
                                            ApplovinAdHook.this.markRewardSuccess();
                                        }
                                    } else {
                                        ApplovinAdHook.this.getHandler().postDelayed(new Runnable() {
                                            @Override // java.lang.Runnable
                                            public void run() {
                                                if (ApplovinAdHook.this.defReward != null) {
                                                    ApplovinAdHook.this.callMethod(obj3, "onUserRewarded", maxAd, ApplovinAdHook.this.defReward);
                                                }
                                                ApplovinAdHook.this.callMethod(obj3, "onRewardedVideoCompleted", maxAd);
                                                ApplovinAdHook.this.callMethod(obj3, "onAdHidden", maxAd);
                                            }
                                        }, 5000L);
                                    }
                                    sb2.append(" d=").append(zCallMethod ? 1 : 0).append("] ");
                                    i4++;
                                    i3 = 1;
                                }
                                XposedBridge.log(sb2.toString());
                                final Object[] cancelledListeners = array;
                                ApplovinAdHook.this.armFailsafe("AppLovin", new Runnable() {
                                    @Override
                                    public void run() {
                                        for (Object listener : cancelledListeners) {
                                            ApplovinAdHook.this.fireRewardCallbacks(listener, maxAd);
                                        }
                                    }
                                });
                                return;
                            }
                            return;
                        }
                        XposedBridge.log("RewardSkip OBSERVE showAd @" + (System.currentTimeMillis() % 1000000) + " adInstance=#" + System.identityHashCode(methodHookParam.thisObject) + " — ad NOT cancelled");
                        return;
                    }
                    methodHookParam.setResult((Object) null);
                    ApplovinAdHook.this.showToast("RewardSkip: reward still pending — please wait for it before opening another ad.");
                    XposedBridge.log("RewardSkip DUP-GUARD: ad tap blocked while reward pending");
                }
            };
            XposedBridge.hookAllMethods(this.claza, "showAd", this.showAdHook);
        } catch (Throwable th3) {
        }
    }

    public void hookNamedMethods(Class<?> cls, String str, XC_MethodHook xC_MethodHook) {
        HashSet hashSet = new HashSet();
        while (cls != null && cls != Object.class) {
            for (Method method : cls.getDeclaredMethods()) {
                if (method.getName().equals(str) && hashSet.add(method)) {
                    XposedBridge.hookMethod(method, xC_MethodHook);
                }
            }
            cls = cls.getSuperclass();
        }
    }

    private String dbLookup() {
        return MethodDatabase.lookup(this.context, this.context.getPackageName());
    }

    public void dbPut(String str) {
        MethodDatabase.put(this.context, this.context.getPackageName(), str);
    }

    public void dbRecord(String str, boolean z) {
        MethodDatabase.record(this.context, this.context.getPackageName(), str, z);
    }

    private void initAuto() {
        String strDbLookup = dbLookup();
        if (strDbLookup == null || strDbLookup.length() == 0) {
            if (this.backendDelays.length > 0) {
                strDbLookup = "delayed:" + this.backendDelays[0];
                dbPut(strDbLookup);
                XposedBridge.log("RewardSkip AUTO: seeded " + strDbLookup + " from manual backend-delay config for " + this.context.getPackageName());
            } else {
                strDbLookup = "learning";
                dbPut("learning");
                XposedBridge.log("RewardSkip AUTO: no profile for " + this.context.getPackageName() + " — watching one real ad to learn its reward flow");
            }
        }
        parseProfile(strDbLookup);
        XposedBridge.log("RewardSkip AUTO: strategy=" + strDbLookup + " for " + this.context.getPackageName());
    }

    public void parseProfile(String str) {
        this.strategy = "instant";
        this.strategyDelay = 0;
        this.strategyClick = false;
        this.learning = false;
        this.learnScheduled = false;
        if (str == null || str.length() == 0) {
            return;
        }
        String strTrim = str.trim();
        if (strTrim.endsWith("+click")) {
            this.strategyClick = true;
            strTrim = strTrim.substring(0, strTrim.length() - 6);
        }
        if (strTrim.equals("learning")) {
            this.strategy = "learning";
            this.learning = true;
            return;
        }
        if (strTrim.equals("observe")) {
            this.strategy = "observe";
            return;
        }
        if (strTrim.equals("instant")) {
            this.strategy = "instant";
            return;
        }
        if (strTrim.startsWith("delayed:")) {
            this.strategy = "delayed";
            try {
                this.strategyDelay = Integer.parseInt(strTrim.substring(8));
            } catch (Throwable th) {
                this.strategyDelay = 2;
            }
            if (this.strategyDelay < 0) {
                this.strategyDelay = 0;
            }
        }
    }

    private String profileString(String str) {
        return this.strategyClick ? str + "+click" : str;
    }

    public String currentProfile() {
        return profileString(this.strategyDelay > 0 ? "delayed:" + this.strategyDelay : "instant");
    }

    public void scheduleLearnTimeout() {
        if (this.learnScheduled) {
            return;
        }
        this.learnScheduled = true;
        getHandler().postDelayed(new Runnable() {
            @Override // java.lang.Runnable
            public void run() {
                if (ApplovinAdHook.this.learning) {
                    ApplovinAdHook.this.learning = false;
                    ApplovinAdHook.this.dbPut("delayed:2");
                    ApplovinAdHook.this.parseProfile("delayed:2");
                    XposedBridge.log("RewardSkip AUTO: no callbacks from the real ad within 120s; trying delayed:2 and self-correcting");
                }
            }
        }, 120000L);
    }

    public void recordLearning(String str) {
        String strProfileString;
        int iRound;
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (str.equals("onAdDisplayed")) {
            this.learnDisplayed = jCurrentTimeMillis;
            return;
        }
        if (str.equals("onAdClicked")) {
            this.learnClicked = true;
            return;
        }
        if (str.equals("onUserRewarded")) {
            this.learnRewarded = true;
            return;
        }
        if (str.equals("onAdHidden")) {
            if (this.learnRewarded) {
                if (this.learnDisplayed > 0) {
                    double d = jCurrentTimeMillis - this.learnDisplayed;
                    Double.isNaN(d);
                    iRound = (int) Math.round(d / 1000.0d);
                } else {
                    iRound = 2;
                }
                int i = iRound >= 2 ? iRound : 2;
                if (i > 60) {
                    i = 60;
                }
                strProfileString = profileString("delayed:" + i);
                XposedBridge.log("RewardSkip AUTO: learned " + strProfileString + " (display→reward " + i + "s, clicked=" + this.learnClicked + ")");
                showToast("RewardSkip: learned this game's reward flow; ads will be skipped automatically.");
            } else {
                XposedBridge.log("RewardSkip AUTO: real ad finished without a reward callback; trying delayed:2 and self-correcting");
                strProfileString = "delayed:2";
            }
            this.learning = false;
            dbPut(strProfileString);
            parseProfile(strProfileString);
        }
    }

    public void autoSkip(XC_MethodHook.MethodHookParam methodHookParam, final Object[] objArr, final Object obj) {
        methodHookParam.setResult((Object) null);
        this.rewardPending = true;
        showToast("RewardSkip: ad skipped. The reward will arrive in a few minutes — please wait.");
        for (Object obj2 : objArr) {
            callMethod(obj2, "onAdDisplayed", obj);
            callMethod(obj2, "onRewardedVideoStarted", obj);
            if (this.strategyClick) {
                callMethod(obj2, "onAdClicked", obj);
            }
        }
        XposedBridge.log("RewardSkip AUTO: skipping ad with " + currentProfile() + " (click=" + this.strategyClick + ", adInstance=" + System.identityHashCode(methodHookParam.thisObject) + ", ad=" + System.identityHashCode(obj) + ")");
        armFailsafe("AppLovin", new Runnable() {
            @Override
            public void run() {
                fireAutoReward(objArr, obj);
            }
        });
        getHandler().postDelayed(new Runnable() {
            @Override // java.lang.Runnable
            public void run() {
                ApplovinAdHook.this.fireAutoReward(objArr, obj);
            }
        }, ((long) this.strategyDelay) * 1000);
    }

    /** Idempotent full AppLovin rewarded callback sequence (used by skip and failsafe refire). */
    private void fireRewardCallbacks(Object listener, Object maxAd) {
        callInterfaceMethod(listener, "com.applovin.mediation.MaxAdListener", "onAdDisplayed", maxAd);
        callInterfaceMethod(listener, "com.applovin.mediation.MaxRewardedAdListener", "onRewardedVideoStarted", maxAd);
        if (this.defReward != null) {
            callMethod(listener, "onUserRewarded", maxAd, this.defReward);
        }
        boolean completed = callMethod(listener, "onRewardedVideoCompleted", maxAd)
                || callInterfaceMethod(listener, "com.applovin.mediation.MaxRewardedAdListener", "onRewardedVideoCompleted", maxAd);
        callMethod(listener, "onAdHidden", maxAd);
        if (completed) {
            markRewardSuccess();
        }
    }

    public void fireAutoReward(final Object[] objArr, final Object obj) {
        for (Object obj2 : objArr) {
            if (this.defReward != null) {
                callMethod(obj2, "onUserRewarded", obj, this.defReward);
            }
            callMethod(obj2, "onRewardedVideoCompleted", obj);
            callMethod(obj2, "onAdHidden", obj);
        }
        final int i = this.loadCount;
        final int i2 = this.autoJsCount;
        XposedBridge.log("RewardSkip AUTO: reward/close callbacks fired");
        getHandler().postDelayed(new Runnable() {
            @Override // java.lang.Runnable
            public void run() {
                if (ApplovinAdHook.this.loadCount > i || ApplovinAdHook.this.autoJsCount > i2) {
                    ApplovinAdHook.this.rewardPending = false;
                    ApplovinAdHook.this.dbRecord(ApplovinAdHook.this.currentProfile(), true);
                    ApplovinAdHook.this.markRewardSuccess();
                    XposedBridge.log("RewardSkip AUTO: success signal seen — keeping " + ApplovinAdHook.this.currentProfile());
                } else {
                    ApplovinAdHook.this.dbRecord(ApplovinAdHook.this.currentProfile(), false);
                    ApplovinAdHook.this.escalate(objArr, obj);
                }
            }
        }, 15000L);
    }

    public void escalate(final Object[] objArr, final Object obj) {
        int iNextDelay = nextDelay(this.strategyDelay);
        if (iNextDelay < 0) {
            this.rewardPending = false;
            dbPut("observe");
            parseProfile("observe");
            XposedBridge.log("RewardSkip AUTO: no method credited the reward — falling back to real ads");
            showToast("RewardSkip: no skip method worked here; real ads will play until this is re-learned.");
            return;
        }
        this.strategy = "delayed";
        this.strategyDelay = iNextDelay;
        dbPut(profileString("delayed:" + iNextDelay));
        XposedBridge.log("RewardSkip AUTO: no success signal, escalating to " + iNextDelay + "s");
        getHandler().postDelayed(new Runnable() {
            @Override // java.lang.Runnable
            public void run() {
                ApplovinAdHook.this.fireAutoReward(objArr, obj);
            }
        }, ((long) iNextDelay) * 1000);
    }

    private static int nextDelay(int i) {
        int[] iArr = {2, 5, 10, 20, 45, 60};
        for (int i2 = 0; i2 < 6; i2++) {
            int i3 = iArr[i2];
            if (i3 > i) {
                return i3;
            }
        }
        return -1;
    }

    public void fireCheckpoint(final Object[] objArr, final int i) {
        if (i >= this.backendDelays.length) {
            this.rewardPending = false;
            XposedBridge.log("RewardSkip CHECKPOINT: all delays exhausted, pending cleared");
        } else {
            final int i2 = this.backendDelays[i];
            getHandler().postDelayed(new Runnable() {
                @Override // java.lang.Runnable
                public void run() {
                    for (Object obj : objArr) {
                        ApplovinAdHook.this.callMethod(obj, "onUserRewarded", ApplovinAdHook.this.maxAd, ApplovinAdHook.this.defReward);
                        ApplovinAdHook.this.callMethod(obj, "onRewardedVideoCompleted", ApplovinAdHook.this.maxAd);
                        ApplovinAdHook.this.callMethod(obj, "onAdHidden", ApplovinAdHook.this.maxAd);
                    }
                    final int i3 = ApplovinAdHook.this.loadCount;
                    XposedBridge.log("RewardSkip CHECKPOINT " + i2 + "s fired");
                    ApplovinAdHook.this.getHandler().postDelayed(new Runnable() {
                        @Override // java.lang.Runnable
                        public void run() {
                            if (ApplovinAdHook.this.loadCount > i3) {
                                ApplovinAdHook.this.rewardPending = false;
                                ApplovinAdHook.this.markRewardSuccess();
                                XposedBridge.log("RewardSkip CHECKPOINT success at " + i2 + "s, pending cleared");
                            } else {
                                XposedBridge.log("RewardSkip CHECKPOINT " + i2 + "s no signal, escalating");
                                ApplovinAdHook.this.fireCheckpoint(objArr, i + 1);
                            }
                        }
                    }, 3000L);
                }
            }, ((long) i2) * 1000);
        }
    }

    public void showToast(final String str) {
        try {
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override // java.lang.Runnable
                public void run() {
                    try {
                        Toast.makeText(ApplovinAdHook.this.context, str, 1).show();
                    } catch (Throwable th) {
                    }
                }
            });
        } catch (Throwable th) {
        }
    }

    public void showDelayNotice() {
        showToast("RewardSkip: ad skipped. The reward will arrive in a few minutes — please wait.");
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
