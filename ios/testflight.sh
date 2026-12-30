#!/usr/bin/env bash
# Builds the iOS app for testers and uploads it to TestFlight. Runs on a Mac, see docs/ios.md.
set -euo pipefail

# The repository is public, so the IDs and the key are only on the Mac.
settings="$HOME/.config/berlin-vegan/testflight.env"
if ! [ -r "$settings" ]; then
    echo "$settings is missing. docs/ios.md explains what belongs into it." >&2
    exit 1
fi
# shellcheck source=/dev/null
source "$settings"
: "${BUNDLE_ID:?is missing in $settings}" "${TEAM_ID:?is missing in $settings}"
: "${KEY_FILE:?is missing in $settings}" "${KEY_ID:?is missing in $settings}" "${ISSUER_ID:?is missing in $settings}"

cd "$(dirname "${BASH_SOURCE[0]}")/.."
output="build/testflight"
archive="$output/BerlinVegan.xcarchive"
mkdir -p "$output"

# Signing happens during the export, so the Mac needs no certificate.
xcodebuild archive -quiet -project ios/BerlinVegan.xcodeproj -scheme BerlinVegan \
    -destination "generic/platform=iOS" -derivedDataPath "$output/data" -archivePath "$archive" \
    CODE_SIGNING_ALLOWED=NO PRODUCT_BUNDLE_IDENTIFIER="$BUNDLE_ID"

found="$(plutil -extract CFBundleIdentifier raw "$archive/Products/Applications/BerlinVegan.app/Info.plist")"
if [ "$found" != "$BUNDLE_ID" ]; then
    echo "The archive has another ID than expected: $found" >&2
    exit 1
fi

# Xcode asks App Store Connect for the next free build number.
cat > "$output/upload.plist" <<PLIST
<?xml version="1.0" encoding="UTF-8"?>
<plist version="1.0"><dict>
<key>method</key><string>app-store-connect</string>
<key>destination</key><string>upload</string>
<key>teamID</key><string>$TEAM_ID</string>
<key>signingStyle</key><string>automatic</string>
<key>testFlightInternalTestingOnly</key><true/>
<key>manageAppVersionAndBuildNumber</key><true/>
</dict></plist>
PLIST

xcodebuild -exportArchive -archivePath "$archive" -exportOptionsPlist "$output/upload.plist" \
    -exportPath "$output/upload" -allowProvisioningUpdates \
    -authenticationKeyPath "$KEY_FILE" -authenticationKeyID "$KEY_ID" -authenticationKeyIssuerID "$ISSUER_ID"
echo "Uploaded. The build appears in TestFlight as soon as Apple has processed it."
