plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

evaluationDependsOn(":app")
val phoneAndroid = project(":app").extensions.getByType<com.android.build.api.dsl.ApplicationExtension>()

android {
    namespace = "com.repforge.app.wear"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        // Data Layer requires matching phone identity and signer.
        applicationId = "com.TrainPilot.com"
        manifestPlaceholders["trainPilotLabel"] = "@string/app_name"
        manifestPlaceholders["trainPilotScheme"] = "trainpilot"
        manifestPlaceholders["trainPilotSurfaceLabel"] = "TrainPilot"
        minSdk = 30
        targetSdk = 36
        versionCode = 289502 // Play scheme: release 2895, Wear suffix 02
        versionName = "1.9.0-test631"
        // Debug-only visual preview instrumentation (trainpilot-wear-visual-preview.yml); no release effect.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    signingConfigs {
        create("phoneDebug") { initWith(phoneAndroid.signingConfigs.getByName("debugConfig")) }
        create("phoneRelease") { initWith(phoneAndroid.signingConfigs.getByName("release")) }
    }
    buildTypes {
        debug { signingConfig = signingConfigs.getByName("phoneDebug") }
        release {
            signingConfig = signingConfigs.getByName("phoneRelease")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Native crash/ANR symbolication in Play Console (see app/build.gradle.kts).
            ndk { debugSymbolLevel = "SYMBOL_TABLE" }
        }
        // Release optimizations, explicitly a test artifact signed with the existing phone debug key.
        create("optimized") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("phoneDebug")
            matchingFallbacks += listOf("release")
        }
    }
    // A signed device test must coexist with the Play installation.
    if (defaultConfig.versionName?.matches(Regex("[0-9]+[.][0-9]+[.][0-9]+-test[0-9]+")) == true) {
        buildTypes.getByName("release").apply {
            applicationIdSuffix = ".sandbox"
            manifestPlaceholders["trainPilotLabel"] = "TrainPilot Test"
            manifestPlaceholders["trainPilotSurfaceLabel"] = "TrainPilot Test"
            manifestPlaceholders["trainPilotScheme"] = "trainpilot-test"
        }
    }
    buildFeatures { compose = true }
    testOptions { unitTests.isIncludeAndroidResources = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":shared"))
    implementation("androidx.activity:activity-compose:1.10.1")
    // Marad: nélküle a release lint (InvalidFragmentVersionForActivityResult) a régi tranzitív Fragmentet jelzi.
    implementation("androidx.fragment:fragment:1.8.6")
    implementation("androidx.health:health-services-client:1.1.0")
    implementation(libs.guava)
    implementation("androidx.wear.tiles:tiles:1.5.0")
    implementation("androidx.wear.protolayout:protolayout:1.3.0")
    implementation("androidx.wear.watchface:watchface-complications-data-source:1.2.1")
    implementation(libs.androidx.wear.remote.interactions)
    implementation("androidx.wear.compose:compose-foundation:1.5.0")
    implementation("androidx.wear.compose:compose-material3:1.5.0")
    implementation(libs.play.services.wearable)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    testImplementation(libs.androidx.core)
    testImplementation(libs.robolectric)
    testImplementation("org.json:json:20240303")
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.runner)
    androidTestImplementation(libs.androidx.core)
}
