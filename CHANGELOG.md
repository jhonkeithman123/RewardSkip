# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- **Release/debug APK assembler** (`scripts/assemble.py`) — builds both variants with `build.bat` /
  `./build.sh` and places signed APKs in `outputs/release/` and `outputs/debug/` alongside
  `outputs/manifest.json` (version, size, SHA-256, keystore). Debug APKs are marked
  `android:debuggable="true"` and signed with `~/.android/debug.keystore`; release APKs use
  `rewardskip.jks` / `REWARDSKIP_KEYSTORE` / `--keystore`. CI now uploads `outputs/`.
  `scripts/build.py` remains as a legacy single-APK wrapper. See [RELEASE_NOTES.md](RELEASE_NOTES.md)
  for the current variant table, checksums and install notes.

- **Launch notice** — a short styled toast appears when a scoped app or game opens,
  showing that RewardSkip is active in it (app name, skip mode and hook count).
  Toggle it on/off from the gear-icon settings screen; default is on.
- **Generic recipes** — `GenericHook` reads `/data/local/tmp/rewardskip_generic.json` and
  installs ad hooks from a JSON config, so a new game/SDK needs a config line instead of an
  APK rebuild. Supports ad-object capture, listener capture and configurable callback firing.
- **`scripts/scan_target.py`** — scans an installed game's APK, reports which ad SDKs and
  reward-ad classes it contains, and generates ready-to-review recipes.
- **`config/rewardskip_generic.json`** — documented example config.
- **One-click builders** — `build.bat` (Windows) and `build.sh` (Linux/macOS) wrappers, plus
  `--install` / `--serial` options on `scripts/build.py` to build and deploy in one command.
- **Documentation set** under `docs/`: usage guide, architecture, recipe schema and FAQ.

### Fixed

- **AdMob rewarded ads were not being skipped**: the `FullScreenContentCallback`
  was only captured when it was `null`, so `show()` never fired the fake reward
  callbacks. It is now captured when non-null.
- AdMob load callbacks were registered only for the first callback class seen;
  hooks now key on each concrete callback class instead of the interface name.

## [1.2.1] - 2027-01-01

### Fixed

- **Failsafe now works on AppLovin MAX / Unity games and Raft**: failsafe config supports a
  `*=<seconds>[,<retries>]` fallback, and `ApplovinAdHook` arms `RewardWatchdog` on instant
  cancel, checkpoint and AUTO skip with an idempotent callback refire.
- **`onRewardedVideoCompleted` fired on interface-default listeners** (e.g. MAX Unity
  `MaxUnityAdManager`) via `MaxRewardedAdListener` interface dispatch, fixing
  `r=1 c=0 h=1` cancellations that never credited.
- **Stuck-ad cancel / Back escape works for in-app (Unity/IL2CPP) overlays**: manual
  `/data/local/tmp/rewardskip_unstick` or `/data/local/tmp/rewardskip_cancel_ad`, Back on an
  ad activity, or a failsafe retry now finishes known ad activities **and** injects a synthetic
  Back key into the top activity to dismiss in-app ad/loading overlays (including Raft's mod
  loader), then refires the last Java reward callback if one exists.
- Ad-activity detection broadened to all major SDK activity packages; global `onResume`
  tracks the top activity.

## [1.2.0] - 2026-12-30

### Changed

- **Package/module renamed** to `dev.jhonkeithman123.skipreward` (breaking identity change:
  LSPosed scope must be re-enabled for the new module package). Xposed entry point updated to
  `dev.jhonkeithman123.skipreward.Start`.

## [1.1.9] - 2026-12-30

### Added

- **Back/unstick escape for stuck ads**: pressing Back on known ad activities (GMA `AdActivity`,
  HyprMX, Meta Audience Network, Chartboost) now force-closes the ad screen and re-fires the last
  reward callback when one is pending, so the user can recover without restarting the app.
- **Manual unstick trigger**: touching `/data/local/tmp/rewardskip_unstick`
  (`adb shell touch /data/local/tmp/rewardskip_unstick`) triggers the same unstick action
  (finish tracked ad activity + refire last reward callback) for cases where the UI is stuck
  without a back-handled activity.

## [1.1.8] - 2026-12-30

### Added

- **Opt-in fail-safe watchdog** (`RewardWatchdog.java`) for interrupted rewards, stuck ad
  activities, and ads that fail to credit:
  - `/data/local/tmp/rewardskip_failsafe.txt` with `<package>=<timeoutSeconds>[,<retries>]`
    (retries 0–3, default 2; timeout 0 disables).
  - When a hook cancels an ad and fires its callbacks, the watchdog re-fires the exact same
    idempotent callback sequence after the timeout if no reward success signal was observed
    (2 s / 5 s / 10 s between retries), logging `RewardSkip FAILSAFE: retry N/...`.
  - Known ad activities (`AdActivity`, HyprMX, Meta Audience Network, Chartboost) are finished
    automatically if still on screen past the timeout with no success signal.
  - AppLovin AUTO/checkpoint successes call `markSuccess()` so the watchdog disarms.

## [1.1.7] - 2026-12-30

### Added

- **Tapjoy hook** (`TapjoyHook.java`) — hooks `TJPlacement.showContent()`, fires
  `onContentShow`, `onVideoStart`/`onVideoComplete` on the video listener (if present),
  `onRewardRequest(placement, null, "reward", 1)` and `onContentDismiss`, then cancels the
  content. Verified against `com.tapjoy.TJPlacement` bytecode in the Raft APK.
- Tapjoy added to `SelfCheck`, `config/sdk_catalog.json` (support `native`), and scanner
  recipe templates; hook count is now 20/20.

## [1.1.6] - 2026-12-30

### Fixed

- **GMA Rewarded hook**: `show(Activity, OnUserEarnedRewardListener)` is declared on the superclass
  (`ads_mobile_sdk.lo` in Raft's GMA SDK), not on the concrete ad class (`ads_mobile_sdk.ns2`).
  `GmaRewardedHook` now walks the class hierarchy to hook `show` wherever declared.
- **GMA Rewarded backend delay**: honors `/data/local/tmp/rewardskip_backend_delay.txt`
  (`<pkg>=<seconds>`) so reward/close callbacks can fire after a small non-zero delay for
  server-validated games.

## [1.1.5] - 2026-12-30

### Added

- **Meta Audience Network hook** (`MetaRewardedHook.java`) — captures the listener from
  `RewardedVideoAd.buildLoadAdConfig().withAdListener(...)`, fires `onLoggingImpression`,
  `onRewardedVideoCompleted`, `onRewardedVideoClosed`, and cancels `RewardedVideoAd.show`.
- **Yandex Ads hook** (`YandexRewardedHook.java`) — captures the listener from
  `RewardedAdLoader.loadAd(...).onAdLoaded(...)` / `setAdEventListener`, fires `onAdShown`,
  `onRewarded` (with a `Reward` proxy returning `reward:1`), `onAdDismissed`, and cancels `show`.
- Both hooks added to `SelfCheck`, `config/sdk_catalog.json` (support `native`), and
  `scripts/scan_target.py` recipe templates; hook count is now 19/19.

## [1.1.4] - 2026-12-30

### Added

- **GMA Rewarded hook** (`GmaRewardedHook.java`) — hooks the newer Google Mobile Ads SDK
  (`com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd.show`), fires
  `onAdShowedFullScreenContent`, `onAdImpression`, `onUserEarnedReward` with the ad's real
  `RewardItem`, and `onAdDismissedFullScreenContent`, then cancels the ad activity. Needed by
  games such as Raft / Ocean Nomad that serve rewarded ads through GMA SDK's `AdActivity`.
- GMA Rewarded added to `SelfCheck` SDK detection and `scripts/scan_target.py` markers; hook
  count is now 17/17.

## [1.1.3] - 2026-12-30

### Added

- **HyprMX hook** (`HyprMXHook.java`) — hooks `com.hyprmx.android.sdk.placement.*.showAd(HyprMXShowListener)` and fires `onAdStarted`, `onAdImpression`, `onAdRewarded` (when the listener implements `HyprMXRewardedShowListener`), and `onAdClosed(placement, true)` before cancelling the real ad. Fixes rewarded ads in Raft / Ocean Nomad (`ocean.nomad.survival.simulator`), which uses HyprMX. Optional `/data/local/tmp/rewardskip_hyprmx_reward.txt` (`<rewardName>:<rewardValue>`) overrides the default `reward:1`. Observe-only mode logs real callback arguments.
- HyprMX added to `SelfCheck` SDK detection and `scripts/scan_target.py` markers; hook count is now 16/16.

## [1.1.2] - 2026-12-29

### Fixed

- **Auto mode opt-in list regression**: `BaseHook.autoMode()` now scans every line of `/data/local/tmp/rewardskip_auto` as in the original v1.1.1 bytecode. The v1.1.1 recovered source returned `true` on the first non-empty line, which enabled auto-learning globally for every scoped game instead of only packages listed in the file (or `*`).

## [1.1.1] - 2026-11-23

### Added

- **Auto mode** (`/data/local/tmp/rewardskip_auto`) — opt in one package per line (or `*` for all). Watches one real ad to learn the game's reward flow, then skips automatically. Learned profiles (strategy, delay, click flag, success/fail counters) are persisted by `MethodDatabase` in `/data/local/tmp/rewardskip_methods.json` (or the app's private external files directory) and can be seeded from manual backend-delay config. If no strategy succeeds, the module escalates the delay or falls back to real ads.
- **Backend-delay checkpoints** — `/data/local/tmp/rewardskip_backend_delay.txt` accepts `<package>=<seconds>,<seconds>,...` (legacy alias `/data/local/tmp/rewardskip_fastforward.txt`). `onAdDisplayed` fires immediately and reward/close callbacks fire at the first checkpoint that produces a reward signal, defeating server-side ad-duration validation with minimal waiting.
- **Early guard** — `/data/local/tmp/rewardskip_early_guard.txt` (`<package>=<seconds>` or a bare global number) blocks ad taps made before the ad has loaded and shows a "please wait" toast instead of failing silently.
- **Observe-only mode** — `/data/local/tmp/rewardskip_observe` lists packages whose real ad callbacks are logged without cancelling the ad, for learning and debugging new games.
- **Per-package kill switch** — `/data/local/tmp/rewardskip_disabled_packages` disables injection entirely for listed packages (useful when observing a real ad).
- **Load-failure feedback** — toasts on `onAdLoadFailed`, `onAdDisplayFailed`, and a 30 s load timeout, throttled to avoid spam.
- **Duplicate-ad guard** — blocks a second ad tap while a reward is still pending, with a toast.
- **Launch notice mirror** — `/data/local/tmp/rewardskip_notice.txt` (`on` / `off`) mirrors the gear-icon setting so injected processes can read it directly.

### Changed

- AppLovin MAX hook: per-ad-instance listener tracking, `REWARDED_INTER` → `REWARDED` format mapping, auto-strategy learning, checkpoint escalation and observe logging; Unity LevelPlay hook gained observe logging.
- `scripts/build.py` now passes the class list to `d8` through an argfile to avoid Windows command-line length limits on larger builds; Xposed stub gained `hookAllConstructors`.

### Notes

- Sources for this release were reconstructed from the signed v1.1.1 APK (the original working tree was not uploaded); the recovered source builds cleanly with `scripts/build.py` and passes `scripts/doctor.py`.

## [1.0.0] - 2026-11-20

First release of **RewardSkip**, a renamed fork of LinYuLuo's SkipRewardAd.

### Added

- **Instant mode** (default) — cancels the rewarded ad and fires the full callback
  sequence (`onAdDisplayed`, `onRewardedVideoStarted`, `onUserRewarded`,
  `onRewardedVideoCompleted`, `onAdHidden`) so the reward is credited immediately.
- **Delayed mode** — lets the ad play for ~5 seconds before firing the close/reward
  callbacks. A lower-detection alternative for games that dislike instant skips.
- **AppLovin MAX hook** (`MaxRewardedAd`) including the Unity `MaxUnityAdManager`
  bridge used by many Unity games.
- **Unity LevelPlay hook** (`LevelPlayRewardedAd`).
- **Mintegral hook** (`MBRewardVideoActivity` + reward handlers).
- Mode selection through `/data/local/tmp/skip_mode.txt` (`instant` / `delayed`),
  documented as an integration point for external controllers such as RamGuard.
- Inherited upstream hooks for Google AdMob, GDT, Pangle, Kuaishou, Baidu, Sigmob,
  Unity Ads, Vungle and Fusion.
- Gear-icon settings activity shown in the framework's module list, with mode switching
  and a shortcut to the framework manager. Scope stays in the framework's Scope tab
  because it is stored in root-only framework data.
- `scripts/doctor.py` source doctor: validates package/entry-point consistency and can
  auto-fix the known files (`AndroidManifest.xml`, `app/build.gradle`, `assets/xposed_init`)
  with `--fix`. Warns about anything else instead of rewriting it. The build runs it as a
  preflight and refuses to emit an APK on errors; CI runs it in check-only mode.
- Runtime self-check line on injection reporting the target package, entry class, hook
  count, active mode and which ad SDKs were detected in the app.
- APK version is read from `app/build.gradle` instead of being duplicated in the build
  script.
- Standalone `scripts/build.py` builder (no Gradle wrapper JAR required) with
  SDK auto-detection and local signing-key generation.
- GitHub Actions workflow that builds and uploads the signed APK.

### Changed

- Renamed project from **SkipRewardAd** to **RewardSkip** and package from
  `cn.xylin.skiprewardad` to `dev.jhonkeithman123.skipreward` everywhere.
- Rebranded app label, description, Gradle project name and translations.
- Bumped `compileSdk`/`targetSdk` from 32 to 34; version set to `1.0.0` (`1000000`).
- Added `NOTICE.md`-style attribution in `NOTICE` and a README fork notice, keeping
  the upstream GPL-2.0 license verbatim.
- Translated/cleaned inherited debug log strings and comments; removed a hook that
  forced debug logging on in production.

### Fixed

- Reward chests in some Unity games were not granted: the instant path now fires
  `onAdDisplayed` before the reward callback, which those games require.
- Removed the tightly-coupled fallback to RamGuard's private config directory from
  the mode reader; the module now has a single, documented mode interface.
- `assets/xposed_init` now points to `dev.jhonkeithman123.skipreward.Start`; without this,
  Vector/LSPosed could load the APK but failed to find the renamed entry class,
  so no hooks were ever installed.
- Compatibility with older LSPosed (e.g. 1.9.2), which passes a null `appInfo` for
  `system_server`: the entry point now falls back to `packageName` instead of throwing
  before hooks are installed.

### Known limitations

- Hooks inherited from upstream are marked "untested against current ad SDK versions"
  in the source. AppLovin MAX, Unity LevelPlay and Mintegral are the maintained ones.
- Delayed mode credits the reward after the delay but does not force-close the real ad.

[1.0.0]: https://github.com/OPencode/RewardSkip/releases/tag/v1.0.0
