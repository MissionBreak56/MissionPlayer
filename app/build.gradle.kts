plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.missionbreak56.musicplayer"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.missionbreak56.musicplayer"
        minSdk = 23
        targetSdk = 35
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = 66
        versionName = "2.27.0"

        // Author metadata -> available in the manifest as ${author}
        manifestPlaceholders["author"] = "MissionBreak56"
    }

    // Release builds use only the permanent signing identity supplied by CI/local environment.
    // Never substitute the debug certificate: that would make upgrades incompatible.
    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("SIGNING_KEYSTORE_FILE")
            if (!keystorePath.isNullOrBlank() && file(keystorePath).isFile) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                keyAlias = System.getenv("SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // R8 shrinks and obfuscates code and drops unused resources (smaller APK). The rules are in proguard-rules.pro.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    // ARM64 only, as requested.
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a")
            isUniversalApk = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    lint {
        // lifecycle 2.9's lint check crashes inside AGP 8.7's lint (IncompatibleClassChangeError on the Kotlin
        // analysis API). The app uses no LiveData, so the check has nothing to look at here.
        disable += setOf("NullSafeMutableLiveData", "UseKtx", "GradleDependency", "OldTargetApi", "ChromeOsAbiSupport", "NewerVersionAvailable")
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

// Fail release packaging early when no permanent signing key is configured.
tasks.configureEach {
    if (name == "assembleRelease" || name == "bundleRelease") {
        doFirst {
            val keystorePath = System.getenv("SIGNING_KEYSTORE_FILE")
            check(!keystorePath.isNullOrBlank() && file(keystorePath).isFile) {
                "A permanent SIGNING_KEYSTORE_FILE is required for release builds."
            }
            check(!System.getenv("SIGNING_STORE_PASSWORD").isNullOrBlank())
            check(!System.getenv("SIGNING_KEY_ALIAS").isNullOrBlank())
            check(!System.getenv("SIGNING_KEY_PASSWORD").isNullOrBlank())
        }
    }
}

dependencies {
    // UI
    //noinspection GradleDependency
    // 1.19.1 requires compileSdk 37 and AGP 9.1; this app stays on the stable API 36 toolchain.
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("com.google.android.material:material:1.14.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.2")
    implementation("androidx.recyclerview:recyclerview:1.4.0")
    implementation("androidx.viewpager2:viewpager2:1.1.0")
    //noinspection GradleDependency
    // Palette 1.1.0 raises minSdk to 24; keep API 23 support.
    implementation("androidx.palette:palette-ktx:1.0.0")
    implementation("androidx.exifinterface:exifinterface:1.4.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")

    // Background playback (Media3 / ExoPlayer). No network, no ads.
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-session:1.11.1")
    implementation("androidx.media3:media3-ui:1.11.1")

    // Automatic lyrics download in the background (runs only when online)
    //noinspection GradleDependency
    // Work 2.12.0 requires minSdk 24; retain support for API 23.
    implementation("androidx.work:work-runtime-ktx:2.10.0")

    // Installs the baseline profile (src/main/baseline-prof.txt) on the first run, also outside Google Play.
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")

    // Reading and writing tags (MP3/FLAC/Ogg/M4A) without re-encoding: TagLib for Android (Apache-2.0 wrapper;
    // it bundles TagLib, LGPL-2.1 / MPL-1.1, as a separate native library).
    implementation("io.github.kyant0:taglib:1.0.5")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")

    // Guarded by Media3, but pinned explicitly for the ListenableFuture used by MediaController.
    implementation("com.google.guava:guava:33.8.0-android")

    // Unit tests (JVM): parsing, scoring and tag rules. org.json is the real implementation here because
    // the stubs in android.jar do nothing on the JVM.
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20260814")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")

    // Instrumented tests (run on a device or emulator).
    androidTestImplementation("androidx.test:core:1.7.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test:rules:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
}
