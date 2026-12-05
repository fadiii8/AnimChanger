#!/bin/bash
set -e
SDK="${ANDROID_HOME:-$ANDROID_SDK_ROOT}"
BT="$(ls -d "$SDK"/build-tools/* | sort -V | tail -1)"
PLAT="$SDK/platforms/android-35"
[ -d "$PLAT" ] || PLAT="$(ls -d "$SDK"/platforms/android-* | sort -V | tail -1)"
JAR="$PLAT/android.jar"
rm -rf build_ov out module/system
mkdir -p build_ov out module/system/product/overlay
keytool -genkeypair -keystore build_ov/k.jks -storepass android -keypass android -alias k \
  -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=AnimChanger" >/dev/null 2>&1
for dir in overlay/styles/*/; do
  id="$(basename "$dir")"
  w="build_ov/$id"; mkdir -p "$w"
  "$BT/aapt2" compile --dir "$dir/res" -o "$w/res.zip"
  "$BT/aapt2" link -o "$w/unsigned.apk" --manifest "$dir/AndroidManifest.xml" -I "$JAR" \
    --min-sdk-version 28 --target-sdk-version 28 "$w/res.zip"
  "$BT/zipalign" -f 4 "$w/unsigned.apk" "$w/aligned.apk"
  "$BT/apksigner" sign --ks build_ov/k.jks --ks-pass pass:android --key-pass pass:android \
    --out "$w/final.apk" "$w/aligned.apk"
  cp "$w/final.apk" "module/system/product/overlay/dev.whoisfadi.animstyle.$id.apk"
  echo "built $id"
done
( cd module && zip -qr ../out/AnimChanger-Module.zip . )
ls -la out
