#!/bin/sh
set -eu
stock=com.google.android.apps.tv.launcherx
case "${1:-}" in
  glass)
    adb shell pm disable-user --user 0 "$stock"
    adb shell cmd package set-home-activity com.filip.glass/.MainActivity
    adb shell input keyevent HOME
    ;;
  stock)
    adb shell pm enable --user 0 "$stock"
    adb shell cmd package set-home-activity "$stock/.home.HomeActivity"
    adb shell input keyevent HOME
    ;;
  *)
    echo "usage: $0 glass|stock" >&2
    exit 2
    ;;
esac
