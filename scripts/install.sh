#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
./gradlew assembleRelease --console=plain -q
adb install-multiple -r app/build/outputs/apk/release/app-release.apk app/build/outputs/apk/release/baselineProfiles/0/app-release.dm
adb shell cmd notification allow_listener com.filip.glass/com.filip.glass.MediaListener
adb shell pm grant com.filip.glass android.permission.READ_TV_LISTINGS
adb shell cmd package compile -m speed-profile -f com.filip.glass
