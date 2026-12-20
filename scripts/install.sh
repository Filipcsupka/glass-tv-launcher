#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
./gradlew assembleRelease --console=plain -q
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd notification allow_listener com.filip.glass/com.filip.glass.MediaListener
adb shell cmd package compile -m speed-profile -f com.filip.glass
