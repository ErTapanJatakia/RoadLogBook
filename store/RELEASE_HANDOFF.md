# RoadLogBook V1 — Release Handoff

**Status date:** 9 December 2026  
**Package:** `com.roadlogbook.app`  
**Version:** 1.0.0 (versionCode 1)  
**Branch:** `main`

## Engineering closure

The V1 engineering and signed-artifact work is complete for the current release scope. This handoff closes active app implementation and transfers the remaining work to the RuStore publication process.

- Logo source is retained at `branding/RoadLogBook_Logo.png` and integrated into app resources and launcher icon.
- Logo integration PR #1 merged: https://github.com/ErTapanJatakia/RoadLogBook/pull/1
- Privacy and listing documentation PR #2 merged: https://github.com/ErTapanJatakia/RoadLogBook/pull/2
- RuStore declarations worksheet PR #3 merged: https://github.com/ErTapanJatakia/RoadLogBook/pull/3
- Russian privacy policy PR #4 merged: https://github.com/ErTapanJatakia/RoadLogBook/pull/4
- Signed release build workflow: https://github.com/ErTapanJatakia/RoadLogBook/actions/runs/48215801855

## Release artifact identity

- APK: `RoadLogBook-v1.0.0-signed.apk`
- APK SHA-256: `e7c9c2e78bd7b5ece9bbda644c870fbe377aa177054be550045e3e521ec3bcb7`
- Release signing certificate SHA-256: `7b3f6a56de235ec556772235dc8e31de2b5e100458245f228e4c5bb9a003c164`
- Artifact ID: `16241199949`
- CI verified release signature, certificate, ZIP alignment, package/version/SDK metadata and artifact checksums.

The artifact is signed and verified. No further APK rebuild is required for the documentation-only policy/listing updates.

## Public policy URLs

- English: https://github.com/ErTapanJatakia/RoadLogBook/blob/main/PRIVACY_POLICY.md
- Russian: https://github.com/ErTapanJatakia/RoadLogBook/blob/main/PRIVACY_POLICY_RU.md

These URLs are public GitHub document URLs and depend on the repository remaining public and accessible. Review both texts for legal accuracy before relying on them as final legal terms.

## Remaining RuStore publication actions

These actions require the developer's RuStore Console account and cannot be represented as completed by repository commits:

1. Confirm the final public privacy-policy URL(s) in the console.
2. Enter data-safety declarations using `store/RUSTORE_DECLARATIONS.md`, following the live form's definitions for locally processed data versus off-device transmission.
3. Declare the `POST_NOTIFICATIONS` permission if the console flags it; describe optional, on-device maintenance reminders. `RECEIVE_BOOT_COMPLETED` is used to reschedule local reminders after restart.
4. Enter the bilingual listing from `store/RUSTORE_LISTING.md`; confirm category, age rating and available tags in the live console.
5. Supply the mandatory actual app screenshots.
6. Upload the signed APK and submit it for RuStore moderation.

**Screenshot status:** Screenshot generation and physical phone/tablet acceptance work are intentionally excluded by project instruction. No screenshot assets are claimed to exist. If RuStore requires screenshots at submission, publication remains blocked until genuine screenshots are supplied through a separately authorised process.

**Submission status:** No RuStore upload, moderation submission, approval or publication is claimed in this handoff.

## Engineering disposition

V1 engineering is closed for the current scope. Do not reopen implementation work merely to complete console-only publication tasks. Reopen only for a confirmed defect, a RuStore rejection requiring a code change, or an explicitly approved feature change.
