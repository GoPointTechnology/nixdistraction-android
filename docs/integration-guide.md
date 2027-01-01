# Integration Guide (Android)

Lifecycle, license, monitoring, permissions, and host responsibilities for `com.gopointtech:nixdistraction`.

For the private Maven repository setup, see [Quick start](quick-start.md#1-add-the-library-from-the-private-maven-repository). For Play Console declarations, see the [Google Play review template](../NixDistraction-SDK-Google-Play-Review-Template.pdf).

## SDK lifecycle

1. **`NixDistraction.initialize(context, config)`** — call once from `Application.onCreate`. Later calls update config on the singleton.
2. **Set `licenseKey`** — detection stays disabled until `isLicenseValid` is true (which covers both `VALID` and `GRACE`).
3. **Wire listeners** — `exceptionListener`, `connectionListener`, `btuuidListener`, and/or `addEventObserver`.
4. **Request permissions** from an Activity (manual mode). Your app owns this step; see [Permissions checklist](#permissions-checklist-and-host-app-vs-sdk-boundary).
5. **`startMonitoring()`** — starts the always-on **location-type** foreground service and presence engine, and persists a **desired** flag. Prefer a foreground Activity context on Android 12+.
6. **`stopMonitoring()`** — stops the foreground service and clears the desired flag (no auto-resume until start again).
7. **Auto-resume** — After `licenseKey` is set (valid/grace) and from `BootReceiver` (`BOOT_COMPLETED` / `MY_PACKAGE_REPLACED` / QuickBoot), resume runs when the desired flag is set. Do not expect resume during `initialize()` before the key is applied. If the platform refuses a background foreground-service start — or skips `MY_PACKAGE_REPLACED` (`mBroadcastConsumerSkip`) — a persisted **periodic** JobScheduler watchdog (15 min, kept while desired) re-arms the name-filtered PendingIntent wake scan. A foreground-service start always disarms that wake scan.

There is **no** workday / keepAlive API on Android (always-on foreground service). There is **no** demo mode and **no** location callback API.

## Getting the library

Add GoPoint Technology's private Maven repository `https://maven.nixdistraction.com/releases` with the `nixMavenUser` / `nixMavenToken` credentials GoPoint Technology provisions for you.

**Convention (same as Quick start / Onboarding Guide):** put credentials and `NIX_LICENSE_KEY` in the project's gitignored **`local.properties`**. CI may use env vars `NIX_MAVEN_USER` / `NIX_MAVEN_TOKEN`. Optionally mirror Maven credentials in `~/.gradle/gradle.properties`. Requires **JDK 17**, and AGP 8+ needs `buildFeatures { buildConfig = true }` when using `BuildConfig.NIX_LICENSE_KEY`. Include `pluginManagement { ... }` in `settings.gradle.kts` on a fresh project.

Full snippet: [Quick start](quick-start.md#1-add-the-library-from-the-private-maven-repository).

Published artifacts: release **AAR** + **POM** + **Dokka `-javadoc.jar`**. There is **no `-sources.jar`** (closed-source commercial SDK); public Kotlin `@Metadata` in the AAR plus the javadoc jar give IDE navigation/docs without shipping library source.

## License

Same `nixlic_v1` Ed25519 tokens as iOS. Bundle / package binding uses the Android `applicationId`. Verification is offline: the SDK checks the signature and `applicationId` on the device and makes no network request (the library does not declare `INTERNET`).

Wire the key at build time from `local.properties` → `BuildConfig.NIX_LICENSE_KEY` (property name `NIX_LICENSE_KEY`). Empty or blank strings are treated as **MISSING** (same as never set), not **INVALID**.

| Status | Detection | When |
|---|---|---|
| VALID | On | Signature + applicationId + not expired |
| GRACE (7 days after expiry) | On | Within grace window; logs a warning to `logSink` if configured (default `null`) and does not show UI automatically |
| EXPIRED | Off | Past grace |
| INVALID | Off | Bad format, bad signature, wrong applicationId, etc. |
| MISSING | Off | Key never set, or empty/blank string |

If the license stops being usable (grace ends, or the key is cleared or replaced with an unusable one) **while monitoring is already running**, the SDK stops delivering exception events to `exceptionListener` / `addEventObserver` and to `workSessions`, and stops the monitoring service the same way it refuses a start for licensing. This happens on the next event or sighting, or within about 60–120 s of awake time via a periodic recheck (the recheck timer pauses while the device is in deep sleep; events and sightings are still checked when the device wakes) (license results are cached for 60 s). The persisted "desired" flag is kept, so monitoring resumes once a usable key is set and `resumeMonitoringIfDesired()` runs. Connection-state callbacks (`connectionListener`) are not license-gated, matching iOS; the `workSessions` connection feed is.

Use `sdk.isLicenseValid` to decide whether detection can run, and inspect `sdk.licenseInfo` (`status`, `tier`, `expiryDate`, `invalidReason`) to decide what to display in your UI:

```kotlin
val info = sdk.licenseInfo
when (info.status) {
    LicenseStatus.VALID -> showLicensed()
    LicenseStatus.GRACE -> {
        val graceEnd = info.expiryDate?.plusSeconds(7L * 24L * 60L * 60L)
        showGraceBanner(graceEnd)
    }
    LicenseStatus.EXPIRED, LicenseStatus.INVALID, LicenseStatus.MISSING -> {
        showLicenseInactive(info.invalidReason)
    }
}
```

Obtain keys from sales@gopointtech.com for your `applicationId`.

## Events

Dated `ExceptionType` values (main thread, ordered):

| Type | Meaning |
|---|---|
| `NIX_CONNECTED` / `NIX_DISCONNECTED` | Workplace NIX presence |
| `SCREEN_LOCKED` / `SCREEN_UNLOCKED` | Screen state (USER_PRESENT unlock path; not SCREEN_ON) |
| `BLUETOOTH_OFF` | Radio off; live session closed with dated disconnect |
| `LOCATION_SERVICES_OFF` | Location mode off |
| `NIX_PAUSED` | Reserved / rare |
| `NONE` | Idle |

`BtuuidListener` delivers the NIX Bluetooth identifier separately (the NIX Bluetooth MAC address; NixHello shows it as a **Device UUID** event in debug builds).

Use `occurredAt` / dated fields for session accounting — not delivery time. See [https://nixdistraction.com/developers/android#lifecycle](https://nixdistraction.com/developers/android#lifecycle).

## Permissions checklist and host app vs. SDK boundary

### Who does what

| Task | Host app | SDK |
|---|---|---|
| Explain why permissions are needed (rationale UI) | **Owns** | — |
| Show the system runtime permission dialogs | **Owns** (from an Activity) | Never prompts |
| Record that a dialog was shown | Calls `notePermissionRequested(...)` before each dialog | Stores the "asked" flag so status can distinguish `NOT_DETERMINED` from `DENIED` |
| Read permission state | Calls `permissionStatus(type)`, `canDetect()`, `hasBackgroundLocation()` | Reports `PermissionStatus` |
| Send the user to Settings after a permanent denial or to upgrade to "Allow all the time" | **Owns** (launches the Intent) | Provides `createBackgroundLocationSettingsIntent()` (opens the app details page) and `backgroundLocationPermission()` |
| Optional reminders / banners (e.g. suggest "Allow all the time") | **Owns** (optional) | — |
| Ongoing foreground-service notification text and icon | Supplies `ForegroundNotificationSpec` | Shows it while monitoring |
| Adapt to missing permissions | — | Does not start, or skips background restarts, without crashing |

### Checklist

- [ ] Merged manifest contains the library permissions listed in [Quick start](quick-start.md#2-permissions-checklist).
- [ ] Decided **Path A (foreground-only)** or **Path B (Allow all the time)** — see below. For Path A, removed `ACCESS_BACKGROUND_LOCATION` with `tools:node="remove"`.
- [ ] Rationale shown before the Bluetooth, Location, and Notifications prompts.
- [ ] `notePermissionRequested(PermissionType.BLUETOOTH)`, `notePermissionRequested(PermissionType.LOCATION)`, and `notePermissionRequested(PermissionType.NOTIFICATIONS)` called right before the matching system dialogs.
- [ ] `permissionStatus(PermissionType.LOCATION)` checked: `AUTHORIZED_WHEN_IN_USE` or `AUTHORIZED_ALWAYS` is enough to start.
- [ ] `startMonitoring()` called from the foreground once `isLicenseValid && canDetect()`.
- [ ] `resumeMonitoringIfDesired()` called from the main Activity's `onResume`.
- [ ] Foreground-service notification text explains workplace monitoring in your own words.
- [ ] Play Console declarations and Data Safety prepared with the [Google Play review template](../NixDistraction-SDK-Google-Play-Review-Template.pdf).

`PermissionType` values: `BLUETOOTH`, `LOCATION`, `NOTIFICATIONS`, `BATTERY_OPTIMIZATION`. `BATTERY_OPTIMIZATION` reports whether the app is exempt from battery optimization (`AUTHORIZED` / `DENIED`); it is not a runtime permission.

`requiredPermissions()` lists the permissions the library declares an interest in, including `ACCESS_BACKGROUND_LOCATION` on Android 10+. `canDetect()` treats background location as **optional** (the minimum grant check used for start/resume excludes it). `allRequiredPermissionsAuthorized()` is true only when background location is also granted.

## Location permission: foreground-only vs. "Allow all the time"

| Status | Meaning | Monitoring |
|---|---|---|
| `AUTHORIZED_WHEN_IN_USE` | Fine location only ("While using the app") | Starts from the foreground. Verified on a physical Android phone (Android 17 / API 37, targetSdk 36): keeps scanning while the app is in the background, with the screen off, through deep Doze, across NIX plug disconnect/reconnect, and after the app crashes in the background. **Does not auto-restart after a phone reboot** on Android 10+ — resumes when the app is next opened. |
| `AUTHORIZED_ALWAYS` | Fine + `ACCESS_BACKGROUND_LOCATION` ("Allow all the time") | Also allows automatic restart after a reboot (and other background restarts) on Android 10+. Google Play reviews this permission. |
| `WHEN_IN_USE` | Legacy alias of `AUTHORIZED_WHEN_IN_USE` | Same as `AUTHORIZED_WHEN_IN_USE`. |

### Path A — Foreground-only (recommended for most apps)

- Ask only for "While using the app" location.
- Remove the library's `ACCESS_BACKGROUND_LOCATION` declaration so Play Console does not treat the app as using background location:

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <uses-permission
        android:name="android.permission.ACCESS_BACKGROUND_LOCATION"
        tools:node="remove" />
</manifest>
```

- Trade-off: after a phone reboot, monitoring stays off until the worker opens the app. With `resumeMonitoringIfDesired()` in `onResume`, it restarts as soon as the app is opened.

### Path B — Allow all the time (only if post-reboot auto-restart is required)

- Keep the library's `ACCESS_BACKGROUND_LOCATION` declaration.
- Request fine location first; Android requires "Allow all the time" to be requested separately afterwards, or chosen in Settings:

```kotlin
// After fine location is granted:
val bg = nix.backgroundLocationPermission() // "android.permission.ACCESS_BACKGROUND_LOCATION" on Android 10+, null below
// Request bg from an Activity, or:
startActivity(nix.createBackgroundLocationSettingsIntent())
```

- Show a prominent in-app disclosure before asking for "Allow all the time" (sample copy in the [Google Play review template](../NixDistraction-SDK-Google-Play-Review-Template.pdf#path-b-background-location-only-if-post-reboot-auto-restart-is-required)).
- Hosts may start with Path A and offer the upgrade later (NixHello shows a dismissible reminder after 24 h).

### Android 9 and lower

`ACCESS_BACKGROUND_LOCATION` exists only on Android 10 (API 29) and later. On Android 9 (API 28) and lower there is no separate background location grant, `hasBackgroundLocation()` returns true, and the SDK does not skip background restarts for lack of it.

## Background behavior

- Filtered BLE scan by advertised name **`GOPOINT NIX`** (PendingIntent wake uses the same filter). Apple manufacturer `ScanFilter` matched 0 results on a tested Android phone; see [https://nixdistraction.com/developers/android](https://nixdistraction.com/developers/android).
- Any advertising NIX keeps presence (no allowlist / RSSI floor); see [https://nixdistraction.com/developers/android](https://nixdistraction.com/developers/android).
- Location-type foreground service + persistent notification (host supplies `ForegroundNotificationSpec`).
- `BootReceiver` restarts monitoring after `BOOT_COMPLETED` / package replace / QuickBoot **only when `ACCESS_BACKGROUND_LOCATION` ("Allow all the time") is granted** on API 29+. Without it the SDK skips the background start (a location foreground service started from the background throws `SecurityException` on API 34+) and monitoring resumes the next time the app opens.
- Call `resumeMonitoringIfDesired()` from your main Activity's `onResume` so monitoring restarts whenever the worker opens the app (after a reboot without Always, or if Android stopped the service while your process stayed alive).
- OEM battery / auto-start settings can still block restarts — verify on the devices your workers use.

## Host responsibilities

- Permission UX, rationale, and settings links (see the boundary table above): allow Continue with "While using the app"; offer "Allow all the time" later only if you chose Path B.
- Notification channel copy and small icon.
- Shift boundaries, uploads, and business rules for sessions (the SDK provides optional `workSessions` accounting; see sample NixHello UI).
- Play Console declarations and Data Safety disclosures (Bluetooth + location permission for workplace beacon detection; no claim of continuous GPS tracking beyond what you actually do). See the [Google Play review template](../NixDistraction-SDK-Google-Play-Review-Template.pdf).
- Keeping Maven credentials and the license key out of git (`local.properties`, CI secrets, or optional `~/.gradle/gradle.properties` — never commit them).

## Logging

- Default `LogLevel.WARNING`.
- Debug / device-test builds may use `VERBOSE` (can include identifiers such as the NIX Bluetooth address). Do not ship verbose to production users.
- Raw NIX sighting lines are rate-limited (~once / 30 s; RSSI swings do not reset the gate). Prefer not mirroring DEBUG sightings into a user-visible log.

## Sample app

`:sample` **NixHello** demonstrates permissions, live events, Device UUID, in-SDK `workSessions` UI, share/export of the event log, and verbose debug logging. See [sample/README.md](../sample/README.md). Merged-manifest check in that module: `./gradlew :sample:processReleaseMainManifest`.
