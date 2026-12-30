#!/usr/bin/env python3
"""Build a single signed RewardSkip APK (legacy entry point).

For both release and debug variants assembled into outputs/, use
`python scripts/assemble.py` instead.

Usage:
    python scripts/build.py                 # RewardSkip.apk in repo root
    python scripts/build.py --sdk /path/to/sdk
    python scripts/build.py --out custom.apk
    python scripts/build.py --install --serial X
"""
import argparse
import pathlib

import assemble
import doctor

ROOT = assemble.ROOT


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--sdk", help="Android SDK root")
    ap.add_argument("--out", default=str(ROOT / "RewardSkip.apk"))
    ap.add_argument("--keystore", default=str(ROOT / "rewardskip.jks"))
    ap.add_argument("--storepass", default="rewardskip")
    ap.add_argument("--alias", default="rewardskip")
    ap.add_argument("--install", action="store_true",
                    help="install the built APK on a connected device via adb")
    ap.add_argument("--serial", help="adb device serial to use with --install")
    args = ap.parse_args()

    if not doctor.check(ROOT, fix=True):
        raise SystemExit("Preflight failed - refusing to build a broken APK")

    sdk = assemble.find_sdk(args.sdk)
    assemble.build_variant("release", pathlib.Path(args.out), sdk, args)
    if args.install:
        assemble.install_apk(pathlib.Path(args.out), sdk, args.serial)
        print("Done. Force-stop and reopen the target games.")


if __name__ == "__main__":
    main()
