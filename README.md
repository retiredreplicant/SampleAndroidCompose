# Sample Android Jetpack Compose App

[![Android CI](https://github.com/retiredreplicant/SampleAndroidCompose/actions/workflows/android-ci.yml/badge.svg)](https://github.com/retiredreplicant/SampleAndroidCompose/actions/workflows/android-ci.yml)

An offline-first Android app that browses comic book characters from the
[Comic Vine API](https://comicvine.gamespot.com/api/). It is a learning project that demonstrates
current Android architecture, libraries, testing and CI practices.

Originally forked from [hamidovmurad/SampleAndroidCompose](https://github.com/hamidovmurad/SampleAndroidCompose)
and since modernized.

## Screenshots

<img src="images/screenshot.png" alt="Character list screen" width="200">

## Features

- Character list and character details screens
- Offline-first: data is cached in a local database, so previously loaded characters still show without a network connection
- Clear loading and error states, with retry
- Characters without artwork are hidden

## Architecture

- **Clean architecture** with three layers:
  - **UI:** Jetpack Compose screens and ViewModels (MVVM, unidirectional data flow)
  - **Domain** (`:domain` module, pure Kotlin with no Android dependencies): models, the repository interface and use cases
  - **Data:** a repository that uses Room as the single source of truth and refreshes it from the network
- Dependencies point inward: the UI and data layers depend on the domain layer, never the other way around
- Typed error handling with sealed result and error types

## Tech Stack

- **Language:** Kotlin 2.4, Coroutines and Flow
- **UI:** Jetpack Compose, Material 3, type-safe Navigation Compose, Coil 3 for images
- **Dependency injection:** Hilt (with KSP)
- **Database:** Room 3
- **Networking:** Retrofit 3, OkHttp 5, kotlinx.serialization
- **Build:** Gradle 9, AGP 9, Gradle version catalog, R8 code and resource shrinking

## Testing

- JVM unit tests for the ViewModels, repository, use cases and Room DAO
  (JUnit 4, kotlinx-coroutines-test, hand-written fakes)
- Compose UI tests running on the JVM with Robolectric
- Instrumented navigation test using Hilt test bindings

```bash
./gradlew testDebugUnitTest :domain:test   # unit and Robolectric tests
./gradlew connectedDebugAndroidTest        # instrumented tests (needs a device or emulator)
```

## Continuous Integration

A GitHub Actions workflow ([android-ci.yml](.github/workflows/android-ci.yml)) runs on every push and
pull request to `main`, with two jobs running in parallel:

- **Build, test and lint:**
  - builds the debug APK and the R8-shrunk release APK
  - runs the unit tests and Android Lint
  - uploads the APKs, the R8 mapping file and the test and lint reports as artifacts
- **Instrumented tests:** boots an Android emulator and runs the instrumented tests

Both jobs are required status checks: pull requests can't merge into `main` until they pass.

The release APK is signed with an upload key stored in encrypted GitHub secrets. Builds without access to
the secrets fall back to the debug key: local builds, and pull requests from forks or Dependabot.

[Dependabot](.github/dependabot.yml) opens weekly pull requests to update the workflow's actions and the
Gradle dependencies, and CI checks each one. Dependabot skips some AndroidX libraries on Google Maven
(such as core-ktx, activity and lifecycle) because it can't read their release dates; Lint's dependency
check flags updates for those instead.

## Getting Started

1. Clone the repository:

   ```bash
   git clone https://github.com/retiredreplicant/SampleAndroidCompose.git
   ```

2. Get a free API key from [Comic Vine](https://comicvine.gamespot.com/api/).

3. Add it to `local.properties` in the project root. This file is not committed to git:

   ```properties
   COMIC_VINE_API_KEY=your_key_here
   ```

4. Open the project in a recent version of Android Studio and run the `app` configuration.

The app requires Android 8.0 (API 26) or later and targets Android 17 (API 37).
