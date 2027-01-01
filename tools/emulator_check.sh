#!/usr/bin/env bash
# Everything we check on an emulator: a walk through the main screens, then random taps.
# Usage: bash tools/emulator_check.sh <app.apk>
set -euo pipefail
cd "$(dirname "$0")/.."
bash tools/stand_in_app.sh org.navgurukul.noodle "${TMPDIR:-/tmp}/noodle-stand-in.apk"
python3 -I tools/device_walk.py "$1" "${TMPDIR:-/tmp}/noodle-stand-in.apk"
bash tools/device_smoke.sh "$1" org.navgurukul.sainik 400
