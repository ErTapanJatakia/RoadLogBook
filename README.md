# RoadLogbook

**Offline-first vehicle records for Android.**

RoadLogbook is a native Kotlin/Jetpack Compose application. Vehicle profiles and records are stored in a private on-device SQLite database; no account, backend, advertising SDK or paid service is required.

## V1 capabilities implemented
- Vehicle profile and odometer baseline
- Trip log with odometer and notes
- Fuel log with litres and odometer-based consumption estimate
- Service and maintenance history
- Recurring maintenance schedules by time and/or distance
- Device-local maintenance reminders with reboot rescheduling
- Expense ledger and total
- Record deletion and CSV text export through Android share sheet
- Versioned JSON full backup and transactional restore through Android's Storage Access Framework
- Backup import capped at 20 MB with strict UTF-8 validation
- English/Russian system locale resources
- Local-only storage; Android automatic backup is disabled

## Build
JDK 17 and Android SDK Platform 35:
`gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`

## Release signing
The release workflow must consume repository Actions secrets only. Never commit keystores, passwords, certificates containing private material, or signing properties. Keep the original keystore and its offline encrypted backup safe: updates must use the same signing identity.

## Deferred until final packaging
- Original app icon/logo artwork
- Final signed release APK and checksum
- Full phone/tablet physical acceptance
- Final release metadata and publication package

## Privacy
Records remain in the app's private local database. CSV export is user-initiated and shared only through Android's chooser.
