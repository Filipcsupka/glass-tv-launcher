#!/bin/sh
set -eu
stock=com.google.android.apps.tv.launcherx
keys=com.filip.glass/com.filip.glass.HomeKeys
setting=enabled_accessibility_services

others="$(adb shell settings get secure "$setting" | tr -d '\r' | tr ':' '\n' | grep -vxF -e "$keys" -e null -e '' | paste -sd: - || true)"

set_others() {
  if [ -n "$others" ]; then
    adb shell settings put secure "$setting" "$others"
  else
    adb shell settings delete secure "$setting"
  fi
}

case "${1:-}" in
  glass)
    adb shell pm enable --user 0 "$stock"
    adb shell appops set com.filip.glass AUTO_START allow
    set_others
    adb shell settings put secure "$setting" "${others:+$others:}$keys"
    adb shell settings put secure accessibility_enabled 1
    adb shell cmd package set-home-activity com.filip.glass/.MainActivity
    adb shell input keyevent HOME
    ;;
  stock)
    adb shell pm enable --user 0 "$stock"
    set_others
    adb shell cmd package set-home-activity "$stock/.home.HomeActivity"
    adb shell input keyevent HOME
    ;;
  *)
    echo "usage: $0 glass|stock" >&2
    exit 2
    ;;
esac
