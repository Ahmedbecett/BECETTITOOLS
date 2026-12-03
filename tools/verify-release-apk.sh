#!/usr/bin/env bash
set -euo pipefail

apk=${1:?Usage: tools/verify-release-apk.sh path/to/release.apk}
# Public fingerprint pinned to the APK distributed as v1.0.0.
expected_cert=c40c4ba81a8c28465a126b11fd8fad84cebcf2be163d30ae5c51bbeff75b03b6
apksigner=${APKSIGNER:-apksigner}
aapt2=${AAPT2:-aapt2}
zipalign=${ZIPALIGN:-zipalign}

fail() { echo "Release APK verification failed: $*" >&2; exit 1; }

unzip -tq "$apk"
"$zipalign" -c 4 "$apk"
# Verify manifest-declared device support first. Probe API 23 separately to ensure
# apksigner checks v1 as well; this does not change the APK's minimum API (24).
report=$("$apksigner" verify --verbose --print-certs-pem "$apk")
legacy=$("$apksigner" verify --min-sdk-version 23 --max-sdk-version 23 --verbose "$apk")
for scheme in v2 v3; do
    grep -Eq "^Verified using $scheme scheme .*: true$" <<< "$report" || fail "$scheme did not verify"
done
grep -Eq '^Verified using v1 scheme .*: true$' <<< "$legacy" || fail 'v1 did not verify'
grep -Fxq 'Number of signers: 1' <<< "$report" || fail 'expected one signer'
grep -Fxiq "Signer #1 certificate SHA-256 digest: $expected_cert" <<< "$report" || fail 'unexpected release certificate'

cert=$(mktemp)
trap 'rm -f "$cert"' EXIT
sed -n '/^-----BEGIN CERTIFICATE-----$/,/^-----END CERTIFICATE-----$/p' <<< "$report" > "$cert"
openssl verify -check_ss_sig -CAfile "$cert" "$cert"
openssl x509 -in "$cert" -noout -dates -fingerprint -sha256

badging=$("$aapt2" dump badging "$apk")
grep -Fq "package: name='com.becetti.tools' versionCode='2' versionName='1.1.0'" <<< "$badging" || fail 'wrong package or version'
grep -Eq "^(minSdkVersion|sdkVersion):'24'$" <<< "$badging" || fail 'wrong minimum SDK'
grep -Fxq "targetSdkVersion:'34'" <<< "$badging" || fail 'wrong target SDK'
grep -Eq "^native-code: ('arm64-v8a' 'armeabi-v7a'|'armeabi-v7a' 'arm64-v8a')$" <<< "$badging" || fail 'unexpected native ABIs'
if grep -q '^application-debuggable' <<< "$badging"; then fail 'debuggable APK'; fi
[[ $(wc -c < "$apk") -lt 50000000 ]] || fail 'APK exceeds 50 MB'
printf 'Verified APK v1, v2 and v3 signatures, signing certificate, ZIP integrity, alignment, and release metadata.\n'
sha256sum "$apk"
