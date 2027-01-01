# NixHello (`:sample`)

Device-test host for the NixDistraction Android SDK: permission UX, live events, shareable log, and live `NixDistraction.workSessions` UI (no duplicate host session tracker).

## Requirements

- **JDK 17** (`JAVA_HOME` pointing at JDK 17)
- Android SDK (compileSdk 36, minSdk 26)
- Android Gradle Plugin 8+ (this project enables `buildFeatures { buildConfig = true }`)
- A license key issued for your `applicationId` (default sample id is `com.gopointtech.nixhello`)
- Physical phone + NIX beacon for connection events; compile / launch / license checks work without hardware

## Setup

1. Copy [`../local.properties.example`](../local.properties.example) → `local.properties` at the **repo root** (gitignored).
2. Set `sdk.dir` to your Android SDK path.
3. Set `NIX_LICENSE_KEY=nixlic_v1....` for the package id you will run.
4. If your evaluation key is bound to a different id (for example `com.acmefield.nixdemo`), change only `applicationId` in `sample/build.gradle.kts`. Keep `namespace = "com.gopointtech.nixhello"` — no package renames are required.

Set `nixMavenUser` and `nixMavenToken` in `local.properties` (or `NIX_MAVEN_USER` / `NIX_MAVEN_TOKEN` in CI). `:sample` pulls `com.gopointtech:nixdistraction:0.2.4` from `https://maven.nixdistraction.com/releases`.

Optional: put the same Maven keys in `~/.gradle/gradle.properties`, or set CI env `NIX_MAVEN_USER` / `NIX_MAVEN_TOKEN` / `NIX_LICENSE_KEY`.

## Build & test

```bash
./gradlew :sample:assembleDebug
./gradlew :sample:testDebugUnitTest
./gradlew :sample:processReleaseMainManifest   # merged permissions
```

There is no `:app` module in this project — use `:sample`.

## License wiring

`sample/build.gradle.kts` reads `NIX_LICENSE_KEY` from `local.properties` into `BuildConfig.NIX_LICENSE_KEY`. Empty/blank keys leave detection disabled (`LicenseStatus.MISSING`).

In the main status card, a valid key shows a green **Licensed** badge. During the 7-day grace period (`LicenseStatus.GRACE`), the header shows an amber **Grace period** badge and the **LICENSE STATUS** section appears with the grace end time and renewal instructions. Expired or invalid keys disable detection and show the status section.

## Docs

- [Quick start](../docs/quick-start.md)
- [Integration guide](../docs/integration-guide.md)
- [Google Play review template](../NixDistraction-SDK-Google-Play-Review-Template.pdf)
