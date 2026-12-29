#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
b=${BUILD_TOOLS:-${ANDROID_HOME:?Set ANDROID_HOME}/build-tools/35.0.0}
"${GRADLE:-gradle}" testDebugUnitTest assembleRelease
input=build/outputs/apk/release/DrivePlayerMobile-release-unsigned.apk
output=build/DrivePlayerMobile-beta.apk
"$b/zipalign" -c 4 "$input"
"$b/apksigner" sign --ks "${KEYSTORE:?Set KEYSTORE}" --ks-pass env:KS_PASS --out "$output" "$input"
"$b/apksigner" verify --verbose --print-certs "$output"
sha256sum "$output"
