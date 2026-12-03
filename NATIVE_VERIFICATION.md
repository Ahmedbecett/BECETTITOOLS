# BECETTI TOOLS — Native & Amazon Release Verification

The app remains a native Android application built with Kotlin, Jetpack Compose, and Material 3.

## Current published baseline
- Amazon Appstore release: v1.0.0 (`versionCode = 1`). The checked-in `BECETTI-TOOLS-v1.0.0-release.apk` is unchanged and does not contain the current AdMob/Wi-Fi changes.
- Package remains `com.becetti.tools`; `minSdk 24`, `targetSdk 34`; ARM ABIs remain `armeabi-v7a` and `arm64-v8a`.

## Candidate source version
- Candidate version configured in Gradle: v1.1.0 (`versionCode = 2`), the next code after published v1.0.0 (`versionCode = 1`).
- The v1.1.0 Softonic APK passed static signature and package checks. Physical-device installation, Fire OS testing, and two-device Wi-Fi transfer tests remain separate.
- Google Mobile Ads availability on Fire OS devices without Google Play services must be tested; ad failure must not block core tools.
- Received APKs are stored as files; the app does not install them automatically.

## Build and verify
Follow [Android release signing](docs/ANDROID_RELEASE_SIGNING.md) for the signed build and static APK checks. Test operation on representative Android and Fire OS devices before claiming runtime compatibility.
