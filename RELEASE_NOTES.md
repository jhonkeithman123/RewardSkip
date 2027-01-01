# RewardSkip — Release Notes

## v1.2.1 (versionCode 1002001)

### Fixed

- Failsafe watches AppLovin MAX/Unity skips too, supports `*=<seconds>[,<retries>]` fallback,
  and fires `onRewardedVideoCompleted` on interface-default listeners (fixes `r=1 c=0` skips).
- Stuck-ad cancel now injects a synthetic Back key into the top activity (Unity/IL2CPP overlays
  such as Raft's mod loader) in addition to finishing known ad activities and refiring the last
  Java reward callback. Trigger with `adb shell touch /data/local/tmp/rewardskip_unstick`
  (or `/data/local/tmp/rewardskip_cancel_ad`) or Back on an ad screen.
- Enabled on Raft via `/data/local/tmp/rewardskip_failsafe.txt` (`ocean.nomad.survival.simulator=20,3`).

Build variants are published on the [v1.2.1 GitHub release](https://github.com/jhonkeithman123/RewardSkip/releases/tag/v1.2.1).

---

## v1.2.0 (versionCode 1002000)

### Changed

- **Package/module renamed** to `dev.jhonkeithman123.skipreward` (breaking identity change:
  re-enable the module in LSPosed and re-select scope). Entry point is now
  `dev.jhonkeithman123.skipreward.Start`.

Build variants are published on the [v1.2.0 GitHub release](https://github.com/jhonkeithman123/RewardSkip/releases/tag/v1.2.0).

---

## v1.1.9 (versionCode 1001009)

### Added

- **Back/unstick escape for stuck ads** — pressing Back on known ad activities (GMA `AdActivity`,
  HyprMX, Meta Audience Network, Chartboost) force-closes the ad and refires the last pending
  reward callback, so you can recover without restarting the app.
- **Manual unstick trigger** — `adb shell touch /data/local/tmp/rewardskip_unstick` triggers the
  same recovery (finish tracked ad activity + refire last callback).

Build variants are published on the [v1.1.9 GitHub release](https://github.com/jhonkeithman123/RewardSkip/releases/tag/v1.1.9).

---

## v1.1.8 (versionCode 1001008)

### Added

- **Opt-in fail-safe watchdog** (`RewardWatchdog.java`) for interrupted rewards, stuck ad
  activities, and ads that fail to credit. Configure `/data/local/tmp/rewardskip_failsafe.txt`
  with `<package>=<timeoutSeconds>[,<retries>]` (e.g. `com.example.game=20,3`). The watchdog
  re-fires a cancelled ad's exact callbacks up to `retries` times if no success signal is seen,
  and finishes known ad activities left on screen past the timeout. AppLovin AUTO/checkpoint
  successes disarm it.

Build variants are published on the [v1.1.8 GitHub release](https://github.com/jhonkeithman123/RewardSkip/releases/tag/v1.1.8).

---

## v1.1.7 (versionCode 1001007)

### Added

- **Tapjoy hook** (`TapjoyHook.java`) — cancels `TJPlacement.showContent()` and fires
  `onContentShow`, `onVideoStart`/`onVideoComplete`, `onRewardRequest` and `onContentDismiss`.
  Verified against `com.tapjoy.TJPlacement` bytecode in the Raft APK; hook count is now 20/20.

Build variants are published on the [v1.1.7 GitHub release](https://github.com/jhonkeithman123/RewardSkip/releases/tag/v1.1.7).

---

## v1.1.6 (versionCode 1001006)

### Fixed

- **GMA Rewarded hook hierarchy**: `show(Activity, OnUserEarnedRewardListener)` is declared on the
  superclass (`ads_mobile_sdk.lo` in Raft's GMA SDK), not on the concrete ad class
  (`ads_mobile_sdk.ns2`). `GmaRewardedHook` now walks the class hierarchy to hook `show` wherever
  declared, so GMA rewarded ads in Raft are cancelled and credited instead of playing.
- **GMA Rewarded backend delay**: honors `/data/local/tmp/rewardskip_backend_delay.txt`
  (`<pkg>=<seconds>`) so `onAdShowedFullScreenContent` / `onUserEarnedReward` /
  `onAdDismissedFullScreenContent` can fire after a small non-zero delay for server-validated games.

Build variants are published on the [v1.1.6 GitHub release](https://github.com/jhonkeithman123/RewardSkip/releases/tag/v1.1.6).

---

## v1.1.5 (versionCode 1001005)

### Added

- **Meta Audience Network hook** (`MetaRewardedHook.java`) — captures the listener from
  `RewardedVideoAd.buildLoadAdConfig().withAdListener(...)` and fires `onLoggingImpression`,
  `onRewardedVideoCompleted`, `onRewardedVideoClosed` before cancelling `RewardedVideoAd.show`.
- **Yandex Ads hook** (`YandexRewardedHook.java`) — captures the listener from
  `RewardedAdLoader.loadAd(...)` / `setAdEventListener` and fires `onAdShown`, `onRewarded`
  (with a `Reward` proxy returning `reward:1`), and `onAdDismissed` before cancelling `show`.
- Both added to `SelfCheck`, `config/sdk_catalog.json` (support `native`), and scanner recipe
  templates. Hook count is now 19/19.

Build variants are published on the [v1.1.5 GitHub release](https://github.com/jhonkeithman123/RewardSkip/releases/tag/v1.1.5).

---

## v1.1.4 (versionCode 1001004)

### Summary

Adds native hooks for the two ad SDKs used by **Raft Survival: Ocean Nomad** (`ocean.nomad.survival.simulator`), plus a full 2026 catalog of ad providers for detection and recipe generation.

### Added

- **HyprMX hook** (`HyprMXHook.java`) — hooks `com.hyprmx.android.sdk.placement.*.showAd(HyprMXShowListener)` and fires `onAdStarted`, `onAdImpression`, `onAdRewarded`, `onAdClosed(placement, true)` before cancelling the ad. Optional `/data/local/tmp/rewardskip_hyprmx_reward.txt` (`<rewardName>:<rewardValue>`) overrides the default `reward:1`.
- **GMA Rewarded hook** (`GmaRewardedHook.java`) — hooks the newer Google Mobile Ads SDK `com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd.show(Activity, OnUserEarnedRewardListener)`, fires `onAdShowedFullScreenContent`, `onAdImpression`, `onUserEarnedReward` with the ad's real `RewardItem`, and `onAdDismissedFullScreenContent`, then cancels the `AdActivity`.
- **`config/sdk_catalog.json`** and scanner integration — clean-name catalog of the 2026 ad-provider list with detection markers and support status. `scripts/scan_target.py` now reports detected providers from the catalog; `SelfCheck` reports `HyprMX` and `GmaRewarded`; hook count is 17/17.

### Build variants

Assemble with `build.bat` / `./build.sh` / `python scripts/assemble.py` (see below). Release and debug APKs of v1.1.4 are published on the [v1.1.4 GitHub release](https://github.com/jhonkeithman123/RewardSkip/releases/tag/v1.1.4) with SHA-256 digests in `outputs/manifest.json`.

---

## v1.1.2 (versionCode 1001002)

### Summary

Fixes the auto-mode opt-in regression in the reconstructed v1.1.1 sources and ships **two APK variants** produced together by the assembler.

### Fixed

- `BaseHook.autoMode()` now scans the entire `/data/local/tmp/rewardskip_auto` list, matching the original v1.1.1 bytecode. Only listed packages (or `*`) enter auto-learning; all other scoped apps keep the normal instant/delayed hooks. In v1.1.1's recovered source, an early `return true` enabled auto-learning globally for every scoped game, causing unconfigured games to play real ads to "learn".
- `scripts/assemble.py` added: builds release and debug variants in one pass and writes `outputs/manifest.json` with version, size, SHA-256 and keystore per variant. `scripts/build.py` remains as a legacy single-APK wrapper.

### Features carried from v1.1.1

- **Auto mode** (`/data/local/tmp/rewardskip_auto`) with learned per-game profiles in `MethodDatabase` (`/data/local/tmp/rewardskip_methods.json`).
- **Backend-delay checkpoints** (`/data/local/tmp/rewardskip_backend_delay.txt`, e.g. `<pkg>=2,5,10`) for server-validated rewards.
- **Early guard** (`/data/local/tmp/rewardskip_early_guard.txt`), **observe-only mode** (`/data/local/tmp/rewardskip_observe`), and **per-package kill switch** (`/data/local/tmp/rewardskip_disabled_packages`).
- Load-failure toasts, duplicate-ad guard, launch-notice mirror (`/data/local/tmp/rewardskip_notice.txt`), AppLovin MAX per-ad-instance tracking and `REWARDED_INTER` → `REWARDED` mapping.

### Build variants

Both variants are built from the same sources and carry identical `classes.dex`, version `1.1.2` (`1001002`), `minSdk 21`, `targetSdk 34`, and `assets/xposed_init` = `dev.jhonkeithman123.skipreward.Start`.

| Variant | Output | `android:debuggable` | Signing key | SHA-256 |
| --- | --- | --- | --- | --- |
| release | `outputs/release/RewardSkip-1.1.2-release.apk` | `false` | release keystore (`rewardskip.jks`, `REWARDSKIP_KEYSTORE` or `--keystore`) | `5f26c03437eb4e05037ebcf320ea16aa02f49e1f9e6aac3c2bcdf8de8d7e3f3f` |
| debug | `outputs/debug/RewardSkip-1.1.2-debug.apk` | `true` | `~/.android/debug.keystore` (standard Android debug key) | `731f46c6e5c8078315b49bb9b44a3eb5b4be66d41147bfcf351906245aafc947` |

GitHub release: https://github.com/jhonkeithman123/RewardSkip/releases/tag/v1.1.2

### Building both variants

```bat
build.bat                            :: Windows — assemble release + debug into outputs\
./build.sh                           :: Linux / macOS — assemble release + debug into outputs/
python scripts/assemble.py           :: same, directly
python scripts/assemble.py --variant debug
python scripts/assemble.py --install --variant debug
python scripts/assemble.py --keystore /path/to/rewardskip.jks
```

The assembler runs `scripts/doctor.py --fix` as a preflight, compiles with `javac`, dexes with `d8` (argfile), links resources/manifest with `aapt2`, aligns with `zipalign`, signs with `apksigner`, and writes `outputs/manifest.json`. `outputs/` and `build/` are gitignored; no APKs or keystores are committed.

### Installing

The release and debug APKs are signed with different keys, so only one can be installed at a time. Before switching variants or updating from an older build:

```sh
adb uninstall dev.jhonkeithman123.skipreward
adb install outputs/release/RewardSkip-1.1.2-release.apk   # or outputs/debug/...
```

Then in LSPosed/Vector → Modules → RewardSkip: enable the module, select your games in **Scope**, force-stop and reopen them. Verify the `RewardSkip self-check` line in the framework log (`/data/adb/lspd/log/verbose_*.log`) and the launch toast.

---

For full change history see [CHANGELOG.md](CHANGELOG.md); configuration details are in [README.md](README.md) and [docs/USAGE.md](docs/USAGE.md).
