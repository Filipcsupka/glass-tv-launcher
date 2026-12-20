#!/bin/sh
set -eu
packages="
com.android.adservices.api
com.android.federatedcompute.services
com.android.ondevicepersonalization.services
com.google.android.feedback
com.google.android.play.games
com.tcl.logkit
com.tcl.dashboard
com.tcl.waterfall.overseas
com.tcl.channelplus
com.tcl.ocean.instructions
com.tcl.repairguide
com.tcl.exhibit
com.tcl.magiconnectfree
com.tcl.esticker
com.tcl.tv.tclhome_passive
"
case "${1:-}" in
  disable) action="disable-user --user 0" ;;
  enable) action="enable --user 0" ;;
  *)
    echo "usage: $0 disable|enable" >&2
    exit 2
    ;;
esac
for package in $packages; do
  printf '%s: ' "$package"
  adb shell pm $action "$package" 2>&1 || true
done
