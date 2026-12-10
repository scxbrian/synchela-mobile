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
        versionCode = 1
        versionName = "0.1.0"
        // Google's OAuth *web* client id (public, not a secret): native Google sign-in asks for
        // ID tokens addressed to it, which the API checks. Set synchela.googleWebClientId in
        // local.properties; empty hides the Google button.
        val idProps = Properties().apply {
            rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
        }
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${idProps.getProperty("synchela.googleWebClientId") ?: ""}\"")
    }

    buildFeatures { compose = true }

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
            buildConfigField("String", "API_BASE", "\"https://CHANGE-ME.ts.net\"")
            isMinifyEnabled = false
        }
    }
    buildFeatures { buildConfig = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
