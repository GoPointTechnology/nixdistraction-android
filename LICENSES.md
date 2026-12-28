# Third-Party Licenses

This document lists the third-party software the NixDistraction Android SDK depends on.

## Bundled in the AAR

The published `nixdistraction` AAR (`nixdistraction-<version>.aar`) does **not** bundle third-party code. Its `classes.jar` contains only NixDistraction SDK classes.

## Runtime dependencies (resolved by Gradle, not bundled)

When your app adds `com.gopointtech:nixdistraction`, Gradle resolves these runtime dependencies from Maven Central / Google Maven. They are separate artifacts governed by their own licenses:

| Component | Coordinates | License |
|---|---|---|
| Kotlin Standard Library | `org.jetbrains.kotlin:kotlin-stdlib` | Apache License 2.0 |
| kotlinx.coroutines | `org.jetbrains.kotlinx:kotlinx-coroutines-core` | Apache License 2.0 |
| Bouncy Castle Provider | `org.bouncycastle:bcprov-jdk18on` | Bouncy Castle Licence (MIT-style) |
| AndroidX Core KTX | `androidx.core:core-ktx` | Apache License 2.0 |
| AndroidX Lifecycle Runtime KTX | `androidx.lifecycle:lifecycle-runtime-ktx` | Apache License 2.0 |
| AndroidX Lifecycle Process | `androidx.lifecycle:lifecycle-process` | Apache License 2.0 |

- Apache License 2.0: https://www.apache.org/licenses/LICENSE-2.0
- Bouncy Castle Licence: https://www.bouncycastle.org/licence.html

The Gradle wrapper scripts in this repository (`gradlew`, `gradlew.bat`) are part of Gradle and are licensed under the Apache License 2.0.
