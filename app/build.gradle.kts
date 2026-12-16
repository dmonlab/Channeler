import java.io.File
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.dmonlab.channeler"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.dmonlab.channeler"
        minSdk = 28
        targetSdk = 36
        versionCode = 4
        versionName = "1.1.0-beta.3"
    }

    // Optional release signing: `keystore.properties` is kept outside the repo at
    // ~/.android-keystores/keystore.properties (falling back to the project root for
    // local convenience). It holds storeFile, storePassword, keyAlias and keyPassword.
    // When it is absent, release builds stay unsigned (debug builds are unaffected).
    val keystorePropertiesFile = listOf(
        File(System.getProperty("user.home"), ".android-keystores/keystore.properties"),
        rootProject.file("keystore.properties"),
    ).firstOrNull { it.exists() }
    val keystoreProperties = Properties().apply {
        keystorePropertiesFile?.let { file -> file.inputStream().use { load(it) } }
    }
    signingConfigs {
        if (keystorePropertiesFile != null) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (keystorePropertiesFile != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    // Keep Google's encrypted dependency metadata blob out of release artifacts
    // (required for reproducible, F-Droid-friendly builds).
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.10"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.02.02")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.1")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.navigation:navigation-compose:2.7.7")

    // Frosted-glass backdrop blur behind the shell bars (Compose 1.6 / Kotlin 1.9 compatible).
    implementation("dev.chrisbanes.haze:haze:0.6.2")

    // Milestone 2: read-only 4chan JSON client, image loading and serialization.
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-moshi:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.moshi:moshi:1.15.1")
    implementation("com.squareup.moshi:moshi-kotlin:1.15.1")
    implementation("org.jetbrains.kotlin:kotlin-reflect:1.9.22")
    implementation("io.coil-kt:coil-compose:2.6.0")

    // Milestone 3: full-screen WebM/MP4 playback with Jetpack Media3 (ExoPlayer).
    implementation("androidx.media3:media3-exoplayer:1.3.1")

    // Milestone 4: Room persistence for content filter rules.
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // Milestone 5: WorkManager periodic background archival sync.
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.1")
}
