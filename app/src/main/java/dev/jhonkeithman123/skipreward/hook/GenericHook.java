package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import dev.jhonkeithman123.skipreward.Json;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import java.io.BufferedReader;
import java.io.FileReader;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class GenericHook extends BaseHook {
    private static final String CONFIG = "/data/local/tmp/rewardskip_generic.json";

    public GenericHook(Context context) {
        super(context);
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected String targetPackageName() {
        return null;
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected boolean isTarget() {
        return true;
    }

    @Override // dev.jhonkeithman123.skipreward.hook.BaseHook
    protected void runHook() throws Throwable {
        Map<String, Object> mapAsObj;
        List<Object> listAsArr;
        String all = readAll(CONFIG);
        if (all == null || all.length() == 0 || (mapAsObj = Json.asObj(Json.parse(all))) == null || (listAsArr = Json.asArr(mapAsObj.get("recipes"))) == null) {
            return;
        }
        Iterator<Object> it = listAsArr.iterator();
        while (it.hasNext()) {
            Map<String, Object> mapAsObj2 = Json.asObj(it.next());
            if (mapAsObj2 != null && !Boolean.FALSE.equals(mapAsObj2.get("enabled"))) {
                try {
                    install(mapAsObj2);
                } catch (Throwable th) {
                    XposedBridge.log("RewardSkip generic recipe '" + Json.str(mapAsObj2, "name", "?") + "' failed: " + th);
                }
            }
        }
    }

    private void install(Map<String, Object> map) {
        Class<?> clsFindClass;
        Class<?> clsFindClass2;
        String str = Json.str(map, "class", "");
        String str2 = Json.str(map, "showMethod", "show");
        if (str.length() == 0 || (clsFindClass = findClass(str)) == null) {
            return;
        }
        final State state = new State();
        String str3 = Json.str(map, "rewardClass", "");
        String str4 = Json.str(map, "rewardField", "");
        if (str3.length() > 0) {
            try {
                Class<?> clsFindClass3 = findClass(str3);
                if (clsFindClass3 != null) {
                    if (str4.length() > 0) {
                        state.reward = clsFindClass3.getDeclaredField(str4).get(null);
                    } else {
                        String str5 = Json.str(map, "rewardMethod", "");
                        if (str5.length() > 0) {
                            state.reward = clsFindClass3.getDeclaredMethod(str5, new Class[0]).invoke(null, new Object[0]);
                        }
                    }
                }
            } catch (Throwable th) {
            }
        }
        String str6 = Json.str(map, "loadClass", "");
        String str7 = Json.str(map, "loadMethod", "onAdLoaded");
        if (str6.length() > 0 && (clsFindClass2 = findClass(str6)) != null) {
            XposedBridge.hookAllMethods(clsFindClass2, str7, new XC_MethodHook() {
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    if (methodHookParam.args.length <= 0 || methodHookParam.args[0] == null) {
                        return;
                    }
                    state.ad = methodHookParam.args[0];
                }
            });
        }
        String str8 = Json.str(map, "listenerSetter", "");
        if (str8.length() > 0) {
            XposedBridge.hookAllMethods(clsFindClass, str8, new XC_MethodHook() {
                protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                    if (methodHookParam.args.length <= 0 || methodHookParam.args[0] == null) {
                        return;
                    }
                    state.listener = methodHookParam.args[0];
                }
            });
        }
        final List<Object> listAsArr = Json.asArr(map.get("callbacks"));
        if (listAsArr == null || listAsArr.size() == 0) {
            return;
        }
        XposedBridge.hookAllMethods(clsFindClass, str2, new XC_MethodHook() {
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam methodHookParam) {
                boolean zCallMethod;
                Iterator it = listAsArr.iterator();
                while (true) {
                    Object obj = null;
                    if (it.hasNext()) {
                        Map<String, Object> mapAsObj = Json.asObj(it.next());
                        if (mapAsObj != null) {
                            String str9 = Json.str(mapAsObj, "method", "");
                            if (str9.length() != 0) {
                                String str10 = Json.str(mapAsObj, "on", "listener");
                                if ("ad".equals(str10)) {
                                    obj = state.ad;
                                } else if ("arg".equals(str10)) {
                                    int iIntOf = GenericHook.intOf(mapAsObj.get("argIndex"), 0);
                                    if (iIntOf >= 0 && iIntOf < methodHookParam.args.length) {
                                        obj = methodHookParam.args[iIntOf];
                                    }
                                } else {
                                    obj = state.listener;
                                }
                                if (obj != null) {
                                    String str11 = Json.str(mapAsObj, "arg", "");
                                    if ("reward".equals(str11)) {
                                        zCallMethod = GenericHook.this.callMethod(obj, str9, state.reward);
                                    } else {
                                        zCallMethod = "ad".equals(str11) ? GenericHook.this.callMethod(obj, str9, state.ad) : GenericHook.this.callMethod(obj, str9, new Object[0]);
                                    }
                                    if (!zCallMethod) {
                                        XposedBridge.log("RewardSkip generic: callback " + str9 + " not found on " + obj.getClass().getName());
                                    }
                                }
                            }
                        }
                    } else {
                        methodHookParam.setResult((Object) null);
                        return;
                    }
                }
            }
        });
    }

    public static int intOf(Object obj, int i) {
        if (obj instanceof Long) {
            return ((Long) obj).intValue();
        }
        return obj instanceof Double ? ((Double) obj).intValue() : i;
    }

    private static final class State {
        Object ad;
        Object listener;
        Object reward;

        private State() {
        }
    }

    private static String readAll(String str) {
        StringBuilder sb = new StringBuilder();
        try {
            BufferedReader bufferedReader = new BufferedReader(new FileReader(str));
            while (true) {
                String line = bufferedReader.readLine();
                if (line != null) {
                    if (!line.trim().startsWith("//")) {
                        sb.append(line).append('\n');
                    }
                } else {
                    bufferedReader.close();
                    return sb.toString();
                }
            }
        } catch (Throwable th) {
            return null;
        }
    }
}
