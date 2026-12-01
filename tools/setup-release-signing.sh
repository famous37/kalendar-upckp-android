#!/usr/bin/env bash
# Run once on a trusted computer, never in a public CI log.
set -euo pipefail
umask 077
repo=famous37/kalendar-upckp-android
for cmd in gh keytool openssl base64 tr awk; do
  command -v "$cmd" >/dev/null || { echo "Missing required program: $cmd"; exit 1; }
done
gh auth status
existing=$(gh secret list --repo "$repo" --json name --jq '.[].name')
for name in ANDROID_KEYSTORE_BASE64 ANDROID_KEYSTORE_PASSWORD ANDROID_KEY_ALIAS ANDROID_KEY_PASSWORD ANDROID_CERT_SHA256; do
  if grep -Fxq "$name" <<< "$existing"; then
    echo "Signing secret $name already exists. Stopping to prevent accidental key rotation."
    exit 1
  fi
done
dir="$HOME/.calendar-signing"
key="$dir/calendar-release.jks"
mkdir -p "$dir"
chmod 700 "$dir"
if [[ -e "$key" ]]; then
  echo "Existing key: $key. Do not overwrite or regenerate it."
  exit 1
fi
read -r -s -p 'Choose a strong keystore passphrase (at least 16 characters): ' CALENDAR_SIGNING_PASSWORD
echo
read -r -s -p 'Repeat passphrase: ' confirm
echo
[[ "$CALENDAR_SIGNING_PASSWORD" == "$confirm" && ${#CALENDAR_SIGNING_PASSWORD} -ge 16 ]] || { echo 'Passphrase mismatch or too short.'; exit 1; }
unset confirm
export CALENDAR_SIGNING_PASSWORD
trap 'unset CALENDAR_SIGNING_PASSWORD' EXIT
keytool -genkeypair -keystore "$key" -storetype JKS \
  -storepass:env CALENDAR_SIGNING_PASSWORD -keypass:env CALENDAR_SIGNING_PASSWORD \
  -alias calendar -keyalg RSA -keysize 4096 -validity 10000 \
  -dname 'CN=Church Calendar, O=Church Calendar' -noprompt
chmod 600 "$key"
fingerprint=$(keytool -exportcert -keystore "$key" -storepass:env CALENDAR_SIGNING_PASSWORD -alias calendar | openssl dgst -sha256 -r | awk '{print $1}')
[[ "$fingerprint" =~ ^[a-fA-F0-9]{64}$ ]]
printf '%s\n' "$fingerprint" > "$dir/certificate-sha256.txt"
echo "Keep a protected offline backup of $key and save the passphrase separately in a password manager."
base64 < "$key" | tr -d '\r\n' | gh secret set ANDROID_KEYSTORE_BASE64 --repo "$repo"
printf '%s' "$CALENDAR_SIGNING_PASSWORD" | gh secret set ANDROID_KEYSTORE_PASSWORD --repo "$repo"
printf '%s' calendar | gh secret set ANDROID_KEY_ALIAS --repo "$repo"
printf '%s' "$CALENDAR_SIGNING_PASSWORD" | gh secret set ANDROID_KEY_PASSWORD --repo "$repo"
printf '%s' "$fingerprint" | gh secret set ANDROID_CERT_SHA256 --repo "$repo"
unset CALENDAR_SIGNING_PASSWORD
echo "Signing secrets configured. Certificate SHA-256: $fingerprint"
echo "Run the signed release workflow:"
echo "gh workflow run android.yml --repo $repo --ref beta8-historical-navigation"
