package dev.jhonkeithman123.skipreward;

import android.content.Context;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;

public final class SelfCheck {
    private static final String[][] SDK_CLASSES = {new String[]{"AppLovin", "com.applovin.mediation.ads.MaxRewardedAd"}, new String[]{"LevelPlay", "com.unity3d.mediation.rewarded.LevelPlayRewardedAd"}, new String[]{"Mintegral", "com.mbridge.msdk.reward.player.MBRewardVideoActivity"}, new String[]{"AdMob", "com.google.android.gms.ads.rewarded.RewardedAd"}, new String[]{"Pangle", "com.bytedance.sdk.openadsdk.TTRewardVideoAd"}, new String[]{"GDT", "com.qq.e.ads.rewardvideo.RewardVideoAD"}, new String[]{"Kuaishou", "com.kwad.sdk.api.KsAdSDKImpl"}, new String[]{"Baidu", "com.baidu.mobads.sdk.api.RewardVideoAd"}, new String[]{"Sigmob", "com.sigmob.windad.rewardVideo.WindRewardVideoAd"}, new String[]{"Vungle", "com.vungle.warren.Vungle"}, new String[]{"UnityAds", "com.unity3d.ads.UnityAds"}, new String[]{"HyprMX", "com.hyprmx.android.sdk.core.HyprMX"}, new String[]{"GmaRewarded", "com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd"}, new String[]{"MetaAudience", "com.facebook.ads.RewardedVideoAd"}, new String[]{"YandexAds", "com.yandex.mobile.ads.rewarded.RewardedAd"}, new String[]{"Tapjoy", "com.tapjoy.TJPlacement"}};
    private static final String TAG = "RewardSkip";

    public static final class BuildInfo {
        public static final String ENTRY = SelfCheck.class.getName().replace(".SelfCheck", ".Start");
    }

    private SelfCheck() {
    }

    public static void report(Context context, int i, int i2) {
        StringBuilder sb = new StringBuilder();
        for (String[] strArr : SDK_CLASSES) {
            try {
                if (XposedHelpers.findClassIfExists(strArr[1], context.getClassLoader()) != null) {
                    if (sb.length() > 0) {
                        sb.append(',');
                    }
                    sb.append(strArr[0]);
                }
            } catch (Throwable th) {
            }
        }
        XposedBridge.log("RewardSkip self-check | pkg=" + context.getPackageName() + " | entry=" + BuildInfo.ENTRY + " | hooks=" + i + "/" + i2 + " | mode=" + mode() + " | adSDKs=[" + ((Object) sb) + "]");
    }

    private static String mode() {
        try {
            File file = new File("/data/local/tmp/skip_mode.txt");
            if (file.exists() && file.canRead()) {
                BufferedReader bufferedReader = new BufferedReader(new FileReader(file));
                String line = bufferedReader.readLine();
                bufferedReader.close();
                if (line != null && line.trim().equals("delayed")) {
                    return "delayed";
                }
                return "instant";
            }
            return "instant";
        } catch (Throwable th) {
            return "instant";
        }
    }
}
