#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
d=$(mktemp -d)
trap 'rm -rf "$d"' EXIT
mkdir -p "$d/classes" "$d/dex" ../out
export PATH="${BT:-$ANDROID_HOME/build-tools/35.0.0}:$PATH"
jar=${PLATFORM:-$ANDROID_HOME/platforms/android-35/android.jar}
v=${BUILD_NUMBER:-1}
if [[ -n "${ECJ:-}" ]];then
 java -jar "$ECJ" -nowarn -1.8 -classpath "$jar" -d "$d/classes" *.java
else
 javac -encoding UTF-8 -source 8 -target 8 -classpath "$jar" -d "$d/classes" *.java
fi
d8 --lib "$jar" --min-api 29 --output "$d/dex" "$d"/classes/studio/lukris/camera/*.class
aapt2 compile --dir res -o "$d/res.zip"
aapt2 link -I "$jar" --manifest AndroidManifest.xml --version-code "$v" --version-name "2.0.$v-preview" -o "$d/base.apk" "$d/res.zip"
zip -jq "$d/base.apk" "$d/dex/classes.dex"
zipalign -f 4 "$d/base.apk" "$d/aligned.apk"
name=Lukris-Flow-Native-2.0.$v
if [[ -n "${KEY_B64:-}" ]];then
 KEYSTORE="$d/signing.p12"
 printf %s "$KEY_B64"|base64 -d > "$KEYSTORE"
fi
if [[ -z "${KEYSTORE:-}" ]]; then
 name="$name-test"
 export PASS=$(openssl rand -hex 20)
 KEYSTORE="$d/test.p12"
 keytool -genkeypair -storetype PKCS12 -keystore "$KEYSTORE" -storepass:env PASS -keypass:env PASS -alias preview -dname 'CN=Lukris Flow Test' -keyalg RSA -validity 3650
fi
apk="../out/$name.apk"
apksigner sign --ks "$KEYSTORE" --ks-pass env:PASS --out "$apk" "$d/aligned.apk"
apksigner verify --verbose "$apk"
if unzip -p "$apk" classes.dex | LC_ALL=C grep -a 'Landroid/webkit/' >/dev/null;then exit 1;fi
