import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    androidTarget { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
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
            implementation(libs.serialization.json)
        }
        commonTest.dependencies { implementation(kotlin("test")) }
        androidMain.dependencies { implementation(libs.activity.compose) }
    }
}

compose.resources { packageOfResClass = "com.finora.app.res" }

android {
    namespace = "com.finora.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.finora.money"
        minSdk = 24
        targetSdk = 35
        versionCode = 101
        versionName = "3.0.1"
    }
    // Release signing uses your own key when the env vars exist, otherwise the debug key.
    val keystore = System.getenv("FINORA_KEYSTORE")
    signingConfigs {
        if (keystore != null) create("finora") {
            storeFile = file(keystore)
            storePassword = System.getenv("FINORA_STORE_PASSWORD")
            keyAlias = System.getenv("FINORA_KEY_ALIAS")
            keyPassword = System.getenv("FINORA_KEY_PASSWORD")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("finora") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
