# Android release signing and Softonic resubmission

## v1.1.0 resubmission

Upload `BECETTI-TOOLS-v1.1.0-Softonic-verified.apk` unchanged. Verify the download against its accompanying `.sha256` file (`sha256sum -c BECETTI-TOOLS-v1.1.0-Softonic-verified.apk.sha256`, or use `certutil -hashfile BECETTI-TOOLS-v1.1.0-Softonic-verified.apk SHA256` on Windows).

| Check | Result |
| --- | --- |
| APK size | 19,755,146 bytes |
| APK SHA-256 | `7f1a045093ff7ece6638f2c54c3c8daa96dd3bf70e1a9be7af852b2b63a0b585` |
| Identity | `com.becetti.tools`, version `1.1.0` (code `2`), not debuggable |
| Manifest and native ABIs | Minimum API 24, target API 34; `armeabi-v7a`, `arm64-v8a` |
| `apksigner verify` | v2 and v3 on the declared Android range; v1 verified with an API 23 probe |
| Certificate | Self-signed RSA 2048, valid 2026-11-08 through 2054-03-26 UTC; fingerprint matches the v1.0.0 release |
| Signer SHA-256 | `c40c4ba81a8c28465a126b11fd8fad84cebcf2be163d30ae5c51bbeff75b03b6` |
| Payload | ZIP CRC and 4-byte alignment passed; all 646 non-signature entries match the input by SHA-256 |

The delivered APK was freshly signed with `apksigner` from the successful v1.1.0 CI Release build preserved at commit `b80fcac` (input SHA-256 `af328bdae54818738f979607dbb9d4892f88b3abbdda4dcb797b30ba202c6332`, same app source as tag `v1.1.0`). No APK entries were changed other than signatures. The output was not repacked after signing. Neither the bytes uploaded to Softonic nor its scanner output are available, so the rejection's exact cause is unknown. Static checks do not certify installation on individual devices or Softonic approval.

## Future releases

Use JDK 17, Android SDK Platform 35, Build Tools 35.0.0, Gradle 8.13, `unzip` and `openssl`. Supply the following variables from a deployment secret store before building. Do not commit the keystore or place credentials in shell history.

| Local variable | GitHub Actions environment secret (`android-production`) |
| --- | --- |
| `KEYSTORE_PATH` (absolute path to the approved PKCS#12 keystore) | `ANDROID_RELEASE_KEYSTORE_BASE64` (base64 of the file; decoded into a temporary path) |
| `KEYSTORE_PASSWORD` | `ANDROID_RELEASE_STORE_PASSWORD` |
| `KEY_ALIAS` | `ANDROID_RELEASE_KEY_ALIAS` |
| `KEY_PASSWORD` | `ANDROID_RELEASE_KEY_PASSWORD` |

```bash
export PATH="$ANDROID_HOME/build-tools/35.0.0:$PATH"
./gradlew :app:assembleRelease
./tools/verify-release-apk.sh app/build/outputs/apk/release/app-release.apk
```

The manually triggered GitHub Actions workflow uploads only the verified APK and checksum. Release builds have no debug fallback or automatic key generation. The verifier rejects an APK signed with a different certificate. `apksigner` may report v1 as `false` during normal verification because v2+ covers every supported Android version; the separate API 23 probe checks the legacy signature without lowering the manifest's minimum SDK. Android's legacy verifier may warn about entries under `META-INF`; v2/v3 cover those entries on supported devices.

**Key exposure:** The historical private key and password were committed in Git. Removing them from the current tree does not undo that exposure. The resubmission uses the historical certificate to preserve update compatibility. Plan a signing-key migration with the affected stores before issuing later releases; do not silently swap certificates, as existing installations may reject the update.
