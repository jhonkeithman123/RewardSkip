#!/usr/bin/env python3
"""Build and assemble RewardSkip APK variants into outputs/.

Produces:
    outputs/release/RewardSkip-<version>-release.apk
    outputs/debug/RewardSkip-<version>-debug.apk
    outputs/manifest.json

No Gradle wrapper JAR is required: uses the Android SDK command line tools
directly (javac, d8, aapt2, zipalign, apksigner, keytool).

Usage:
    python scripts/assemble.py                 # both release and debug
    python scripts/assemble.py --variant debug # debug only
    python scripts/assemble.py --install       # build both, install release
    python scripts/assemble.py --install --variant debug
"""
import argparse
import hashlib
import json
import os
import pathlib
import re
import shutil
import subprocess
import sys
import zipfile

import doctor

ROOT = pathlib.Path(__file__).resolve().parent.parent


def sdk_dirs(explicit=None):
    if explicit:
        yield pathlib.Path(explicit)
        return
    for var in ("ANDROID_HOME", "ANDROID_SDK_ROOT"):
        if os.environ.get(var):
            yield pathlib.Path(os.environ[var])
    home = pathlib.Path.home()
    yield home / "AppData" / "Local" / "Android" / "Sdk"       # Windows
    yield home / "Android" / "Sdk"                              # macOS / Linux


def find_sdk(explicit=None):
    for sdk in sdk_dirs(explicit):
        if (sdk / "platform-tools" / "adb.exe").exists() or (sdk / "platform-tools" / "adb").exists():
            return sdk
    raise SystemExit("Android SDK not found. Pass --sdk or set ANDROID_HOME.")


def newest(dirpath, pattern="*"):
    candidates = sorted(pathlib.Path(dirpath).glob(pattern), reverse=True)
    if not candidates:
        raise SystemExit(f"No entries found in {dirpath}")
    return candidates[0]


def exe(tool, sdk):
    suffixes = (".exe", ".bat", "") if os.name == "nt" else ("",)
    for bt in sorted((sdk / "build-tools").glob("*"), reverse=True):
        for suffix in suffixes:
            p = bt / (tool + suffix)
            if p.exists():
                return str(p)
    raise SystemExit(f"Missing {tool} in any build-tools directory")


def run(cmd, **kwargs):
    print("+", " ".join(str(c) for c in cmd), flush=True)
    subprocess.run([str(c) for c in cmd], check=True, **kwargs)


def version_info():
    text = (ROOT / "app" / "build.gradle").read_text(encoding="utf-8")
    vc = re.search(r'versionCode\s+(\d+)', text)
    vn = re.search(r'versionName\s+"([^"]+)"', text)
    return (vn.group(1) if vn else "1.0.0", vc.group(1) if vc else "1000000")


def ensure_keystore(path, alias, storepass, dname):
    path = pathlib.Path(path)
    if path.exists():
        return path
    path.parent.mkdir(parents=True, exist_ok=True)
    keytool = "keytool.exe" if os.name == "nt" else "keytool"
    run([keytool, "-genkeypair", "-alias", alias,
         "-keyalg", "RSA", "-keysize", "2048", "-validity", "10000",
         "-keystore", path, "-storepass", storepass,
         "-keypass", storepass, "-dname", dname])
    return path


def signing_for(variant, args):
    if variant == "debug":
        ks = pathlib.Path.home() / ".android" / "debug.keystore"
        return ensure_keystore(ks, "androiddebugkey", "android",
                               "CN=Android Debug,O=Android,C=US"), "androiddebugkey", "android"
    ks = args.keystore or os.environ.get("REWARDSKIP_KEYSTORE") or str(ROOT / "rewardskip.jks")
    return ensure_keystore(ks, args.alias, args.storepass, "CN=RewardSkip"), args.alias, args.storepass


def build_variant(variant, out, sdk, args):
    """Build one APK variant (release or debug) to `out` and return its metadata."""
    if variant not in ("release", "debug"):
        raise ValueError("variant must be 'release' or 'debug'")

    version_name, version_code = version_info()
    android_jar = newest(sdk / "platforms", "android-*") / "android.jar"
    d8 = exe("d8", sdk)
    aapt2 = exe("aapt2", sdk)
    zipalign = exe("zipalign", sdk)
    apksigner = exe("apksigner", sdk)
    javac = "javac.exe" if os.name == "nt" else "javac"

    work = ROOT / "build" / variant
    if work.exists():
        shutil.rmtree(work)
    for sub in ("stub_classes", "classes", "dex", "apk"):
        (work / sub).mkdir(parents=True, exist_ok=True)

    # 1. minimal Xposed API stubs
    stub_src = list((ROOT / "stubs").rglob("*.java"))
    run([javac, "-encoding", "UTF-8", "-source", "8", "-target", "8",
         "-cp", android_jar, "-d", work / "stub_classes", *stub_src])

    # 2. module sources
    src = list((ROOT / "app" / "src" / "main" / "java").rglob("*.java"))
    cp = f"{android_jar};{work / 'stub_classes'}" if os.name == "nt" \
        else f"{android_jar}:{work / 'stub_classes'}"
    run([javac, "-encoding", "UTF-8", "-source", "8", "-target", "8",
         "-cp", cp, "-d", work / "classes", *src])

    # 3. classes -> DEX (argfile avoids Windows command-line length limits)
    classes = list((work / "classes").rglob("*.class"))
    args_file = work / "d8.args"
    args_file.write_text("\n".join(str(c) for c in classes), encoding="utf-8")
    run([d8, "--lib", android_jar, "--lib", work / "stub_classes",
         "--output", work / "dex", f"@{args_file}"])

    # 4. resources / manifest -> base APK
    res_flat = work / "apk" / "res.zip"
    run([aapt2, "compile", "--dir", ROOT / "app" / "src" / "main" / "res",
         "-o", res_flat])

    manifest = ROOT / "app" / "src" / "main" / "AndroidManifest.xml"
    if variant == "debug":
        text = manifest.read_text(encoding="utf-8")
        if 'android:debuggable=' not in text:
            text = text.replace("<application", '<application\n        android:debuggable="true"', 1)
        manifest = work / "AndroidManifest-debug.xml"
        manifest.write_text(text, encoding="utf-8")

    base = work / "apk" / "base.apk"
    run([aapt2, "link", "--manifest", manifest, "-I", android_jar,
         "-R", res_flat, "--auto-add-overlay",
         "-A", ROOT / "app" / "src" / "main" / "assets",
         "--java", work / "gen", "-o", base,
         "--min-sdk-version", "21", "--target-sdk-version", "34",
         "--version-code", version_code, "--version-name", version_name])

    # 5. inject classes.dex and align
    with zipfile.ZipFile(base, "a", zipfile.ZIP_DEFLATED) as z:
        z.write(work / "dex" / "classes.dex", "classes.dex")
    aligned = work / "apk" / "aligned.apk"
    run([zipalign, "-f", "-p", "4", base, aligned])

    # 6. sign
    ks, alias, storepass = signing_for(variant, args)
    out = pathlib.Path(out)
    out.parent.mkdir(parents=True, exist_ok=True)
    run([apksigner, "sign", "--ks", ks,
         "--ks-pass", f"pass:{storepass}",
         "--key-pass", f"pass:{storepass}",
         "--out", out, aligned])

    data = out.read_bytes()
    print(f"\nBuilt {variant}: {out} ({len(data)} bytes, key={ks.name})")
    return {
        "variant": variant,
        "path": str(out),
        "versionName": version_name,
        "versionCode": version_code,
        "debuggable": variant == "debug",
        "keystore": str(ks),
        "size": len(data),
        "sha256": hashlib.sha256(data).hexdigest(),
    }


def install_apk(apk, sdk, serial=None):
    pt = sdk / "platform-tools"
    adb = next((str(p) for p in (pt / "adb.exe", pt / "adb") if p.exists()), "adb")
    cmd = [adb]
    if serial:
        cmd += ["-s", serial]
    cmd += ["install", "-r", str(apk)]
    run(cmd)


def main():
    ap = argparse.ArgumentParser(description="Assemble RewardSkip release and debug APKs")
    ap.add_argument("--sdk", help="Android SDK root")
    ap.add_argument("--out-dir", default=str(ROOT / "outputs"), help="output folder (default: outputs)")
    ap.add_argument("--variant", choices=("release", "debug", "both"), default="both")
    ap.add_argument("--keystore", help="release signing keystore (default: REWARDSKIP_KEYSTORE or rewardskip.jks)")
    ap.add_argument("--storepass", default="rewardskip")
    ap.add_argument("--alias", default="rewardskip")
    ap.add_argument("--install", action="store_true", help="install built APK via adb")
    ap.add_argument("--install-variant", choices=("release", "debug"),
                    help="which variant to install (default: release, or the single --variant)")
    ap.add_argument("--serial", help="adb device serial to use with --install")
    args = ap.parse_args()

    if not doctor.check(ROOT, fix=True):
        raise SystemExit("Preflight failed - refusing to build a broken APK")

    sdk = find_sdk(args.sdk)
    version_name, _ = version_info()
    variants = ("release", "debug") if args.variant == "both" else (args.variant,)
    out_dir = pathlib.Path(args.out_dir)
    records = []
    for variant in variants:
        out = out_dir / variant / f"RewardSkip-{version_name}-{variant}.apk"
        records.append(build_variant(variant, out, sdk, args))

    manifest_path = out_dir / "manifest.json"
    existing = {}
    if manifest_path.exists():
        try:
            existing = {r["variant"]: r for r in json.loads(manifest_path.read_text(encoding="utf-8"))}
        except Exception:
            pass
    for r in records:
        existing[r["variant"]] = r
    manifest_path.parent.mkdir(parents=True, exist_ok=True)
    manifest_path.write_text(json.dumps(list(existing.values()), indent=2) + "\n", encoding="utf-8")
    print(f"\nManifest: {manifest_path}")

    if args.install:
        chosen = args.install_variant or (args.variant if args.variant != "both" else "release")
        install_apk(out_dir / chosen / f"RewardSkip-{version_name}-{chosen}.apk", sdk, args.serial)
        print("Done. Force-stop and reopen the target games.")


if __name__ == "__main__":
    main()
