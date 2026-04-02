# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build Commands

```bash
# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease

# Run unit tests
./gradlew testDebugUnitTest

# Run instrumented tests (requires connected device/emulator)
./gradlew connectedAndroidTest

# Lint check
./gradlew lint

# Clean build
./gradlew clean
```

## Architecture Overview

**Red Guardiana** is a women's safety Android app (TFG project). Users can request walking escorts, trigger emergency alerts, and report unsafe locations on a shared map.

**Pattern:** Single-Activity MVVM + Jetpack Compose, with Firebase Realtime Database as the sole backend (no local DB).

### Key Architectural Components

- **`MainViewModel`** — Central state manager for the entire app. Holds all `StateFlow` state, starts/stops Firebase listeners, and orchestrates business logic (alerts, escorts, friends, location). Almost all Firebase reads/writes happen here or in the two background services.

- **`LocationTrackingService`** — Foreground service that queries the Fused Location API every 5 seconds and writes to `users/{uid}/location` in Firebase. Also updates `active_guardians/{uid}` when the user is in guardian mode.

- **`AlertMessagingService`** — FCM listener service. On incoming alert, it calculates distance from the current device to the alert origin and triggers local notifications if within radius (30m for orange, 100m for red alerts).

- **`FCMSender`** — HTTP client that posts to the Firebase Cloud Messaging legacy API to push notifications to specific device tokens.

### UI Structure

Navigation is handled via Jetpack Navigation Compose with a `BottomNavigationBar` (4 tabs). Screens live in `ui/screens/`, reusable dialog composables live in `ui/components/`.

Key screens:
- `MapScreen` — Interactive Google Map with markers for alerts, safe havens, guardians, and static reports.
- `SosScreen` — Emergency center; red/orange alert buttons; starts audio recording on red alert.
- `ReportsScreen` — Community-reported unsafe locations.
- `ProfileScreen` — User profile, role toggle (victim ↔ guardian), stats.

### Firebase Data Structure

```
users/{uid}/location          — real-time position
active_guardians/{uid}        — guardians currently online
alerts/{uid}                  — active emergency alerts
escort_requests/{id}          — escort coordination (victim, guardian, status)
friend_requests/{id}          — friend connection requests
emergency_messages/{uid}      — SOS notifications for verified contacts
```

### Role System

The app has two roles: **victim** (requests escorts, triggers SOS) and **guardian** (accepts escort requests, receives proximity alerts). Role state is stored in Firebase and reflected in `MainViewModel.isGuardian: StateFlow<Boolean>`. Several UI elements toggle based on this flag.

## Tech Stack

- **Language:** Kotlin 2.0.21
- **UI:** Jetpack Compose + Material 3 (Compose BOM 2024.09.00)
- **Backend:** Firebase Auth, Firebase Realtime Database (europe-west1), Firebase Cloud Messaging
- **Maps:** Google Maps SDK + `maps-compose:4.3.0`
- **Location:** Google Play Services Fused Location API
- **Min SDK:** 26 (Android 8.0), Target SDK: 36
- **Build:** AGP 8.10.1, Gradle 8.10.1

## Important Notes

- All UI text is in Spanish.
- `google-services.json` and the Maps API key in `AndroidManifest.xml` are required for the app to function; do not remove them.
- The `@OptIn` annotations for experimental Compose APIs must be placed at the function level, not file level.
- Audio recording permission is requested at runtime and used automatically when a red alert is triggered.
- Active implementation plans are tracked in `docs/plans/`.
