#!/bin/bash
# Runs the app on a simulated iPhone with made-up records and photographs its pages into build/screenshots.
set -eo pipefail
cd "$(dirname "$0")"
mkdir -p build/screenshots
xcodebuild -project ME.xcodeproj -scheme ME -configuration Debug -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath build/xcode CODE_SIGNING_ALLOWED=NO build > build/simulator.log 2>&1 \
  || { grep -E 'error:|e: ' build/simulator.log | sort -u | head -40; tail -20 build/simulator.log; exit 1; }

phone=$(xcrun simctl list devices available | grep -E 'iPhone [0-9]+ Pro \(' | tail -1 | grep -oE '[0-9A-F-]{36}')
xcrun simctl boot "$phone"
xcrun simctl bootstatus "$phone" -b > /dev/null
xcrun simctl status_bar "$phone" override --time 9:41 --batteryState charged --batteryLevel 100 --wifiBars 3 --cellularBars 4 --operatorName ''
xcrun simctl install "$phone" build/xcode/Build/Products/Debug-iphonesimulator/ME.app
for tab in calendar vitality dreams life schedulers; do
  xcrun simctl launch --terminate-running-process "$phone" io.github.reralph.me --sample "--$tab"
  sleep 20
  xcrun simctl io "$phone" screenshot "build/screenshots/$tab.png"
done
xcrun simctl spawn "$phone" log show --last 5m --predicate 'process == "ME"' --style compact 2>/dev/null | grep -iE 'error|exception|fatal' | head -40 > build/app-errors.log || true
xcrun simctl shutdown "$phone"
