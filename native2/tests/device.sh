#!/bin/bash
set -euo pipefail
export PATH="$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
image='system-images;android-33;google_apis;x86_64'
timeout 240 sdkmanager "platforms;android-35" "build-tools;35.0.0" "emulator" "$image"
export ANDROID_USER_HOME="$HOME/.android"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
mkdir -p "$ANDROID_AVD_HOME"
echo no | timeout 45 avdmanager create avd -n flowtest -k "$image" -d pixel_5 -p "$ANDROID_AVD_HOME/flowtest.avd"
if [[ ! -f "$ANDROID_AVD_HOME/flowtest.ini" ]];then
  test -f "$ANDROID_AVD_HOME/flowtest.avd/config.ini"
  printf 'avd.ini.encoding=UTF-8\npath=%s\ntarget=android-33\n' "$ANDROID_AVD_HOME/flowtest.avd" >"$ANDROID_AVD_HOME/flowtest.ini"
fi
cat "$ANDROID_AVD_HOME/flowtest.ini"

adb start-server
emulator -list-avds
emulator -accel-check
export QT_QPA_PLATFORM=offscreen
emulator -avd flowtest -no-window -no-boot-anim -no-audio -no-snapshot -no-metrics -gpu swiftshader -camera-back none -camera-front none -memory 2048 -cores 2 -feature -Vulkan >"$RUNNER_TEMP/emulator.log" 2>&1 &
pid=$!
trap 'tail -80 "$RUNNER_TEMP/emulator.log"; timeout 8 adb logcat -d | grep -E "Lukris|AndroidRuntime|studio.lukris|MediaCodec|CCodec|FATAL" || true; timeout 8 adb emu kill || true' EXIT
cd native2
cp tests/Probe.java android/
sed -i 's/<application /<application android:debuggable="true" /' android/AndroidManifest.xml
sed -i '/<uses-sdk/a\ <instrumentation android:name="studio.lukris.camera.Probe" android:targetPackage="studio.lukris.flowstudio"/>' android/AndroidManifest.xml
bash android/build.sh
kill -0 "$pid"
timeout 100 adb wait-for-device
for i in {1..70};do if [[ $(timeout 5 adb shell getprop sys.boot_completed | tr -d '\r') == 1 ]];then break;fi;sleep 2;done
timeout 40 adb install out/*.apk
adb logcat -c
timeout 90 adb shell am instrument -w studio.lukris.flowstudio/studio.lukris.camera.Probe | tee "$RUNNER_TEMP/probe.txt"
grep -q FLOW_OK "$RUNNER_TEMP/probe.txt"
adb exec-out run-as studio.lukris.flowstudio cat cache/editor.png > out/editor.png
timeout 15 adb shell am force-stop studio.lukris.flowstudio
adb shell am start -n studio.lukris.flowstudio/studio.lukris.camera.Studio
sleep 2
timeout 20 adb exec-out screencap -p > out/home.png
