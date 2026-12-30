package dev.jhonkeithman123.skipreward;

import android.content.Context;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.LinkedHashMap;
import java.util.Map;

public final class MethodDatabase {
    public static final String GLOBAL_PATH = "/data/local/tmp/rewardskip_methods.json";
    private static final String LOCAL_NAME = "rewardskip_methods.json";

    private MethodDatabase() {
    }

    public static String lookup(Context context, String str) {
        String entry = readEntry(localFile(context), str);
        return entry.length() > 0 ? entry : readEntry(new File(GLOBAL_PATH), str);
    }

    public static void put(Context context, String str, String str2) {
        writeEntry(context, str, str2, -1);
    }

    public static void record(Context context, String str, String str2, boolean z) {
        writeEntry(context, str, str2, z ? 1 : 0);
    }

    private static File localFile(Context context) {
        try {
            File externalFilesDir = context.getExternalFilesDir(null);
            if (externalFilesDir != null) {
                return new File(externalFilesDir, LOCAL_NAME);
            }
        } catch (Throwable th) {
        }
        return new File(context.getFilesDir(), LOCAL_NAME);
    }

    private static String readEntry(File file, String str) {
        Map<String, Object> mapAsObj;
        try {
            if (!file.exists()) {
                return "";
            }
            BufferedReader bufferedReader = new BufferedReader(new FileReader(file));
            StringBuilder sb = new StringBuilder();
            while (true) {
                String line = bufferedReader.readLine();
                if (line == null) {
                    break;
                }
                sb.append(line).append('\n');
            }
            bufferedReader.close();
            Map<String, Object> mapAsObj2 = Json.asObj(Json.parse(sb.toString()));
            if (mapAsObj2 == null || (mapAsObj = Json.asObj(mapAsObj2.get(str))) == null) {
                return "";
            }
            String str2 = Json.str(mapAsObj, "method", "instant");
            Object obj = mapAsObj.get("delay");
            long jLongValue = obj instanceof Number ? ((Number) obj).longValue() : 0L;
            String str3 = str2 + (jLongValue > 0 ? ":" + jLongValue : "") + (Boolean.TRUE.equals(mapAsObj.get("click")) ? "+click" : "");
            return str3.length() == 0 ? "" : str3;
        } catch (Throwable th) {
            return "";
        }
    }

    private static void writeEntry(Context context, String str, String str2, int i) {
        String strTrim;
        boolean z;
        long j;
        File fileLocalFile = localFile(context);
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<String, Object>();
        try {
            if (fileLocalFile.exists()) {
                BufferedReader bufferedReader = new BufferedReader(new FileReader(fileLocalFile));
                StringBuilder sb = new StringBuilder();
                while (true) {
                    String line = bufferedReader.readLine();
                    if (line == null) {
                        break;
                    } else {
                        sb.append(line).append('\n');
                    }
                }
                bufferedReader.close();
                Map<String, Object> mapAsObj = Json.asObj(Json.parse(sb.toString()));
                if (mapAsObj != null) {
                    linkedHashMap.putAll(mapAsObj);
                }
            }
        } catch (Throwable th) {
        }
        long j2 = 0;
        if (str2 != null && str2.length() > 0) {
            strTrim = str2.trim();
            if (strTrim.endsWith("+click")) {
                strTrim = strTrim.substring(0, strTrim.length() - 6);
                z = true;
            } else {
                z = false;
            }
            if (strTrim.startsWith("delayed:")) {
                try {
                    j = Long.parseLong(strTrim.substring(8));
                } catch (Throwable th2) {
                    j = 2;
                }
                strTrim = "delayed";
                j2 = j;
            }
        } else {
            strTrim = "instant";
            z = false;
        }
        Map<String, Object> mapAsObj2 = Json.asObj(linkedHashMap.get(str));
        if (mapAsObj2 == null) {
            mapAsObj2 = new LinkedHashMap();
            linkedHashMap.put(str, mapAsObj2);
        }
        mapAsObj2.put("method", strTrim);
        mapAsObj2.put("delay", Long.valueOf(j2));
        mapAsObj2.put("click", Boolean.valueOf(z));
        long jNumber = number(mapAsObj2.get("success"));
        long jNumber2 = number(mapAsObj2.get("fail"));
        if (i > 0) {
            jNumber++;
        } else if (i == 0) {
            jNumber2++;
        }
        mapAsObj2.put("success", Long.valueOf(jNumber));
        mapAsObj2.put("fail", Long.valueOf(jNumber2));
        StringBuilder sb2 = new StringBuilder("{\n");
        int i2 = 0;
        for (Map.Entry<String, Object> entry : linkedHashMap.entrySet()) {
            int i3 = i2 + 1;
            if (i2 > 0) {
                sb2.append(",\n");
            }
            sb2.append("  ").append(quote((String) entry.getKey())).append(": {");
            Map<String, Object> mapAsObj3 = Json.asObj(entry.getValue());
            if (mapAsObj3 != null) {
                sb2.append("\"method\": ").append(quote(String.valueOf(mapAsObj3.get("method"))));
                sb2.append(", \"delay\": ").append(number(mapAsObj3.get("delay")));
                sb2.append(", \"click\": ").append(Boolean.TRUE.equals(mapAsObj3.get("click")));
                sb2.append(", \"success\": ").append(number(mapAsObj3.get("success")));
                sb2.append(", \"fail\": ").append(number(mapAsObj3.get("fail")));
            }
            sb2.append('}');
            i2 = i3;
        }
        sb2.append("\n}\n");
        try {
            FileWriter fileWriter = new FileWriter(fileLocalFile, false);
            fileWriter.write(sb2.toString());
            fileWriter.close();
        } catch (Throwable th3) {
        }
    }

    private static long number(Object obj) {
        if (obj instanceof Number) {
            return ((Number) obj).longValue();
        }
        return 0L;
    }

    private static String quote(String str) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < str.length(); i++) {
            char cCharAt = str.charAt(i);
            if (cCharAt == '\"' || cCharAt == '\\') {
                sb.append('\\');
            }
            sb.append(cCharAt);
        }
        return sb.append('\"').toString();
    }
}
