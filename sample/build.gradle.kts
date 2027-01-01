import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

fun loadLicenseKey(): String {
    // Prefer local.properties (gitignored), then legacy nixhello.local.properties.
    // Property name: NIX_LICENSE_KEY (Onboarding Guide / Quick Start convention).
    // Never commit a real key. Empty string disables detection until set.
    val candidates = listOf(
        rootProject.file("local.properties"),
        rootProject.file("nixhello.local.properties"),
        project.file("local.properties"),
        project.file("nixhello.local.properties"),
    )
    for (file in candidates) {
        if (!file.exists()) continue
        val props = Properties()
        file.inputStream().use { props.load(it) }
        val key = props.getProperty("NIX_LICENSE_KEY")
            ?: props.getProperty("nixLicenseKey")
            ?: props.getProperty("nixhello.licenseKey")
            ?: props.getProperty("NIXHELLO_LICENSE_KEY")
        if (!key.isNullOrBlank()) return key.trim()
    }
    return System.getenv("NIX_LICENSE_KEY")?.trim().orEmpty()
}

android {
    namespace = "com.gopointtech.nixhello"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.gopointtech.nixhello"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        buildConfigField("String", "NIX_LICENSE_KEY", "\"${loadLicenseKey()}\"")
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            buildConfigField("boolean", "VERBOSE_SDK_LOGS", "true")
        }
        release {
            isMinifyEnabled = false
            buildConfigField("boolean", "VERBOSE_SDK_LOGS", "false")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        // Required on AGP 8+ so BuildConfig.NIX_LICENSE_KEY / DEBUG are generated.
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.isReturnDefaultValues = true
        unitTests.all { it.forkEvery = 1 }
    }
}

dependencies {
    implementation("com.gopointtech:nixdistraction:0.2.4")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.robolectric)
    testImplementation("androidx.test:core:1.6.1")
}
