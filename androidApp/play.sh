#!/usr/bin/env bash
# Builds the Android app for testers and uploads it to the internal test of Google Play, see docs/release.md.
set -euo pipefail

# The repository is public, so the key and the passwords are only on this computer.
settings="$HOME/.config/berlin-vegan/play.env"
if ! [ -r "$settings" ]; then
    echo "$settings is missing. docs/release.md explains what belongs into it." >&2
    exit 1
fi
# shellcheck source=/dev/null
source "$settings"
export PLAY_APPLICATION_ID="${APPLICATION_ID:?is missing in $settings}"
export PLAY_KEY_FILE="${KEY_FILE:?is missing in $settings}"
export PLAY_KEY_ALIAS="${KEY_ALIAS:?is missing in $settings}"
export PLAY_KEY_PASSWORD="${KEY_PASSWORD:?is missing in $settings}"
if [ -n "${CREDENTIALS_FILE:-}" ]; then
    ANDROID_PUBLISHER_CREDENTIALS="$(cat "$CREDENTIALS_FILE")"
    export ANDROID_PUBLISHER_CREDENTIALS
fi

cd "$(dirname "${BASH_SOURCE[0]}")/.."
bundle="androidApp/build/outputs/bundle/play/androidApp-play.aab"

# The configuration cache would store the password.
gradle() { ./gradlew --no-configuration-cache "$@"; }

gradle :androidApp:bundlePlay
signer="$(keytool -printcert -jarfile "$bundle")"
key="$(keytool -list -v -keystore "$KEY_FILE" -alias "$KEY_ALIAS" -storepass:env PLAY_KEY_PASSWORD)"
fingerprint="$(sed -nE '/SHA256: /{s/^.*SHA256: //p;q}' <<< "$key")"
if [ -z "$fingerprint" ] || [[ "$signer" != *"$fingerprint"* ]]; then
    echo "The bundle is not signed with the key in $KEY_FILE." >&2
    exit 1
fi

if [ -z "${CREDENTIALS_FILE:-}" ]; then
    echo "Signed: $bundle"
    echo "$settings has no CREDENTIALS_FILE, so upload the bundle in the Play Console."
    exit 0
fi
gradle :androidApp:publishPlayBundle --track internal --release-status "${RELEASE_STATUS:-COMPLETED}"
echo "Uploaded to the internal test."
