#!/bin/bash
# Builds the app for a real iPhone, unsigned, as build/ME.ipa. Whoever installs it signs it with their own Apple ID
# (Sideloadly and AltStore do that by themselves), so no Apple account is needed here.
set -eo pipefail
cd "$(dirname "$0")"
mkdir -p build
xcodebuild -project ME.xcodeproj -scheme ME -configuration Release -sdk iphoneos -destination 'generic/platform=iOS' \
  -derivedDataPath build/xcode CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO CODE_SIGN_IDENTITY= build > build/iphone.log 2>&1 \
  || { grep -E 'error:|e: ' build/iphone.log | sort -u | head -40; tail -20 build/iphone.log; exit 1; }
rm -rf build/Payload build/ME.ipa
mkdir -p build/Payload
cp -R build/xcode/Build/Products/Release-iphoneos/ME.app build/Payload/
(cd build && zip -qry ME.ipa Payload)
rm -rf build/Payload
ls -la build/ME.ipa
