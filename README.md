# RewardSkip

A Xposed / LSPosed (Vector) module that skips rewarded video ads and still credits the reward.

> **This is a fork of [SkipRewardAd](https://github.com/LinYuLuo/SkipRewardAd) by LinYuLuo.**
> The upstream project is licensed under GPL-2.0. RewardSkip is a derivative work distributed
> under the same license. See [NOTICE](NOTICE) for attribution and a list of changes.

RewardSkip is useful on low-end devices where playing a full 30-second rewarded ad just to
collect a small in-game reward is a waste of time and battery.

When a scoped game opens, a short toast confirms the module is active in it (app name,
mode and hook count). This can be turned off in the gear-icon settings.

See [CHANGELOG.md](CHANGELOG.md) for release notes.

### Documentation

- [Usage guide](docs/USAGE.md) — install, scope, modes, verification, extending support
- [Architecture](docs/ARCHITECTURE.md) — injection lifecycle, hook flows, build pipeline
- [Recipe schema](docs/RECIPE_SCHEMA.md) — add a new SDK without rebuilding
- [FAQ](docs/FAQ.md) — common questions and fixes

---

## Features

- **Instant mode (default)** — cancels the ad and fires the full reward callback sequence
  immediately, so the reward is credited in milliseconds.
- **Delayed mode** — lets the real ad play for about 5 seconds, then fires the close/reward
  callbacks. Lower detection footprint, at the cost of a short wait.
- Hooks for multiple ad SDKs, including:
  - AppLovin MAX (`MaxRewardedAd`) — including the Unity `MaxUnityAdManager` bridge
  - Unity LevelPlay (`LevelPlayRewardedAd`)
  - Mintegral (`MBRewardVideoActivity` and reward handlers)
  - HyprMX (`Placement.showAd` / `HyprMXRewardedShowListener`, used by Raft / Ocean Nomad)
  - Meta Audience Network (`RewardedVideoAd`), Yandex Ads (`RewardedAd`), Tapjoy (`TJPlacement`)
  - Google AdMob (legacy `RewardedAd` and newer GMA SDK `RewardedAd`), GDT, Pangle/穿山甲,
    Kuaishou, Baidu, Sigmob, Unity Ads, Vungle, Fusion
- **Generic recipes** — add support for a new game/SDK by editing a JSON file on the device,
  with no APK rebuild. A scanner reports which SDK a game uses and generates the recipe.
- No UI, no network access, no permissions.
- Works with **Vector** (the LSPosed successor) as well as classic LSPosed / Xposed.

> Some hooks are inherited from upstream and are untested against current SDK versions —
> they are marked as such in the source. AppLovin MAX, Unity LevelPlay and Mintegral are the
> actively maintained ones.

---

## How it works

The module hooks `Application.attach()` and installs each ad-SDK hook into the target app's
classloader. When a rewarded ad is about to be shown, it fires the SDK's own success
callbacks (`onAdDisplayed`, `onRewardedVideoStarted`, `onUserRewarded`,
`onRewardedVideoCompleted`, `onAdHidden`, or the equivalent for the SDK) in the expected
order, so the game believes the ad was watched.

Firing `onAdDisplayed` is essential: some games (notably reward chests in Unity titles) only
grant the reward after they have seen the "ad displayed" event.

---

## Requirements

- Rooted Android device with Magisk
- Zygisk enabled and **Vector** (or LSPosed) installed and active
- Android 5.0 (API 21) or newer, arm64 or arm

---

## Installation

1. Install the `RewardSkip.apk` like a normal app.
2. Open Vector / LSPosed → **Modules** → enable **RewardSkip**.
3. In the module's **Scope** (or "Applications") list, select the games you want it to affect.
   Only selected apps are hooked.
4. Force-stop and reopen the games.

> After changing scope, Vector caches the selection in memory. A full app restart is usually
> enough; a reboot guarantees it.

---

## Mode configuration

RewardSkip reads a single world-readable file:

```
/data/local/tmp/skip_mode.txt
```

Contents:

| Value     | Behaviour                                              |
|-----------|--------------------------------------------------------|
| `instant` | (default / missing file) skip the ad and credit now    |
| `delayed` | let the ad play ~5 s, then fire the close/reward callbacks |

Example, from a root shell:

```sh
echo delayed > /data/local/tmp/skip_mode.txt
chmod 644 /data/local/tmp/skip_mode.txt
```

Restart the game after changing the mode. If no file exists, **instant** is used.

### Advanced configuration (v1.1.1)

All files live in `/data/local/tmp/` and are read at app launch (`chmod 644`):

| File | Format | Purpose |
| --- | --- | --- |
| `rewardskip_auto` | one package per line, or `*` | Auto mode: learn a game's reward flow from one real ad, then skip automatically |
| `rewardskip_methods.json` | `{"<pkg>": {"method": "delayed", "delay": 10, "click": false, "success": 0, "fail": 0}}` | Learned per-game strategies (`MethodDatabase`), also readable from the app's private external files dir |
| `rewardskip_backend_delay.txt` | `<pkg>=2,5,10` | Checkpoint delays in seconds for server-validated rewards (legacy alias: `rewardskip_fastforward.txt`) |
| `rewardskip_early_guard.txt` | `<pkg>=10` or `10` | Block ad taps for N seconds after launch while the ad is still loading |
| `rewardskip_observe` | one package per line | Log real ad callbacks without cancelling the ad |
| `rewardskip_disabled_packages` | one package per line | Kill switch: do not inject at all |
| `rewardskip_notice.txt` | `on` / `off` | Launch-notice toggle mirror |
| `rewardskip_failsafe.txt` | `<pkg>=<seconds>[,<retries>]` | Fail-safe watchdog: retry reward callbacks / finish stuck ad activity if no reward arrives |

For interrupted rewards or a stuck ad screen, opt a package into
`/data/local/tmp/rewardskip_failsafe.txt`, e.g. `com.example.game=20,3` (20 s timeout, up to 3
retries). The watchdog re-fires the cancelled ad's exact callbacks if no success signal arrives,
and finishes a stuck ad activity. Set `<pkg>=0` to disable.

**Stuck-ad back function:** pressing Back on known ad activities (GMA/HyprMX/Meta/Chartboost/
AppLovin/etc.) force-closes the ad and re-fires the last reward callback. You can also trigger
the same recovery manually with `adb shell touch /data/local/tmp/rewardskip_unstick` (or
`/data/local/tmp/rewardskip_cancel_ad`); it also injects a synthetic Back key into Unity/IL2CPP
activities to dismiss in-app ad/loading overlays (e.g. modded games such as Raft) without
restarting the app. Add `*=20,3` to `rewardskip_failsafe.txt` to enable the watchdog for all
scoped apps.

`rewardskip_auto` is an opt-in list: only listed packages (or `*` for all) use auto-learning; other scoped apps keep the normal instant/delayed hooks. Auto mode always shows a toast when it actually skips an ad, telling the user the reward will arrive in a few minutes. If a game validates ad duration server-side, prefer `rewardskip_backend_delay.txt` with at least a small non-zero first checkpoint (e.g. `2`) — instant (zero delay) is commonly rejected.

### Using RamGuard

If you also use [RamGuard](https://github.com/OPencode/RamGuard), its hidden notification
menu can switch this mode and manage RewardSkip's scope for you. RamGuard writes the private
config and mirrors it into the file above, so you never need to touch a shell.

---

## Supporting a new game (no rebuild)

The built-in hooks cover the common ad SDKs automatically. When a game uses an SDK or callback
pattern that is not covered, you can add a **recipe** instead of editing Java:

1. Scan the installed game. This pulls its APK, lists detected ad SDKs and reward-ad classes,
   and writes a config with ready-to-review recipes:

   ```sh
   python scripts/scan_target.py com.example.game --out recipe.json
   ```

2. Edit `recipe.json`: set `enabled` to `true` on the recipe you want, and adjust the class,
   setter, show method and callback names if the scanner's guesses need fixing.
   See [config/rewardskip_generic.json](config/rewardskip_generic.json) for the schema.

3. Push it and restart the game:

   ```sh
   adb push recipe.json /data/local/tmp/rewardskip_generic.json
   ```

The file is read once at app launch. Recipes are **additive** to the built-in hooks — leave a
recipe disabled if the built-in hook already handles that SDK, otherwise the callbacks may fire
twice. The module logs `RewardSkip generic recipe '<name>' failed: ...` if a recipe has a bad
class or method name.

> A game that validates the reward on its own server (for example by reporting an ad session
> ID) can still reject a locally faked callback. No local hook can fix that case.

---

## Building

### Option A — one-click assembler (recommended)

```bat
build.bat                           :: Windows: assemble release + debug into outputs\
./build.sh                          :: Linux / macOS: assemble release + debug into outputs/
build.bat --variant debug            :: debug only
build.bat --install                  :: assemble and install release on the connected device
build.bat --install --variant debug  :: assemble and install debug
```

The assembler places signed APKs in `outputs/` and writes `outputs/manifest.json`:

```
outputs/
  release/RewardSkip-<version>-release.apk   (debuggable=false, release keystore)
  debug/RewardSkip-<version>-debug.apk       (debuggable=true, ~/.android/debug.keystore)
  manifest.json                             (version, size, sha256, keystore per variant)
```

The release keystore defaults to `rewardskip.jks` in the repo root (or `REWARDSKIP_KEYSTORE` /
`--keystore`); it is generated on first build if missing and is gitignored. Back it up to keep
in-place updates working. `outputs/` and `build/` are gitignored.

See [RELEASE_NOTES.md](RELEASE_NOTES.md) for the current release's variant table, checksums and
install instructions.

### Option B — Gradle / Android Studio

Open the repository in Android Studio and build the `app` module, or run `./gradlew
:app:assembleRelease`. A Gradle wrapper properties file is included; generate the wrapper JAR
with `gradle wrapper` if it is missing.

### Option C — command line (no wrapper JAR needed)

`scripts/assemble.py` drives the Android SDK tools directly. It auto-detects the SDK from
`ANDROID_HOME`, `ANDROID_SDK_ROOT` or the default install location, generates signing keys if
missing, and assembles both variants into `outputs/`:

```sh
python scripts/assemble.py
python scripts/assemble.py --variant debug --install
python scripts/assemble.py --keystore /path/to/rewardskip.jks --sdk /path/to/android-sdk
```

`scripts/build.py` remains as a legacy single-APK wrapper (`--out RewardSkip.apk`).

Requires: JDK (with `javac`/`keytool`) and Android SDK build-tools + platform installed.

---

## Project structure

```
app/src/main/java/dev/jhonkeithman123/skipreward/
  Start.java                  entry point, installs hooks on Application.attach
  LaunchNotice.java           toast shown when a scoped app opens
  MethodDatabase.java         learned per-game reward strategies
  Json.java                   minimal JSON reader for generic recipes
  hook/BaseHook.java          shared helper; mode-file parsing and delayed callbacks
  hook/*Hook.java             one file per ad SDK
  hook/GenericHook.java       data-driven recipe engine
stubs/                        minimal Xposed API stubs used by scripts/assemble.py
scripts/assemble.py           release/debug APK assembler -> outputs/
scripts/build.py              legacy single-APK builder wrapper
scripts/scan_target.py        scan an installed game and generate recipes
config/rewardskip_generic.json  documented example recipe config
config/sdk_catalog.json         2026 ad-provider detection catalog
docs/SDK_COVERAGE.md             SDK support tiers and how to add support
```

See [docs/SDK_COVERAGE.md](docs/SDK_COVERAGE.md) for the 2026 ad-provider list and current support status.

---

## Gear icon (module settings)

Once the module is enabled in LSPosed/Vector, a **gear icon** appears next to it in the
framework's module list. Tapping it opens RewardSkip's own settings page where you can:

- switch between **instant** and **delayed** mode (saved in the module's own
  `SharedPreferences`, read by the hook through `XSharedPreferences`, with the
  `/data/local/tmp/skip_mode.txt` file as a fallback)
- open your framework manager's UI

**Scope is not edited there.** Scope lives in the framework's root-only database, so it
must be set in **LSPosed/Vector → Modules → RewardSkip → Scope**. The settings page says
this explicitly and provides a button to jump to the manager.

## Self-diagnostics

To prevent silent failures like a stale entry point after a package rename:

- `python scripts/doctor.py` checks that `applicationId`, the manifest package, all Java
  package declarations and `assets/xposed_init` agree, that the entry class exists and
  implements `IXposedHookLoadPackage`, and that Xposed meta-data is present.
- `python scripts/doctor.py --fix` additionally rewrites the **known** files
  (`AndroidManifest.xml`, `app/build.gradle`, `assets/xposed_init`) when they drift.
  Anything else is only warned about — it is never silently rewritten.
- `scripts/build.py` runs the doctor with `--fix` as a preflight check and refuses to
  produce an APK if any errors remain. CI runs the doctor in check-only mode.

At runtime, once injected into a game, the module logs a single self-check line to the
framework log (e.g. `/data/adb/lspd/log/` under Vector, visible in the manager's log viewer):

```
RewardSkip self-check | pkg=<game package> | entry=dev.jhonkeithman123.skipreward.Start |
hooks=15/15 | mode=instant | adSDKs=[LevelPlay,AppLovin]
```

This tells you whether the entry class loaded, how many hooks installed, which mode is
active, and which ad SDKs were actually found in that app — so you can tell at a glance
whether a game simply has no supported ad SDK.

## Troubleshooting

- **"No module activated"** — make sure Vector/LSPosed sees the app and that the module is
  enabled in its Modules tab.
- **Reward not granted** — the ad SDK may use a callback path this fork does not hook yet.
  Check logcat for the ad SDK's callback names and open an issue.
- **Nothing happens in delayed mode** — confirm `/data/local/tmp/skip_mode.txt` contains
  exactly `delayed` and is readable by the game process (`chmod 644`).

---

## Disclaimer

This project is for personal use and experimentation. Skipping ads may violate the terms of
service of the games or ad networks involved. Use it at your own risk. The authors are not
responsible for any account suspension, data loss or damage caused by its use.

---

## License

```
Copyright (C) 2026 RewardSkip contributors

This program is free software; you can redistribute it and/or modify it under the terms
of the GNU General Public License as published by the Free Software Foundation; either
version 2 of the License, or (at your option) any later version.

This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
See the GNU General Public License for more details.
```

Full text in [LICENSE](LICENSE). Upstream attribution in [NOTICE](NOTICE).
