#!/bin/bash
# Uses the app like a person on a simulated iPhone (UITests/EverydayTests.swift): every test, or only the ones named after the command. Pictures of the steps go to build/used.
cd "$(dirname "$0")"
mkdir -p build
only=(); for test in "$@"; do only+=("-only-testing:UITests/EverydayTests/$test"); done
defaults write com.apple.iphonesimulator ConnectHardwareKeyboard -bool false # so the iPhone shows its own keyboard
xcodebuild -project ME.xcodeproj -scheme ME -configuration Debug -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath build/xcode CODE_SIGNING_ALLOWED=NO build-for-testing > build/simulator.log 2>&1 \
  || { grep -E 'error:|e: ' build/simulator.log | sort -u | head -40; tail -20 build/simulator.log; exit 1; }
phone=$(xcrun simctl list devices available | grep -E 'iPhone [0-9]+ Pro \(' | tail -1 | grep -oE '[0-9A-F-]{36}')
xcrun simctl boot "$phone"
xcrun simctl bootstatus "$phone" -b > /dev/null
wrong=0
xcodebuild -project ME.xcodeproj -scheme ME -configuration Debug -destination "id=$phone" -derivedDataPath build/xcode \
  -resultBundlePath build/tests.xcresult CODE_SIGNING_ALLOWED=NO "${only[@]}" test-without-building > build/uitests.log 2>&1 || { wrong=1; echo "::error::Something a person does did not work"; }
grep -E 'error:|Test Case.*(passed|failed)' build/uitests.log | cut -c1-300 | head -20
xcrun xcresulttool export attachments --path build/tests.xcresult --output-path build/used || true
xcrun simctl shutdown "$phone"
exit $wrong
