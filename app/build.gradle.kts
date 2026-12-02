import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
    alias(libs.plugins.firebase.perf)
}

// Monetization / attribution IDs live in local.properties (never shared or committed):
//   admob.appId=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY
//   admob.bannerHome=ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ
//   appsflyer.devKey=XXXXXXXXXXXXXXXXXXXXXX
// Until they are set, builds use Google's official AdMob *test* IDs and AppsFlyer stays off.
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
fun localProp(key: String, fallback: String): String =
    localProps.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() } ?: fallback
val admobAppId = localProp("admob.appId", "ca-app-pub-3940256099942544~3347511713")
val admobBannerHome = localProp("admob.bannerHome", "ca-app-pub-3940256099942544/9214589741")
val appsFlyerDevKey = localProp("appsflyer.devKey", "")

android {
    // Kotlin package / R class namespace (unchanged, source folders stay where they are).
    namespace = "com.example.choghadiya"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        // Google Play identity. Rate / Share links are built from this ID at runtime.
        applicationId = "com.marutiinfosoft.choghadiya"
        minSdk = 24
        targetSdk = 37
        versionCode = 13
        versionName = "1.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        manifestPlaceholders["admobAppId"] = admobAppId
        buildConfigField("String", "ADMOB_BANNER_HOME", "\"$admobBannerHome\"")
        buildConfigField("String", "APPSFLYER_DEV_KEY", "\"$appsFlyerDevKey\"")
        buildConfigField("boolean", "USES_TEST_ADS", (admobBannerHome.startsWith("ca-app-pub-3940256099942544")).toString())
    }

    androidResources {
        // Generates the locale list from res/values-* so Android 13+ shows the
        // app in system "App languages" settings.
        generateLocaleConfig = true
    }

    bundle {
        language {
            // Users pick the app language inside the app, so every translation must
            // ship in the APK that Google Play delivers (no per-language splits).
            enableSplit = false
        }
    }

    signingConfigs {
        getByName("debug") {
            // All signature schemes, so every Android version / installer accepts the APK.
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        debug {
            // Keep crashes from developer / emulator sessions out of the Crashlytics dashboard.
            manifestPlaceholders["crashlyticsEnabled"] = "false"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            manifestPlaceholders["crashlyticsEnabled"] = "true"
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Test distribution (Firebase App Distribution): signed with the same key as the
            // earlier test builds, so phones update in place. Replace with the Play upload key
            // before publishing on Google Play.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // Analytics, crash reporting, performance (Firebase / Google Analytics 4)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.perf)
    implementation(libs.firebase.messaging) // only for AppsFlyer uninstall measurement (silent push)
    // Ads + consent (Google AdMob, User Messaging Platform)
    implementation(libs.play.services.ads)
    // The Ads SDK pulls in WorkManager 2.7 (Room 2.2), whose database crashes after R8 in AGP 9
    // release builds; a current WorkManager fixes it.
    implementation(libs.androidx.work.runtime)
    implementation(libs.ump)
    // Attribution (AppsFlyer) + Google Play Install Referrer
    implementation(libs.appsflyer)
    implementation(libs.installreferrer)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
