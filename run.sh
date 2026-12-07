#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
source ./dev-env.sh

AVD="${AVD:-Hush_API_36}"

if ! adb devices | awk 'NR>1 && $2=="device" {found=1} END{exit !found}'; then
  echo "Starting emulator $AVD..."
  nohup emulator -avd "$AVD" -gpu auto -no-snapshot-load > /tmp/opencode/hush-emulator.log 2>&1 &
  echo "Waiting for Android to boot..."
  adb wait-for-device
  until [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; do sleep 2; done
fi

echo "Building Hush..."
./gradlew :app:assembleDebug

echo "Installing..."
adb install -r app/build/outputs/apk/debug/app-debug.apk

echo "Opening Hush..."
adb shell am force-stop com.hush.focus
adb shell am start -n com.hush.focus/.app.MainActivity
echo "Hush is running in the emulator window."
