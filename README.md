# RoadLogbook

**Offline-first vehicle records for Android.**

RoadLogbook is a native Kotlin/Jetpack Compose application. Vehicle profiles and records are stored in a private on-device SQLite database; no account, backend, advertising SDK or paid service is required.

## V1 capabilities implemented
- Vehicle profile and odometer baseline
- Trip log with odometer and notes
- Fuel log with litres and odometer-based consumption estimate
- Service and maintenance history
- Expense ledger and total
- Record deletion and CSV text export through Android share sheet
- English/Russian system locale resources
- Local-only storage; Android backup is disabled

## Build
JDK 17 and Android SDK Platform 35:
`gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`

## Release signing
The release workflow must consume repository Actions secrets only. Never commit keystores, passwords, certificates containing private material, or signing properties. Keep the original keystore and its offline encrypted backup safe: updates must use the same signing identity.

## Deferred until final packaging
- Original app icon/logo artwork
- Final signed release APK and checksum
- Full phone/tablet physical acceptance
- Restore/import flow and scheduled maintenance notifications (tracked as V1 release blockers)

## Privacy
Records remain in the app's private local database. CSV export is user-initiated and shared only through Android's chooser.
