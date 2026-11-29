#!/usr/bin/env bash
set -euo pipefail
pkg=com.hydron.launcher
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
trap 'adb logcat -d -v brief > android-smoke.log || true' EXIT
adb shell am start -W -n "$pkg/.MainActivity" | tee /tmp/hydron-start.txt
grep -q 'Status: ok' /tmp/hydron-start.txt
sleep 5
adb shell pidof "$pkg"
adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity' | grep "$pkg"
adb logcat -d -s AndroidRuntime:E HydronStartup:E > android-smoke.log
if grep -E 'FATAL EXCEPTION|Unable to open launcher' android-smoke.log; then exit 1; fi
adb shell uiautomator dump /sdcard/hydron-window.xml
adb pull /sdcard/hydron-window.xml /tmp/hydron-window.xml
grep -q 'HYDRON LAUNCHER' /tmp/hydron-window.xml
echo "PASS: Android 14 launcher opens and displays home screen"
