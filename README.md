# NixDistraction Android SDK — Sample App & Docs

Public sample application (`NixHello`), integration documentation, and Google Play review template for the **NixDistraction Android SDK** (`com.gopointtech:nixdistraction:0.2.2`).

> **Evaluation access:** The SDK AAR is hosted on our private Maven repository (`https://maven.nixdistraction.com/releases`). Request a 30-day evaluation license key, Maven credentials, and loaner NIX beacon at [nixdistraction.com/request-access](https://nixdistraction.com/request-access).

## What's in this repository

- [`sample/`](./sample/README.md) — **NixHello** (`:sample`), a standalone Compose host app showing permission UX, live BLE connection/exception events, shareable logs, and in-SDK `workSessions` tracking (pulls `com.gopointtech:nixdistraction:0.2.2` from Maven).
- [`docs/quick-start.md`](./docs/quick-start.md) — Step-by-step Android Quick Start (Maven credentials, permissions, `Application.onCreate` initialization, `workSessions`, and verification).
- [`docs/integration-guide.md`](./docs/integration-guide.md) — Deeper architecture, lifecycle, foreground vs. background location paths, and API guidance.
- [`NixDistraction-SDK-Google-Play-Review-Template.pdf`](./NixDistraction-SDK-Google-Play-Review-Template.pdf) — Google Play Data Safety, foreground-service, and background-location declaration template.
- [`LICENSE`](./LICENSE) — Proprietary Commercial License (Hamilton Performance Electronics, LLC, d/b/a Go Point Technology).

## Quick Setup (`NixHello`)

1. Copy [`local.properties.example`](./local.properties.example) → `local.properties` (gitignored):
   ```properties
   sdk.dir=/path/to/Android/sdk
   nixMavenUser=<username from GoPoint Technology>
   nixMavenToken=<token from GoPoint Technology>
   NIX_LICENSE_KEY=nixlic_v1.<payload>.<signature>
   ```
2. Build & run unit tests (JDK 17 required):
   ```bash
   ./gradlew :sample:assembleDebug
   ./gradlew :sample:testDebugUnitTest
   ./gradlew :sample:assembleRelease
   ```

### applicationId and license key alignment

The sample's `applicationId` is `com.gopointtech.nixhello` (see `sample/build.gradle.kts`), and a license key only works for the `applicationId` it was issued for.

- If your evaluation key was issued for `com.gopointtech.nixhello`, build the sample as is.
- If it was issued for your own app ID (for example `com.acmefield.nixdemo`), change only `applicationId` in `sample/build.gradle.kts`. Keep `namespace = "com.gopointtech.nixhello"`; no package renames are needed.
- If a build variant adds a suffix (for example `applicationIdSuffix = ".debug"`), the installed `applicationId` becomes `com.gopointtech.nixhello.debug`, and the key must be issued for that exact ID. The sample defines no suffix today.
- `assembleRelease` produces an unsigned release APK unless you configure signing; use `assembleDebug` for quick evaluation runs.

## Links

- Public Developer Docs: [nixdistraction.com/developers/android](https://nixdistraction.com/developers/android)
- iOS SDK & Sample: [GoPointTechnology/nixdistraction-ios](https://github.com/GoPointTechnology/nixdistraction-ios)
- Support: dev@nixdistraction.com · Licensing: sales@gopointtech.com
