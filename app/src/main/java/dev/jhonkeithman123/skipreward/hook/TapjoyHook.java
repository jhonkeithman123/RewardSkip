package dev.jhonkeithman123.skipreward.hook;

import android.content.Context;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

/** Hooks Tapjoy TJPlacement rewarded video content. */
public class TapjoyHook extends BaseHook {
    private boolean observe;

    public TapjoyHook(Context context) {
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

    @Override
    protected void runHook() throws Throwable {
        Class<?> placement = findClass("com.tapjoy.TJPlacement");
        Class<?> listenerClass = findClass("com.tapjoy.TJPlacementListener");
        if (placement == null || listenerClass == null) {
            return;
        }
        this.observe = observeMode();

        XposedBridge.hookAllMethods(placement, "showContent", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                Object place = param.thisObject;
                Object listener = TapjoyHook.this.callMethod(place, "getListener");
                Object videoListener = TapjoyHook.this.callMethod(place, "getVideoListener");
                if (TapjoyHook.this.observe) {
                    XposedBridge.log("RewardSkip OBSERVE Tapjoy showContent @"
                            + (System.currentTimeMillis() % 1000000)
                            + " listener=" + (listener == null ? "null" : listener.getClass().getName())
                            + " — ad NOT cancelled");
                    return;
                }
                if (listener != null && listenerClass.isInstance(listener)) {
                    final Runnable fire = new Runnable() {
                        @Override
                        public void run() {
                            TapjoyHook.this.callMethod(listener, "onContentShow", place);
                            if (videoListener != null) {
                                TapjoyHook.this.callMethod(videoListener, "onVideoStart", place);
                                TapjoyHook.this.callMethod(videoListener, "onVideoComplete", place);
                            }
                            TapjoyHook.this.callMethod(listener, "onRewardRequest", place, null, "reward", Integer.valueOf(1));
                            TapjoyHook.this.callMethod(listener, "onContentDismiss", place);
                        }
                    };
                    fire.run();
                    TapjoyHook.this.armFailsafe("Tapjoy", fire);
                    param.setResult(null);
                    XposedBridge.log("RewardSkip: Tapjoy showContent cancelled | listener="
                            + listener.getClass().getName());
                }
            }
        });
    }
}
