# Game Station

A lightweight Android game launcher inspired by the PS4 dashboard, built with Kotlin and Jetpack Compose.

## Current build

- **Version:** 0.1.0 (debug)
- **Minimum Android:** 9 / API 28
- **UI:** Dark navy + neon blue, horizontal game tiles
- **App model:** Standalone app; it does not replace the Android home screen

## Features

- Detects launchable apps installed on the device
- Dashboard carousel and searchable library
- Favorites saved locally on the device
- One-tap app launch
- Device RAM and free internal-storage panel
- Custom adaptive launcher icon
- GitHub Actions debug APK build

## Get the APK

Open the [Actions page](../../actions/workflows/android.yml), choose the latest successful **Android CI** run, then download the `game-station-debug-apk` artifact.

## Build locally

Open the repository in Android Studio with JDK 17 support, then run the `app` configuration. The project uses Gradle Kotlin DSL and Android Gradle Plugin 8.7.3.
