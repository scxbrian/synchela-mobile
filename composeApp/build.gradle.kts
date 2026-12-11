import java.util.Properties

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.sqldelight)
}

kotlin {
    androidTarget {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    // Device and Apple-silicon simulator. Add iosX64() only for an Intel Mac.
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)

            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)

            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.json)
            implementation(libs.ktor.client.logging)

            implementation(libs.sqldelight.runtime)
            implementation(libs.sqldelight.coroutines)

            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.lifecycle.viewmodel.compose)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.ktor.client.mock)
        }

        androidMain.dependencies {
            implementation(compose.preview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.work.runtime)
            implementation(libs.androidx.biometric)
            implementation(libs.androidx.credentials)
            implementation(libs.androidx.credentials.play)
            implementation(libs.googleid)
            // Receipt scanner: camera preview/capture, and on-device text + QR reading.
            implementation(libs.androidx.camera.camera2)
            implementation(libs.androidx.camera.view)
            implementation(libs.androidx.camera.lifecycle)
            implementation(libs.mlkit.text)
            implementation(libs.mlkit.barcode)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.sqldelight.android)
            implementation(libs.koin.android)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.sqldelight.native)
        }
    }
}

sqldelight {
    databases {
        create("SynchelaDatabase") {
            packageName.set("ke.co.scxlabs.synchela.db")
            dialect("app.cash.sqldelight:sqlite-3-35-dialect:2.1.0")
            // src/commonMain/sqldelight is the default source folder.
        }
    }
}


compose.resources {
    // A fixed package, so code imports ke.co.scxlabs.synchela.resources.Res wherever it is built.
    packageOfResClass = "ke.co.scxlabs.synchela.resources"
}

// Settings for a build, from local.properties on a developer's machine or environment
// variables on CI (GitHub Actions secrets). Never committed.
val buildProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
/** A git answer for version naming, or null outside a git checkout (e.g. a source zip). */
fun git(vararg args: String): String? = runCatching {
    providers.exec { commandLine("git", *args); isIgnoreExitValue = true }
        .standardOutput.asText.get().trim().takeIf { it.isNotEmpty() }
}.getOrNull()

fun setting(property: String, env: String): String? =
    System.getenv(env)?.takeIf { it.isNotBlank() } ?: buildProps.getProperty(property)?.takeIf { it.isNotBlank() }

android {
    namespace = "ke.co.scxlabs.synchela"
    compileSdk = libs.versions.androidCompileSdk.get().toInt()
    // Pinned to what this machine's SDK actually has. Left unset, AGP picks its own default
    // version and tries to download it, which fails behind an unaccepted licence.
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "ke.co.scxlabs.synchela"
        minSdk = libs.versions.androidMinSdk.get().toInt()
        targetSdk = libs.versions.androidTargetSdk.get().toInt()
        // Versions: MAJOR.MINOR.PATCH from the git tag. A release is cut by tagging (v0.2.0);
        // CI then sets the name from the tag and the code from its run number, so every APK
        // installs over the last. Local builds say where they come from instead: the last tag
        // plus "-dev" (0.2.0-dev), numbered by commit count.
        versionCode = setting("synchela.versionCode", "SYNCHELA_VERSION_CODE")?.toInt()
            ?: git("rev-list", "--count", "HEAD")?.toIntOrNull() ?: 1
        versionName = setting("synchela.versionName", "SYNCHELA_VERSION_NAME")
            ?: ((git("describe", "--tags", "--abbrev=0", "--match", "v*")?.removePrefix("v") ?: "0.1.0") + "-dev")
        // Google's OAuth *web* client id (public, not a secret): native Google sign-in asks for
        // ID tokens addressed to it, which the API checks. Set synchela.googleWebClientId in
        // local.properties; empty hides the Google button.
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${setting("synchela.googleWebClientId", "SYNCHELA_GOOGLE_WEB_CLIENT_ID") ?: ""}\"")
    }

    buildFeatures { compose = true }

    // The release key. Lose it and no later APK can install over this one, so keep a copy.
    val storePath = setting("synchela.keystore", "SYNCHELA_KEYSTORE")
    signingConfigs {
        if (storePath != null) {
            create("release") {
                storeFile = file(storePath)
                storePassword = setting("synchela.keystorePassword", "SYNCHELA_KEYSTORE_PASSWORD")
                keyAlias = setting("synchela.keyAlias", "SYNCHELA_KEY_ALIAS") ?: "synchela"
                keyPassword = setting("synchela.keyPassword", "SYNCHELA_KEY_PASSWORD")
                    ?: setting("synchela.keystorePassword", "SYNCHELA_KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            // Which API a debug build talks to. Set `synchela.apiBase=https://...` in
            // local.properties (per machine, never committed) to use the live server; without
            // it, 10.0.2.2:8001 is the emulator's route to an API running on this computer.
            val localProps = Properties().apply {
                rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
            }
            val debugApi = localProps.getProperty("synchela.apiBase") ?: "http://10.0.2.2:8001"
            buildConfigField("String", "API_BASE", "\"$debugApi\"")
            isMinifyEnabled = false
        }
        release {
            val releaseApi = setting("synchela.releaseApiBase", "SYNCHELA_API_BASE")
                ?: setting("synchela.apiBase", "SYNCHELA_API_BASE_FALLBACK")
                ?: "https://CHANGE-ME.ts.net"
            buildConfigField("String", "API_BASE", "\"$releaseApi\"")
            // R8 strips Compose's debug checks and inlines a lot: scrolling is clearly smoother.
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
        // A release-speed build that installs over a debug one (same debug key, same data):
        // for judging smoothness on a phone. `./gradlew :composeApp:installProfile`.
        create("profile") {
            initWith(getByName("release"))
            val localProps = Properties().apply {
                rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
            }
            buildConfigField("String", "API_BASE", "\"${localProps.getProperty("synchela.apiBase") ?: "http://10.0.2.2:8001"}\"")
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }
    buildFeatures { buildConfig = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
