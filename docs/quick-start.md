# Quick Start (Android)

Minimum steps to run NixDistraction in an Android app: add the library from the private Maven repository, set a license key, handle permissions from your app, initialize at process start, then start monitoring and observe dated events.

For a full example (permission screen, live event list, shareable log, `workSessions` card), see the [`:sample` NixHello](../sample/README.md) app in this repository.

## Requirements

- **JDK 17** (`JAVA_HOME` must point at a JDK 17 toolchain; newer system JDKs alone are not enough)
- minSdk **26**, compile/targetSdk **36** (as shipped)
- Android Gradle Plugin **8.10 or later** recommended for compileSdk 36 (the sample is tested with AGP 8.7.3, Gradle 8.11.1, and Kotlin 2.0.21 with `android.suppressUnsupportedCompileSdk=36`), with `buildFeatures { buildConfig = true }` when you use `BuildConfig`
- Maven repository credentials (`nixMavenUser` / `nixMavenToken`) and a license key issued for your app's `applicationId`, both provisioned by GoPoint Technology. Supported Maven download clients: Gradle, Maven, and `curl` (default `Python-urllib` User-Agent requests are blocked with Cloudflare 403 error 1010; pass a standard User-Agent if scripting with Python).
- A physical phone and a NIX beacon for connection events (emulator Bluetooth is insufficient). Compile, launch, and offline license checks work without hardware.

## 1. Add the library from the private Maven repository

The library is distributed from GoPoint Technology's private Maven repository at
`https://maven.nixdistraction.com/releases`. Access uses HTTP Basic credentials that
GoPoint Technology provisions for your organization.

### Credentials (pick one; never commit secrets)

**Preferred — project `local.properties` (gitignored):**

```properties
nixMavenUser=<username from GoPoint Technology>
nixMavenToken=<token from GoPoint Technology>
NIX_LICENSE_KEY=nixlic_v1.<payload>.<signature>
```

Copy [`local.properties.example`](../local.properties.example) as a starting point.

**CI:** set environment variables `NIX_MAVEN_USER` / `NIX_MAVEN_TOKEN` (and optionally `NIX_LICENSE_KEY`).

**Optional:** the same `nixMavenUser` / `nixMavenToken` keys in `~/.gradle/gradle.properties` for machine-wide credentials.

### `settings.gradle.kts`

Include `pluginManagement` (required on a fresh AGP 8+ project) and resolve credentials from `local.properties`, then env, then Gradle properties:

```kotlin
import java.util.Properties

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

val localProps = Properties().apply {
    val f = File(rootDir, "local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun cred(name: String, env: String): String =
    localProps.getProperty(name)
        ?: System.getenv(env)
        ?: providers.gradleProperty(name).orNull
        ?: error("Missing $name — set it in local.properties, $env, or ~/.gradle/gradle.properties")

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://maven.nixdistraction.com/releases") {
            credentials {
                username = cred("nixMavenUser", "NIX_MAVEN_USER")
                password = cred("nixMavenToken", "NIX_MAVEN_TOKEN")
            }
        }
    }
}
```

Do **not** copy a snippet that only calls `providers.gradleProperty(...).get()` unless the values also live in `~/.gradle/gradle.properties` or you pass `-P` flags — credentials in `local.properties` alone would not resolve.

Then in the host app module:

```kotlin
dependencies {
    implementation("com.gopointtech:nixdistraction:<version>")
}
```

Use the version GoPoint Technology gives you. If your build uses Groovy (`settings.gradle`),
declare the same repository with `maven { url "https://maven.nixdistraction.com/releases"; credentials { ... } }`.


## 2. Permissions checklist

The library manifest merges these permissions into the host app. Confirm them in the merged manifest / Play Console:

| Permission | Why the SDK needs it |
|---|---|
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Android requires location permission for BLE scanning. The SDK does not read GPS coordinates. |
| `ACCESS_BACKGROUND_LOCATION` | **Optional.** Only for automatic restart after a phone reboot (see below). Declared by the library; remove it if you stay foreground-only. |
| `BLUETOOTH`, `BLUETOOTH_ADMIN` (`maxSdkVersion="30"`) | Legacy Bluetooth on Android 11 and lower. |
| `BLUETOOTH_SCAN` (Android 12+, **without** `neverForLocation`) | Scan for the NIX iBeacon advertisements. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_LOCATION` | The always-on location-type foreground service that keeps scanning. |
| `RECEIVE_BOOT_COMPLETED` | Restart after reboot / update when allowed. |
| `POST_NOTIFICATIONS` (Android 13+) | Show the ongoing monitoring notification. |
| `WAKE_LOCK` | Keep scanning reliable while the screen is off. |

**Not** requested by the library: `INTERNET`, `BLUETOOTH_CONNECT`, `BLUETOOTH_ADVERTISE`.

**Your app owns the permission UX.** The SDK never shows a permission dialog, rationale, or settings screen by itself. Your app:

1. Explains why Bluetooth, Location, and Notifications are needed.
2. Requests the runtime permissions from an Activity (`ActivityResultContracts.RequestMultiplePermissions` or `requestPermissions`).
3. Calls `nix.notePermissionRequested(PermissionType.LOCATION)` (and the Bluetooth / Notifications types) right before showing each system dialog, so `nix.permissionStatus(...)` reports `DENIED` after a refusal instead of `NOT_DETERMINED`.
4. Checks status with `nix.permissionStatus(PermissionType.LOCATION)` etc. and, if the user permanently declined, links to Settings (for example `nix.createBackgroundLocationSettingsIntent()`, which opens your app's details page).
5. Calls `resumeMonitoringIfDesired()` from your main Activity's `onResume` so monitoring restarts when the worker opens the app.

### "While using the app" vs. "Allow all the time"

- **"While using the app" (`AUTHORIZED_WHEN_IN_USE`) is enough** to start monitoring and keep scanning while the app is in the background, the screen is off, and in deep Doze, and to recover after the app crashes in the background. It also avoids Google Play's background location declaration **if** you remove the permission from the merged manifest (see below).
- **"Allow all the time" (`ACCESS_BACKGROUND_LOCATION`, `AUTHORIZED_ALWAYS`)** is only needed if your app must restart monitoring automatically after a **phone reboot** before the user opens the app again. Without it, on Android 10+ (API 29+) the SDK skips the boot auto-start and resumes as soon as your app calls `resumeMonitoringIfDesired()` from the foreground.

The library manifest **does declare** `ACCESS_BACKGROUND_LOCATION`, so it appears in your merged manifest unless you remove it. If your app only needs "While using the app" location (no automatic restart after a reboot), add the `tools` namespace and remove it in your app manifest so Play Console does not see it:

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <uses-permission
        android:name="android.permission.ACCESS_BACKGROUND_LOCATION"
        tools:node="remove" />
</manifest>
```

Check the merged manifest (`./gradlew :sample:processReleaseMainManifest` in this repo's NixHello, or `:app:processReleaseMainManifest` if your module is named `:app`, or Android Studio's Merged Manifest view) to confirm it is gone. See the [Integration guide](integration-guide.md#permissions-checklist-and-host-app-vs-sdk-boundary) and the [Google Play review template](../NixDistraction-SDK-Google-Play-Review-Template.pdf).

## 3. Initialize early

Configure Java 17 + Kotlin JVM target 17, enable `BuildConfig` on AGP 8+, and wire the license key from gitignored `local.properties` (or CI env `NIX_LICENSE_KEY`) in your app module's `build.gradle.kts`:

```kotlin
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

val nixLocalProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
val nixLicenseKey = nixLocalProps.getProperty("NIX_LICENSE_KEY") ?: System.getenv("NIX_LICENSE_KEY") ?: ""

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

android {
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        buildConfig = true // required on AGP 8+; off by default
    }
    defaultConfig {
        buildConfigField("String", "NIX_LICENSE_KEY", """ + nixLicenseKey + """)
    }
}
```

Call `NixDistraction.initialize` from `Application.onCreate` so `BootReceiver` / `ScanResultReceiver` can resume after process death:

```kotlin
package com.example.yourapp // your app's package (BuildConfig and R live here)

import android.app.Application
import com.gopointtech.nixdistraction.NixDistraction
import com.gopointtech.nixdistraction.api.ConnectionListener
import com.gopointtech.nixdistraction.api.ExceptionListener
import com.gopointtech.nixdistraction.api.ForegroundNotificationSpec
import com.gopointtech.nixdistraction.api.LogLevel
import com.gopointtech.nixdistraction.api.NixConfig
import com.gopointtech.nixdistraction.api.PermissionRequestMode
import com.gopointtech.nixdistraction.api.worksessions.WorkSessionConfiguration
import com.gopointtech.nixdistraction.api.worksessions.WorkSessionDelegate
import com.gopointtech.nixdistraction.api.worksessions.WorkSessionSummary

class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val sdk = NixDistraction.initialize(
            this,
            NixConfig(
                permissionRequestMode = PermissionRequestMode.MANUAL,
                logLevel = if (BuildConfig.DEBUG) LogLevel.VERBOSE else LogLevel.WARNING,
                foregroundNotification = ForegroundNotificationSpec(
                    channelId = "nix_monitoring",
                    channelName = "Workplace monitoring",
                    notificationId = 1001,
                    contentTitle = "Workplace monitoring",
                    contentText = "Listening for the NIX beacon at work",
                    smallIconResId = R.drawable.ic_notification, // supply your own monochrome notification icon
                ),
            ),
        )
        sdk.licenseKey = BuildConfig.NIX_LICENSE_KEY // from gitignored local.properties

        // Recommended: built-in session accounting (pickups, in-app / distraction time).
        val sessions = sdk.workSessions
        sessions.applyConfiguration(WorkSessionConfiguration(countForegroundUseAsDistraction = false))
        sessions.delegate = object : WorkSessionDelegate {
            override fun workSessionDidEnd(summary: WorkSessionSummary) {
                // Persist or upload the summary — the SDK never uploads
            }
        }

        // Optional raw listeners (logging / advanced hosts). Do not also feed them
        // into a second tracker while using workSessions (double-counting).
        sdk.exceptionListener = ExceptionListener { type, at ->
            // Optional: use `at` for custom logic
        }
        sdk.connectionListener = ConnectionListener { connected -> }
    }
}
```

## 4. Request permissions, then start

Android cannot prompt without an Activity. Prefer `PermissionRequestMode.MANUAL`, explain Bluetooth + Location + Notifications, then:

```kotlin
val sdk = NixDistraction.getInstance()
// Use isLicenseValid to decide whether detection can run (true for VALID or GRACE),
// and licenseInfo.status to decide what to show in your UI.
if (sdk.isLicenseValid && sdk.canDetect()) {
    sdk.startMonitoring()
}
val info = sdk.licenseInfo
if (info.status == LicenseStatus.GRACE) {
    // Surface a renewal banner; detection continues for 7 days after info.expiryDate.
}
```

`canDetect()` treats background location as optional, so foreground-only installs can start. Prefer starting while the app is in the foreground (Android 12+ foreground service rules).

In your main Activity:

```kotlin
override fun onResume() {
    super.onResume()
    NixDistraction.getInstance().resumeMonitoringIfDesired()
}
```

## 5. License key (never commit)

Put `NIX_LICENSE_KEY` in **`local.properties`** (gitignored). The sample and host snippets map it to `BuildConfig.NIX_LICENSE_KEY`. An empty or blank key reports `LicenseStatus.MISSING` (same as never set), not `INVALID`.

The license is checked on the device; the SDK makes no network call to validate it.

Request keys from **sales@gopointtech.com** (format `nixlic_v1.<payload>.<signature>`).

## Next

- [Integration guide](integration-guide.md)
- [Google Play review template](../NixDistraction-SDK-Google-Play-Review-Template.pdf)
- [Android event principles](https://nixdistraction.com/developers/android#lifecycle)
- [Known limitations](https://nixdistraction.com/developers/android)
- [NixHello sample README](../sample/README.md)
