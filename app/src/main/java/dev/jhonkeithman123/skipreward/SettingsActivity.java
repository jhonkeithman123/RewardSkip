package dev.jhonkeithman123.skipreward;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.FileOutputStream;
import java.io.FileReader;

public class SettingsActivity extends Activity {
    private static final String ACCENT = "#6C7BFF";
    private static final String BG = "#0F1117";
    private static final String CARD = "#1C2030";
    private static final String KEY_MODE = "mode";
    private static final String KEY_NOTICE = "show_notice";
    private static final String MODE_DELAYED = "delayed";
    private static final String MODE_FILE = "/data/local/tmp/skip_mode.txt";
    private static final String MODE_INSTANT = "instant";
    private static final String MUTED = "#9AA3B2";
    private static final String NOTICE_FILE = "/data/local/tmp/rewardskip_notice.txt";
    private static final String PREFS = "rewardskip";
    private static final String WHITE = "#F2F4FF";
    private TextView tvMode;
    private TextView tvNotice;

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setTitle("RewardSkip settings");
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(Color.parseColor(BG));
        linearLayout.setGravity(1);
        int iDp = dp(16);
        linearLayout.setPadding(iDp, dp(24), iDp, iDp);
        TextView textView = new TextView(this);
        textView.setText("REWARDSKIP");
        textView.setTextColor(Color.parseColor(ACCENT));
        textView.setTextSize(20.0f);
        textView.setTypeface(null, 1);
        textView.setLetterSpacing(2.0f);
        linearLayout.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText("Reward-ad skipper for Xposed / LSPosed / Vector");
        textView2.setTextColor(Color.parseColor(MUTED));
        textView2.setTextSize(12.0f);
        textView2.setPadding(0, dp(4), 0, dp(18));
        linearLayout.addView(textView2);
        LinearLayout linearLayoutCard = card();
        TextView textView3 = new TextView(this);
        textView3.setText("SKIP MODE");
        textView3.setTextColor(Color.parseColor(ACCENT));
        textView3.setTextSize(11.0f);
        textView3.setTypeface(null, 1);
        textView3.setLetterSpacing(1.0f);
        linearLayoutCard.addView(textView3);
        this.tvMode = new TextView(this);
        this.tvMode.setTextSize(15.0f);
        this.tvMode.setTextColor(Color.parseColor(WHITE));
        this.tvMode.setPadding(0, dp(8), 0, dp(12));
        linearLayoutCard.addView(this.tvMode);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.addView(button("INSTANT", new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsActivity.this.m0lambda$onCreate$0$comopencoderewardskipSettingsActivity(view);
            }
        }));
        Button button = button("DELAYED (~5s)", new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsActivity.this.m1lambda$onCreate$1$comopencoderewardskipSettingsActivity(view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.leftMargin = dp(8);
        button.setLayoutParams(layoutParams);
        linearLayout2.addView(button);
        linearLayoutCard.addView(linearLayout2);
        linearLayout.addView(linearLayoutCard);
        LinearLayout linearLayoutCard2 = card();
        TextView textView4 = new TextView(this);
        textView4.setText("LAUNCH NOTICE");
        textView4.setTextColor(Color.parseColor(ACCENT));
        textView4.setTextSize(11.0f);
        textView4.setTypeface(null, 1);
        textView4.setLetterSpacing(1.0f);
        linearLayoutCard2.addView(textView4);
        this.tvNotice = new TextView(this);
        this.tvNotice.setTextSize(15.0f);
        this.tvNotice.setTextColor(Color.parseColor(WHITE));
        this.tvNotice.setPadding(0, dp(8), 0, dp(12));
        linearLayoutCard2.addView(this.tvNotice);
        TextView textView5 = new TextView(this);
        textView5.setText("Show a short toast when a patched app or game opens, confirming RewardSkip is active in it.");
        textView5.setTextColor(Color.parseColor(MUTED));
        textView5.setTextSize(12.0f);
        textView5.setPadding(0, 0, 0, dp(10));
        linearLayoutCard2.addView(textView5);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.addView(button("ON", new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsActivity.this.m2lambda$onCreate$2$comopencoderewardskipSettingsActivity(view);
            }
        }));
        Button button2 = button("OFF", new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsActivity.this.m3lambda$onCreate$3$comopencoderewardskipSettingsActivity(view);
            }
        });
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams2.leftMargin = dp(8);
        button2.setLayoutParams(layoutParams2);
        linearLayout3.addView(button2);
        linearLayoutCard2.addView(linearLayout3);
        linearLayout.addView(linearLayoutCard2);
        LinearLayout linearLayoutCard3 = card();
        TextView textView6 = new TextView(this);
        textView6.setText("GAME SCOPE");
        textView6.setTextColor(Color.parseColor(ACCENT));
        textView6.setTextSize(11.0f);
        textView6.setTypeface(null, 1);
        textView6.setLetterSpacing(1.0f);
        linearLayoutCard3.addView(textView6);
        TextView textView7 = new TextView(this);
        textView7.setText("Scope is stored by the Xposed framework (root-only), so it cannot be changed from here. Open your framework manager, select RewardSkip, then check the games in its Scope tab.");
        textView7.setTextColor(Color.parseColor(MUTED));
        textView7.setTextSize(13.0f);
        textView7.setPadding(0, dp(8), 0, dp(12));
        linearLayoutCard3.addView(textView7);
        linearLayoutCard3.addView(button("OPEN FRAMEWORK MANAGER", new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                SettingsActivity.this.m4lambda$onCreate$4$comopencoderewardskipSettingsActivity(view);
            }
        }));
        linearLayout.addView(linearLayoutCard3);
        LinearLayout linearLayoutCard4 = card();
        TextView textView8 = new TextView(this);
        textView8.setText("Changes to mode apply to newly launched games. To see which ad SDKs were detected and how many hooks installed, check the 'RewardSkip self-check' line in the framework log.");
        textView8.setTextColor(Color.parseColor(MUTED));
        textView8.setTextSize(12.0f);
        linearLayoutCard4.addView(textView8);
        linearLayout.addView(linearLayoutCard4);
        setContentView(linearLayout);
        refresh();
    }

    /* synthetic */ void m0lambda$onCreate$0$comopencoderewardskipSettingsActivity(View view) {
        setMode(MODE_INSTANT);
    }

    /* synthetic */ void m1lambda$onCreate$1$comopencoderewardskipSettingsActivity(View view) {
        setMode(MODE_DELAYED);
    }

    /* synthetic */ void m2lambda$onCreate$2$comopencoderewardskipSettingsActivity(View view) {
        setNotice(true);
    }

    /* synthetic */ void m3lambda$onCreate$3$comopencoderewardskipSettingsActivity(View view) {
        setNotice(false);
    }

    /* synthetic */ void m4lambda$onCreate$4$comopencoderewardskipSettingsActivity(View view) {
        openManager();
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        String str;
        String mode = readMode();
        TextView textView = this.tvMode;
        if (mode.equals(MODE_DELAYED)) {
            str = "DELAYED - ad plays ~5s, then reward is granted";
        } else {
            str = "INSTANT - ad skipped, reward granted immediately";
        }
        textView.setText(str);
        this.tvNotice.setText(readNotice() ? "ON - a toast appears on game launch" : "OFF - no launch toast");
    }

    private boolean readNotice() {
        try {
            return getSharedPreferences(PREFS, 0).getBoolean(KEY_NOTICE, true);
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

    private void setNotice(boolean z) {
        try {
            getSharedPreferences(PREFS, 0).edit().putBoolean(KEY_NOTICE, z).commit();
        } catch (Throwable th) {
        }
        try {
            FileOutputStream fileOutputStream = new FileOutputStream(NOTICE_FILE);
            fileOutputStream.write((z ? "on" : "off").getBytes("UTF-8"));
            fileOutputStream.close();
        } catch (Throwable th2) {
        }
        refresh();
        Toast.makeText(this, "Launch notice: " + (z ? "ON" : "OFF"), 0).show();
    }

    private String readMode() {
        try {
            String string = getSharedPreferences(PREFS, 0).getString(KEY_MODE, MODE_INSTANT);
            if (MODE_DELAYED.equals(string) || MODE_INSTANT.equals(string)) {
                return string;
            }
        } catch (Throwable th) {
        }
        try {
            BufferedReader bufferedReader = new BufferedReader(new FileReader(MODE_FILE));
            String line = bufferedReader.readLine();
            bufferedReader.close();
            return (line == null || !line.trim().equals(MODE_DELAYED)) ? MODE_INSTANT : MODE_DELAYED;
        } catch (Throwable th2) {
        }
        return MODE_INSTANT;
    }

    private void setMode(String str) {
        try {
            getSharedPreferences(PREFS, 0).edit().putString(KEY_MODE, str).commit();
        } catch (Throwable th) {
        }
        try {
            FileOutputStream fileOutputStream = new FileOutputStream(MODE_FILE);
            fileOutputStream.write(str.getBytes("UTF-8"));
            fileOutputStream.close();
        } catch (Throwable th2) {
        }
        refresh();
        Toast.makeText(this, "Mode: " + str + " (restart the game)", 0).show();
    }

    private void openManager() {
        String[] strArr = {"org.lsposed.manager", "de.robv.android.xposed.installer", "com.topjohnwu.magisk"};
        for (int i = 0; i < 3; i++) {
            Intent launchIntentForPackage = getPackageManager().getLaunchIntentForPackage(strArr[i]);
            if (launchIntentForPackage != null) {
                startActivity(launchIntentForPackage);
                return;
            }
        }
        Toast.makeText(this, "No Xposed manager found", 0).show();
    }

    private LinearLayout card() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(Color.parseColor(CARD));
        gradientDrawable.setCornerRadius(dp(18));
        linearLayout.setBackground(gradientDrawable);
        linearLayout.setPadding(dp(18), dp(16), dp(18), dp(16));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.bottomMargin = dp(12);
        linearLayout.setLayoutParams(layoutParams);
        return linearLayout;
    }

    private Button button(String str, View.OnClickListener onClickListener) {
        Button button = new Button(this);
        button.setText(str);
        button.setTextColor(-1);
        button.setTextSize(12.0f);
        button.setAllCaps(true);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(Color.parseColor("#2A3050"));
        gradientDrawable.setCornerRadius(dp(10));
        button.setBackground(gradientDrawable);
        button.setOnClickListener(onClickListener);
        return button;
    }

    private int dp(int i) {
        return (int) (i * getResources().getDisplayMetrics().density);
    }
}
