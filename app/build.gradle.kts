plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val releaseSigning = listOf("KEYSTORE_PATH", "KEYSTORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD")
    .associateWith { providers.environmentVariable(it).orNull }
val releaseKeystore = releaseSigning.getValue("KEYSTORE_PATH")
    ?.takeIf { it.isNotBlank() }?.let { rootProject.file(it) }

val checkProductionSigning = tasks.register("checkProductionSigning") {
    doLast {
        val missing = releaseSigning.filterValues { it.isNullOrBlank() }.keys
        check(missing.isEmpty()) { "Missing release signing environment variables: ${missing.joinToString()}" }
        check(releaseKeystore?.isFile == true) { "Production keystore is missing or is not a file." }
    }
}

// Credentials are required only for release; debug builds never use them.
tasks.matching { it.name == "preReleaseBuild" || it.name == "validateSigningRelease" }
    .configureEach { dependsOn(checkProductionSigning) }

android {
    namespace = "com.becetti.tools"
    // Google Mobile Ads SDK 25.5.0 requires compileSdk 35; targetSdk remains unchanged.
    compileSdk = 35

    defaultConfig {
        applicationId = "com.becetti.tools"
        minSdk = 24
        targetSdk = 34
        versionCode = 2
        versionName = "1.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
        resourceConfigurations += listOf("en", "ar", "fr")
        ndk {
            // Support 32-bit and 64-bit ARM devices (Amazon Fire OS tablets/phones & Android devices)
            abiFilters += listOf("armeabi-v7a", "arm64-v8a")
        }
    }

    signingConfigs {
        create("release") {
            // Set a non-null path so AGP cannot silently produce an unsigned Release APK.
            storeFile = releaseKeystore ?: layout.buildDirectory.file("missing-release-keystore.p12").get().asFile
            storeType = "PKCS12"
            storePassword = releaseSigning.getValue("KEYSTORE_PASSWORD").orEmpty()
            keyAlias = releaseSigning.getValue("KEY_ALIAS").orEmpty()
            keyPassword = releaseSigning.getValue("KEY_PASSWORD").orEmpty()
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
            enableV4Signing = false
        }
    }

    // Exclude optional AGP dependency metadata from the APK signing block at build time.
    dependenciesInfo { includeInApk = false }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            ndk {
                debugSymbolLevel = "NONE"
            }
        }
        debug {
            isDebuggable = true
            applicationIdSuffix = ".debug"
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    buildFeatures { compose = true }

    packaging {
        jniLibs {
            // Compress native libraries inside APK to keep binary well under Amazon Appstore's 50 MB threshold
            useLegacyPackaging = true
        }
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/DEPENDENCIES",
                "/META-INF/LICENSE*",
                "/META-INF/NOTICE*",
                "/META-INF/*.kotlin_module",
                "org/bouncycastle/pqc/**",
                "org/bouncycastle/x509/**"
            )
        }
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.4")

    val composeBom = "2024.02.00"
    implementation(platform("androidx.compose:compose-bom:$composeBom"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3:1.1.2")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation("androidx.navigation:navigation-compose:2.7.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.datastore:datastore-preferences:1.0.0")

    // Google Mobile Ads + UMP consent management
    implementation("com.google.android.gms:play-services-ads:25.5.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")

    // Room
    implementation("androidx.room:room-runtime:2.7.2")
    implementation("androidx.room:room-ktx:2.7.2")
    ksp("androidx.room:room-compiler:2.7.2")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Coil
    implementation("io.coil-kt:coil-compose:2.6.0")

    // CameraX (ListenableFuture is a public CameraX API type)
    implementation("com.google.guava:guava:33.4.0-android")
    implementation("androidx.camera:camera-camera2:1.3.1")
    implementation("androidx.camera:camera-lifecycle:1.3.1")
    implementation("androidx.camera:camera-view:1.3.1")

    // MLKit barcode + text recognition (bundled on-device models, works without Google Play Services)
    implementation("com.google.mlkit:barcode-scanning:17.2.0")
    implementation("com.google.mlkit:text-recognition:16.0.0")

    // ZXing for QR generation & fallback decoding (pure Java, no extra permission)
    implementation("com.google.zxing:core:3.5.3")

    // PDFBox Android for PDF merge (Apache 2.0)
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")

    // Networking for currency (OkHttp + Retrofit + Gson)
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
