plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.kriyabreathing.app"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.kriyabreathing.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 19
        versionName = "0.9.0"
    }

    // Release signing uses ONE stable key (see RELEASE_SIGNING.md).
    // The keystore lives only in the project workspace folder and, in CI,
    // as GitHub Actions secrets — never in this repo. With the env vars
    // unset, assembleRelease produces an unsigned APK which is then signed
    // with apksigner against the workspace keystore (see tools/).
    signingConfigs {
        create("release") {
            val ksFile = System.getenv("KEYSTORE_FILE")
            if (ksFile != null) {
                storeFile = file(ksFile)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // v0.2.0 trust layer: R8 minify + resource shrinking on.
            // Keep rules live in proguard-rules.pro (Compose/Glance/
            // WorkManager consumer rules cover most; billing keep is
            // safe when the billing dependency is absent).
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (System.getenv("KEYSTORE_FILE") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // java.time on minSdk 24 (lint NewApi gate)
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        // Lint runs in CI as a gate; errors block, warnings are reviewed.
        abortOnError = true
        checkReleaseBuilds = true
    }

    // v0.7.4: the app applies the practitioner's chosen language
    // itself (हिन्दी chip on welcome), so Hindi resources must ship
    // in every bundle — never split by device language.
    bundle {
        language {
            enableSplit = false
        }
    }

    testOptions {
        unitTests {
            // Pure-logic tests only; no android.jar behaviour needed.
            isReturnDefaultValues = true
            // The mockable android.jar shadows the real org.json test
            // dependency; put the real jar first so JSON tests run
            // against a working parser (on-device the framework
            // org.json is used and behaves the same).
            all {
                // Reorder at EXECUTION time: assigning classpath during
                // configuration snapshots it before AGP adds the app
                // classes, which made every unit test fail with
                // NoClassDefFoundError on clean (CI) builds — CI run #86
                // (49/49 failed); warm local builds masked it. Fixed
                // 2026-12-13, verified 78/78 on a clean-environment run.
                it.doFirst {
                    it.classpath = files(
                        it.classpath.files.sortedBy { f ->
                            if (f.name.startsWith("json-")) 0 else 1
                        }
                    )
                }
            }
        }
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.4")
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.7")

    // v0.2.0 platform layer (Trust/Platform slice):
    // - WorkManager: boot-resilient reminders, win-back, introspection.
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    // - Glance: home-screen widget (quote + Sit now + next group sit).
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("androidx.glance:glance:1.1.1")
    // - androidx.media: MediaSessionCompat for the session foreground
    //   service (lock-screen / headset controls). Chosen over media3:
    //   no Player implementation needed for a voice-cue session.
    implementation("androidx.media:media:1.8.0")

    // Play Billing 7 (monetization slice; degrades honestly until Play
    // Console products exist — see launch/BILLING-INTEGRATION.md).
    implementation("com.android.billingclient:billing-ktx:7.1.1")

    // v0.3.0 optional account: Credential Manager "Sign in with Google".
    // Activates when R.string.google_web_client_id is filled (Google
    // Cloud web client); until then the Account screen says so honestly.
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    testImplementation("junit:junit:4.13.2")
    // Real org.json for JVM unit tests (android.jar's copy is a stub);
    // on-device the framework org.json is used.
    testImplementation("org.json:json:20240303")
}
