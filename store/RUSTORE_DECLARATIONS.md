# RuStore Declarations — RoadLogBook 1.0.0

**App:** RoadLogBook  
**Package:** `com.roadlogbook.app`  
**Release:** 1.0.0 (versionCode 1)  
**Audit basis:** `main` source and Android manifest reviewed 9 December 2026.

This document is a console-entry worksheet. Use the current RuStore Console labels and disclose any additional behavior RuStore identifies during APK analysis. Do not state that the app collects no data without distinguishing local processing from off-device transmission.

## 1. Data handling declaration

### Verified implementation

- Vehicle profile, registration field, odometer baseline, trip/fuel/service/expense records, notes and maintenance schedules are entered by the user and stored in the app-private SQLite database.
- The app has no account registration, developer backend, network permission, advertising SDK, analytics SDK or crash-reporting SDK in its current dependency/manifest configuration.
- Maintenance reminders are scheduled and evaluated on-device. Notification permission is requested on Android 13+ when the user creates a maintenance schedule and permission is not already granted.
- CSV is passed to Android's user-controlled share chooser. A receiving app is selected by the user.
- JSON backup is written to a destination selected through Android's document picker. Restore reads a file selected by the user and replaces local records only after an in-app confirmation.
- Android automatic app-data backup is disabled.
- No location, contacts, calendar, camera, microphone, SMS, call log, payment, account, advertising identifier or device identifier access is implemented.

### Recommended console answers

RuStore's published definition asks developers to identify data types collected and/or transferred by the app, including data sent through SDKs. The current app does not transmit app records to the developer or a RoadLogBook-operated service.

| Console question / data type | Recommended declaration | Reason |
|---|---|---|
| Data transmitted to developer/backend | None | No backend, no INTERNET permission, no network SDK |
| Data transmitted by SDKs | None identified | No analytics, ads, crash or network SDK in app dependencies |
| Location | Not collected | No location permission or location API use |
| Personal info — name/email/phone/address/user ID | Not collected as account/profile identity | No user account or personal contact fields; vehicle name/registration are vehicle fields |
| Financial account/payment data | Not collected | Expense amounts are user-entered vehicle costs; no bank, card, payment or credit data |
| Health, messages, contacts, calendar, photos, audio, video | Not collected | No corresponding feature or permission |
| App interactions, search history, diagnostics, crash logs, device IDs | Not collected | No telemetry or diagnostics SDK |
| Other user-generated content | User-generated vehicle records are processed locally | The user enters trip, fuel, service, expense and maintenance descriptions/notes; they remain in the private local database |
| Files and docs | User-selected JSON backup file is read; JSON backup may be written | Android document picker is used only when user initiates backup/restore |
| Data shared to third-party apps | Only on explicit user action | CSV is handed to Android's share chooser; user chooses destination. Do not describe this as automatic/background transmission |

**Important console interpretation:** If RuStore's actual form defines “collected” to include any data entered and stored locally, disclose at least **Other user-generated content** and **Files and docs** as locally processed, with collection limited to app functionality and no developer/server transfer. If the form asks specifically about data leaving the device, select none for app/backend/SDK transmission. Do not claim that records are never processed or collected by the app: they are stored and processed locally.

For any data category marked in the console, accurately answer the follow-up questions about purpose, optional/required status, retention, encryption, and sharing using the actual available choices. Local records are necessary to the core logging features; backup and restore are user-initiated optional features. Do not claim encryption at rest beyond Android app-private storage unless independently verified.

## 2. Permission declaration

The merged release manifest declares only these permissions:

| Android permission | RuStore classification | Purpose / declaration text |
|---|---|---|
| `POST_NOTIFICATIONS` | Sensitive / Dangerous | Optional local maintenance reminders. Requested on Android 13+ when the user creates a maintenance schedule and notification permission is not already granted. Used only to show due/overdue maintenance notifications generated on-device. No notification content is sent to a remote push service. |
| `RECEIVE_BOOT_COMPLETED` | Safe / Normal | Reschedule existing device-local maintenance reminders after device restart or relevant time/time-zone changes. No user data is transmitted. |

No declaration is expected for the Android Storage Access Framework file picker: the app asks the user to select a particular backup file or destination and does not request broad storage access.

Do not declare INTERNET, location, contacts, media, camera, microphone, SMS, phone, exact-alarm, or other permissions: they are not in the inspected app manifest.

## 3. Content rating

**Recommended RuStore age rating: 0+**, based on the current app content and features.

Rationale:
- General-purpose vehicle record and expense utility.
- No violence, frightening content, sexual content, profanity, gambling, drug references, user-generated public content, or social interaction.
- Fuel logging refers to ordinary vehicle fuel and does not promote alcohol or drug use.
- No in-app purchases, paid digital goods, advertisements, or monetisation flow are implemented.

Reassess if future versions introduce content or features that change this profile. RuStore may adjust a rating during moderation.

## 4. Category and app type

- **App type:** Main / non-game.
- **Suggested category:** Auto & Vehicles / Automotive, selecting the closest exact category offered in the RuStore Console.
- **Not a game.** No game content labels should apply.

## 5. Privacy policy publication

- Repository policy draft: [PRIVACY_POLICY.md](../PRIVACY_POLICY.md)
- The policy must be made available at a stable, public HTTPS URL before entering it in RuStore Console.
- The repository file URL is suitable as a temporary public link only while the repository remains public and the file is accessible. Prefer a stable policy page under a developer-controlled domain if one is available.
- Review the Russian-language policy requirement and publish a Russian translation before submission if the app's personal-data processing falls within RuStore's applicable rule. The current English policy alone should not be treated as satisfying that requirement.

## 6. Pre-submission checks

- [ ] Confirm the final RuStore data-category form semantics and make selections consistent with the table above.
- [ ] Declare `POST_NOTIFICATIONS` and its local reminder purpose if RuStore flags it for declaration.
- [ ] Confirm the store's category options and select the closest automotive category.
- [ ] Set age rating to 0+ if the current release content remains unchanged.
- [ ] Publish and link a stable privacy policy; prepare Russian-language policy text where required.
- [ ] Complete all console-required fields and review RuStore's automated permission/data scan.
- [ ] Mandatory store screenshots remain outstanding. Phone/tablet screenshot generation is explicitly excluded by project instruction; do not substitute mockups or promotional images for actual app screenshots.

## 7. Source references

- Android manifest: `app/src/main/AndroidManifest.xml`
- App dependencies and package configuration: `app/build.gradle.kts`
- Local database and user-entered records: `app/src/main/java/com/roadlogbook/app/MainActivity.kt`
- Local reminders: `app/src/main/java/com/roadlogbook/app/MaintenanceReminder.kt`
- User-initiated JSON backup/restore: `app/src/main/java/com/roadlogbook/app/RoadBackup.kt`
- CSV export: `app/src/main/java/com/roadlogbook/app/CsvExport.kt`
