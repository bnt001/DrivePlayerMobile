#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
b=${BUILD_TOOLS:-${ANDROID_HOME:-}/build-tools/35.0.0}
a=${ANDROID_JAR:-${ANDROID_HOME:-}/platforms/android-35/android.jar}
mkdir -p build
w=$(mktemp -d build/tmp.XXXXXX)
javac_cmd=(java -m jdk.compiler/com.sun.tools.javac.Main)
"${javac_cmd[@]}" -d "$w/test" src/Order.java tests/Test.java
java -ea -cp "$w/test" io.github.bnt001.driveplayermobile.Test
"$b/aapt2" compile --dir res -o "$w/res.zip"
"$b/aapt2" link -I "$a" --manifest AndroidManifest.xml "$w/res.zip" -o "$w/app.apk"
"${javac_cmd[@]}" -encoding UTF-8 -source 8 -target 8 -bootclasspath "$a:$b/core-lambda-stubs.jar" -d "$w/classes" src/*.java
"$b/d8" --min-api 29 --lib "$a" --output "$w" "$w"/classes/io/github/bnt001/driveplayermobile/*.class
(cd "$w"; zip -q app.apk classes.dex)
"$b/zipalign" -f 4 "$w/app.apk" "$w/aligned.apk"
"$b/apksigner" sign --ks "${KEYSTORE:?Set KEYSTORE}" --ks-pass env:KS_PASS --out build/DrivePlayerMobile.apk "$w/aligned.apk"
"$b/apksigner" verify --verbose build/DrivePlayerMobile.apk
sha256sum build/DrivePlayerMobile.apk
