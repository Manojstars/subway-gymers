plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.kriyabreathing.app"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "com.kriyabreathing.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0"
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
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests {
            // Pure-logic tests only; no android.jar behaviour needed.
            isReturnDefaultValues = true
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // v0.2.0 platform layer (Trust/Platform slice):
    // - WorkManager: boot-resilient reminders, win-back, introspection.
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    // - Glance: home-screen widget (quote + Sit now + next group sit).
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("androidx.glance:glance:1.1.1")
    // - androidx.media: MediaSessionCompat for the session foreground
    //   service (lock-screen / headset controls). Chosen over media3:
    //   no Player implementation needed for a voice-cue session.
    implementation("androidx.media:media:1.7.0")

    // Play Billing 7 (monetization slice; degrades honestly until Play
    // Console products exist — see launch/BILLING-INTEGRATION.md).
    implementation("com.android.billingclient:billing-ktx:7.1.1")

    testImplementation("junit:junit:4.13.2")
}
