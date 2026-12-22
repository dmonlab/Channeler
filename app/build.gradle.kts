import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.dmonlab.channeler"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        applicationId = "com.dmonlab.channeler"
        minSdk = 24
        targetSdk = 37
        versionCode = 20
        versionName = "1.6.1"
    }

    // Optional release signing: Channeler's own key properties are kept outside the repo at
    // ~/.android-keystores/channeler.properties (falling back to the project root for
    // local convenience). It holds storeFile, storePassword, keyAlias and keyPassword.
    // When it is absent, release builds stay unsigned (debug builds are unaffected).
    val keystorePropertiesFile = listOf(
        File(System.getProperty("user.home"), ".android-keystores/channeler.properties"),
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
        debug {
            applicationIdSuffix = ".debug"
        }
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
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)

    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.navigation.compose)

    // Read-only 4chan JSON client, image loading and serialization.
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.moshi)
    implementation(libs.okhttp)
    implementation(libs.moshi)
    implementation(libs.moshi.kotlin)
    implementation(libs.kotlin.reflect)
    implementation(libs.coil.compose)
    implementation(libs.coil.gif)

    // Full-screen WebM/MP4 playback with Jetpack Media3 (ExoPlayer).
    implementation(libs.androidx.media3.exoplayer)

    // Room persistence for content filter rules, archives and watcher.
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // WorkManager periodic background archival and watcher sync.
    implementation(libs.androidx.work.runtime.ktx)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

// Copy built APKs to the host handoff folder when it is available (VM only).
val sharedApkDir = rootProject.file("/home/rgb/shared/${rootProject.projectDir.name}")
listOf("Debug" to "assembleDebug", "Release" to "assembleRelease").forEach { (variant, assembleTask) ->
    val copyTask = tasks.register<Copy>("copy${variant}ApkToShared") {
        group = "distribution"
        description = "Copies the $variant APK to $sharedApkDir when the shared folder exists."
        from(layout.buildDirectory.dir("outputs/apk/${variant.lowercase()}")) {
            include("*.apk")
        }
        into(sharedApkDir)
        onlyIf { sharedApkDir.parentFile?.isDirectory == true }
    }
    tasks.matching { it.name == assembleTask }.configureEach {
        finalizedBy(copyTask)
    }
}
