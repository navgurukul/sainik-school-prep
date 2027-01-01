import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Anonymous counts go to Google Analytics for Firebase, set up by app/google-services.json (not a secret).
// Without the file the app still builds and sends nothing.
if (file("google-services.json").exists()) apply(plugin = "com.google.gms.google-services")

// Release signing reads keystore.properties (kept out of version control; CI writes it from secrets).
val keyProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "org.navgurukul.sainik"
    compileSdk = 36

    defaultConfig {
        applicationId = "org.navgurukul.sainik"
        minSdk = 24
        targetSdk = 36
        // A release passes -PversionCode=<one more than Play has seen>.
        versionCode = (project.findProperty("versionCode") as String?)?.toInt() ?: 1
        versionName = "0.1.0"
    }
    signingConfigs {
        if (keyProps.isNotEmpty()) create("release") {
            storeFile = file(keyProps.getProperty("storeFile"))
            storePassword = keyProps.getProperty("storePassword")
            keyAlias = keyProps.getProperty("keyAlias")
            keyPassword = keyProps.getProperty("keyPassword")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    // Audio clips are played straight from the APK, so they must stay uncompressed.
    androidResources { noCompress += listOf("m4a") }
    testOptions {
        unitTests.isReturnDefaultValues = true
        // Robolectric runs the app's screens as plain unit tests, with no emulator (LaunchSmokeTest).
        unitTests.isIncludeAndroidResources = true
    }
}

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":core"))
    // Children's app (Play Families policy): no ads or tracking libraries. The one exception is Google Analytics for
    // Firebase, without the advertising ID library (see Analytics.kt). tools/check_release.py (in CI) fails the build
    // if anything else appears, or if the app asks for a permission not in store/allowed-permissions.txt.
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-analytics") {
        exclude(group = "com.google.android.gms", module = "play-services-ads-identifier")
    }
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.12.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.compose.foundation:foundation:1.11.2")
    implementation("androidx.compose.ui:ui:1.11.2")
    implementation("androidx.compose.animation:animation:1.11.2")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation("androidx.test.ext:junit:1.2.1")
}
