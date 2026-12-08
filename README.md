# RoadLogbook

**A privacy-first, offline vehicle logbook for Android.**

RoadLogbook is being built to help vehicle owners maintain a dependable record of mileage, fuel consumption, servicing, repairs, maintenance schedules and vehicle expenses.

## Product principles

- Native Android application for phones and tablets
- Offline-first and device-local data storage
- English (`en-IN`) and Russian (`ru-RU`) localization
- No account requirement, advertising SDKs, paid APIs or cloud dependency
- Clear, auditable vehicle and expense history

## V1 scope

1. Vehicle profile and odometer baseline
2. Trip and mileage records
3. Fuel fill-ups and consumption calculations
4. Service, maintenance and repair history
5. Vehicle expense ledger
6. Maintenance reminders stored locally
7. Data export and restore workflow

## Technology

- Kotlin
- Jetpack Compose
- Android SDK
- Minimum Android version: 8.0 (API 26)

## Build

Open the project in Android Studio with JDK 17 and Android SDK Platform 35, or run:

```bash
gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

## Project status

The repository currently contains the initial Android application foundation and localized dashboard. Feature implementation and automated verification are in progress.
