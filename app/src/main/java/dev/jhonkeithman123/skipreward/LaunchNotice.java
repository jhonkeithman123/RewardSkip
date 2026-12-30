package dev.jhonkeithman123.skipreward;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import android.widget.Toast;
import de.robv.android.xposed.XposedBridge;
import java.io.BufferedReader;
import java.io.FileReader;

public final class LaunchNotice {
    private static final String KEY_NOTICE = "show_notice";
    private static final String NOTICE_FILE = "/data/local/tmp/rewardskip_notice.txt";
    private static final String PREFS_NAME = "rewardskip";
    private static final String PREFS_PACKAGE = "dev.jhonkeithman123.skipreward";

    private LaunchNotice() {
    }

    public static void show(final Context context, final int i, final int i2) {
        if (context == null || context.getPackageName().equals(LaunchNotice.class.getPackage().getName()) || !enabled()) {
            return;
        }
        final CharSequence charSequenceAppLabel = appLabel(context);
        final String str = delayedMode() ? "delayed ~5s" : "instant";
        try {
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override // java.lang.Runnable
                public void run() {
                    try {
                        TextView textView = new TextView(context);
                        textView.setText("RewardSkip active  •  " + ((Object) charSequenceAppLabel) + "  •  " + str + "  •  hooks " + i + "/" + i2);
                        textView.setTextColor(Color.parseColor("#F2F4FF"));
                        textView.setTextSize(13.0f);
                        textView.setPadding(LaunchNotice.dp(context, 18), LaunchNotice.dp(context, 11), LaunchNotice.dp(context, 18), LaunchNotice.dp(context, 11));
                        GradientDrawable gradientDrawable = new GradientDrawable();
                        gradientDrawable.setColor(Color.parseColor("#1C2030"));
                        gradientDrawable.setCornerRadius(LaunchNotice.dp(context, 20));
                        textView.setBackground(gradientDrawable);
                        Toast toastMakeText = Toast.makeText(context, "", 1);
                        toastMakeText.setView(textView);
                        toastMakeText.setGravity(49, 0, LaunchNotice.dp(context, 80));
                        toastMakeText.show();
                    } catch (Throwable th) {
                        LaunchNotice.log("notice view failed: " + th);
                    }
                }
            }, 1500L);
        } catch (Throwable th) {
            log("notice post failed: " + th);
        }
    }

    private static CharSequence appLabel(Context context) {
        try {
            CharSequence applicationLabel = context.getPackageManager().getApplicationLabel(context.getApplicationInfo());
            if (applicationLabel != null && applicationLabel.length() > 0) {
                return applicationLabel;
            }
        } catch (Throwable th) {
        }
        return context.getPackageName();
    }

    private static boolean enabled() {
        try {
            Class<?> cls = Class.forName("de.robv.android.xposed.XSharedPreferences");
            return ((Boolean) cls.getMethod("getBoolean", String.class, Boolean.TYPE).invoke(cls.getConstructor(String.class, String.class).newInstance(PREFS_PACKAGE, PREFS_NAME), KEY_NOTICE, true)).booleanValue();
        } catch (Throwable th) {
            try {
                BufferedReader bufferedReader = new BufferedReader(new FileReader(NOTICE_FILE));
                String line = bufferedReader.readLine();
                bufferedReader.close();
                if (line != null) {
                    String lowerCase = line.trim().toLowerCase();
                    return (lowerCase.equals("off") || lowerCase.equals("0") || lowerCase.equals("false")) ? false : true;
                }
            } catch (Throwable th2) {
            }
            return true;
        }
    }

    private static boolean delayedMode() {
        try {
            Class<?> cls = Class.forName("de.robv.android.xposed.XSharedPreferences");
            String str = (String) cls.getMethod("getString", String.class, String.class).invoke(cls.getConstructor(String.class, String.class).newInstance(PREFS_PACKAGE, PREFS_NAME), "mode", "instant");
            if (str != null) {
                return str.trim().equals("delayed");
            }
        } catch (Throwable ignore) {
        }
        try {
            BufferedReader bufferedReader = new BufferedReader(new FileReader("/data/local/tmp/skip_mode.txt"));
            String line = bufferedReader.readLine();
            bufferedReader.close();
            return line != null && line.trim().equals("delayed");
        } catch (Throwable th) {
            return false;
        }
    }

    public static int dp(Context context, int i) {
        return (int) (i * context.getResources().getDisplayMetrics().density);
    }

    public static void log(String str) {
        try {
            XposedBridge.log("RewardSkip: " + str);
        } catch (Throwable th) {
        }
    }
}
