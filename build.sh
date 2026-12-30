#!/usr/bin/env sh
# RewardSkip one-click assembler (Linux / macOS)
# Usage:
#   ./build.sh                           build release + debug APKs into outputs/
#   ./build.sh --variant debug            build only the debug APK
#   ./build.sh --install                  build both and install release on the device
#   ./build.sh --install --variant debug  build and install the debug APK
#   ./build.sh --serial X                 target a specific device
#   ./build.sh --sdk /path/to/Sdk         use a custom Android SDK
set -e
cd "$(dirname "$0")"

if ! command -v python3 >/dev/null 2>&1; then
    echo "python3 was not found on PATH." >&2
    exit 1
fi

echo "=== RewardSkip assembler ==="
python3 scripts/assemble.py "$@"
