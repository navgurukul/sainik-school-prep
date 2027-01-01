#!/usr/bin/env bash
# Makes a tiny, empty app with another app's package name, so that a test can see what happens when that app is installed.
# Only for emulators. Usage: tools/stand_in_app.sh <package> <out.apk>   Needs ANDROID_HOME and a JDK.
set -euo pipefail
pkg="$1"; out="$2"; sdk="${ANDROID_HOME:?set ANDROID_HOME}"
tools="$(ls -d "$sdk"/build-tools/* | sort -V | tail -1)"
platform="$(ls -d "$sdk"/platforms/android-*/android.jar | sort -V | tail -1)"
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
cat > "$tmp/AndroidManifest.xml" <<XML
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="$pkg">
  <uses-sdk android:minSdkVersion="24" android:targetSdkVersion="34" />
  <application android:label="Stand-in" android:hasCode="false">
    <activity android:name="android.app.Activity" android:exported="true">
      <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
      </intent-filter>
    </activity>
  </application>
</manifest>
XML
"$tools/aapt2" link --manifest "$tmp/AndroidManifest.xml" -I "$platform" -o "$tmp/raw.apk"
"$tools/zipalign" -f 4 "$tmp/raw.apk" "$tmp/aligned.apk"
keytool -genkeypair -keystore "$tmp/key.jks" -storepass stand-in -alias a -keyalg RSA -validity 2 -dname CN=stand-in 2>/dev/null
"$tools/apksigner" sign --ks "$tmp/key.jks" --ks-pass pass:stand-in --out "$out" "$tmp/aligned.apk"
