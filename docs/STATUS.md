## December 29, 2026 | Publisher verification

The TinkerCobble release check tracks CinderDiem 0.3.87 build 203. Both calendar editions passed the signed Android 9 emulator upgrade and launch checks. No physical-device acceptance is claimed. Use the official feeds for version availability. Preserve per-release privacy review and never publish private records.

## CinderDiem7 1.0.12 | Build 13

- **Changes** — From c9896ce. Android can send Google and Outlook add-event templates, text shares, calendar files, webcal subscriptions and native event requests to the app. CalendarInput and CalendarLinks route these through existing review screens. Keep regular drafts separate. No automatic event creation.
- **Use** — Open a supported link, share its URL or use Add → More → Paste calendar link. Browsers and default apps may handle unverified third-party domains directly. Verify the title, destination and local time. Only same-day timed entries or all-day ranges are supported. Existing event IDs and private meeting pages do not carry an event template.
- **Verification** — 233 unit tests and eight Android tests passed, including template parsing, intent routing, shared text, native event insertion review, draft preservation, navigation and PDF imports. The source tag is a build input. Check the signed catalog for distribution. No schema migration. Use a higher build and the same signer for corrections.

## December 28, 2026 | Publisher verification

The TinkerCobble release check tracks CinderDiem 0.3.86 build 202. Both calendar editions passed the signed Android 9 emulator upgrade and launch checks. No physical-device acceptance is claimed. Use the official feeds for version availability. Preserve per-release privacy review and never publish private records.

## CinderDiem7 1.0.11 | Build 12

- **Changes** — From 890981e. The PDF schedule review keeps Check all, Clear all, the destination and the action in reach. Bulk selection includes suggested years and times. Verify the printed dates before saving. Invalid or processed rows stay excluded.
- **Merge** — Off by default. Scope to the destination, normalized name, date and matching start when both rows are timed. Review distinct note additions before writing. Preserve prior notes, timing and location. Recheck the preview after a calendar change. Keep ambiguous, recurring and unsafe records untouched.
- **Verification** — 227 unit tests and six Android tests passed, including a synthetic PDF, changing a record during confirmation and reading back the merged event. The source tag is a build input. Check the signed catalog for distribution. No schema migration. Use a higher build and the same signer for corrections.

## December 28, 2026 | Publisher verification

The TinkerCobble release check tracks CinderDiem 0.3.85 build 201. Both calendar editions passed the signed Android 9 emulator upgrade and launch checks. No physical-device acceptance is claimed. Use the official feeds for version availability. Preserve per-release privacy review and never publish private records.

## Android 9 release verification

The initial optimized candidate failed verification at launch on Android 9. Keep the generated main activity file out of R8 optimizations on the Android 7 edition. The rejected candidate was never published. Verify installation and launch of the signed replacement before promotion.

## CinderDiem7 1.0.10 | Build 11

- **Changes** — From 4bdb5f0. New event puts the title, destination and dates first and keeps Review visible. PDF and Photo are available directly. More contains ICS and templates. Use Details for calendar sync failures.
- **PDF** — Choose a document in the system picker. Review the proposed events and open the original page to verify them. Inferred years and suggested end times require individual review. Printed lists work best. Check grids, multi-column layouts and ranges manually. Up to 32 pages and 25 MB. No cloud recognition.
- **Verification** — 223 local unit tests passed. Android test coverage includes a generated two-page document with a scanned page and duplicate date, malformed input, opt-in selection, the compact notice, navigation, saving and duplicate handling. The source tag is a build input. Check the signed catalog for actual distribution. No database migration. Roll back by building a corrected higher version with the original signing identity.

## CinderDiem7 1.0.9 build 10 | Direct updates

The Android 7.1 edition checks its signed CinderCat Apps release list. A compatible release must belong to the tablet package and use the approved signing certificate and matching versioned GitHub release. Android 7.1 requires confirmation for every install. On Android 12 or later, automatic installation also needs Android authorization. Earlier versions need one in-place upgrade. Calendar accounts and offline behavior are unchanged.

## Wall Calendar week start — CinderDiem7 1.0.8

The separate Wall Calendar preference sets the first column in Month and Week. It can follow the app-wide week setting, use a fixed weekday, or follow Today. It is local to the device and does not change calendar data.

## Version 0.3.62 / code178

Month view has a calendar picker, calendar-color highlights for all-day events, and week rows that grow to fit all visible events. A 24-event test verifies the last item remains reachable on a narrow screen.

## Version 0.3.60 / code176

Startup restores the last saved calendar view before checking connected providers. Flyer review keeps its original image in view and opens Calendar on save. Also included are folded CalDAV line handling, current-month agenda navigation and event detail improvements.

## Version 0.3.52 / code168

Compact Settings with full-row clickable summaries, source-specific setup and missing-calendar recovery. Calendar visibility and advanced options are separated. Existing provider identities, data and authorization safeguards remain intact. 200 unit tests, release/lint, four navigation tests on Android 9 and Android 16, and signed device UI acceptance passed. Pixel installation remains unverified.

# Public HAM status — 2026-11-27


## Version 0.3.51 / code167

Unifies photo and screenshot import under Import from image. Reviewed events use the selected calendar provider; original-image storage in Home Assistant is optional. Locale-aware time editing retains AM/PM in US locale. Explicit expiration labels are recognized, ambiguous times require review, and resolved missing-time warnings clear. Uncertain saves retain a protected draft until reviewed before retry.

200 unit tests, debug/release builds and lint, focused Android 9/16 provider/UI tests and signed Note8 in-place acceptance passed. Pixel installation and real optional HA attachment acceptance remain unverified. No new permission, telemetry or network destination. Only generic source and synthetic fixtures are included. This source accompanies the owner-approved code167 publication.

## Local code166 source audit — publication pending

This isolated public-source branch adds opt-in Keep until Done to the existing local reminder scheduler. Ordinary reminders remain generic. The opt-in snapshot is encrypted in the app's Android Keystore-backed local store, while the lock-screen preview remains generic. Synthetic unit and Android instrumentation tests cover long event text, all-day and recurring occurrences, notification actions, permission denial, and reboot rescheduling. The same signed code166 APK passed in-place Note8 and Pixel 8 installation with matching hashes and preserved first-install times; both opened HAM and the Pinned Reminders screen. The Note8 used one disposable synthetic Android event to verify a real alert and Done cleanup. The public source, website download and update feed remain at code146 until source publication, CI, and remaining release gates pass.

## Local code164 source audit — not published

The isolated public audit worktree now includes the reviewed code164/0.3.48 application correction for page Back and read-only existing Android event discovery. Its clean unsigned APK SHA-256 matches the private clean build exactly (`44B4718FD5BA059104B7E502EB350F7DB205AED322901490A5DA6439094E9499`). JVM tests, release lint/build, source privacy and Gitleaks current/history passed. The same privately signed code164 APK installed Note8 first and Pixel second in place; both launched. This local source branch cannot be pushed or run in public CI because the connected GitHub account has read-only access to `TinkerCobble/HAM`. Disposable real-provider write acceptance and persistent private-service acceptance remain open. Public website/feed remains code146; no artifact or source was published.

## Local code160 source audit — not published

This isolated worktree stages canonical 0.3.44/code160 application and synthetic-test source as reviewed files from the private development tree. It contains no private Git history, signing material, personal calendar records or device captures. The public download and update feed remain code146. Local 193 JVM tests, release lint/build, source privacy and Gitleaks scans pass. The unsigned release APK SHA-256 matches the private code160 source build exactly. The signed code160 APK is installed privately on Note8 and Pixel, where the current-date month screen was checked. Disposable real-provider write acceptance, private sync startup acceptance, public CI and exact signed artifact/source/site/feed publication remain open. This audit branch is local and is not a public release.

An attempted push of this audit branch was rejected with HTTP 403 because local Git authenticated with the wrong account. No public branch or CI run exists. The local commit and verified private recovery bundle remain available for a later authorized push.

## 2026-11-03 code146 public release

HAM 0.3.30/code146 is the current public download and canonical update feed. The signed APK was installed in place Note8 first, then Pixel and tablet; hashes, signer, package and first-install dates matched. Public source snapshot `5e514bc` passed GitHub privacy CI and exact unsigned build parity. Public APK/source downloads and feed were read back successfully. Broader provider acceptance and full project completion remain open; Android can require install approval.

**2026-11-03 code146 source candidate:** This separate public tree carries canonical 0.3.30/code146 application source without private Git history or signing material. It adds calendar setup and week-start controls, offline queuing and diagnostics, and a read-only check for uncertain Home Assistant changes. A clean source build matched the clean private unsigned APK byte for byte; 169 JVM tests, release build/lint and current-file privacy scans passed. The exact signed APK was installed in place on the Note8 first, then Pixel and tablet with package/signer/first-install continuity and APK hash read-back. Public APK/source/website/feed publication remains pending at this checkpoint. Broader provider and feature acceptance remain open.

Code131 physical Pixel update (later 2026-10-29): HAM background worker initiated the live code131 update on unmetered Wi-Fi. Pixel owner completed Play Protect Scan app and Install app prompts. Exact pulled code131 APK hash/signer and original first-install time matched Note8/staging/live, HAM process ran, and no bounded fresh HAM fatal marker was found. This verifies automatic detection/download and HAM-initiated approval-based installation, not no-tap Pixel installation. The Android 16 release-signed emulator separately passed a no-prompt code129-to-code130 update. Full feature matrix remains open.

Code131 public release (later 2026-10-29): Note8-accepted signed APK/source are anonymously live with exact staged/R2/live hashes; public source `a37cb02` passed build/CI/privacy and private/public unsigned application-member parity except generated VCS metadata. Website content `2e8216c` and feed-last `d0224d2` deployed with live code131 URL/hash/no-cache read-back. Pixel code130 remains backgrounded awaiting its natural update; physical unattended acceptance and full feature matrix are open.

Code131 foreground safety correction: the audited source now keeps updater foreground visibility in process memory, avoiding code130's one-hour expiry that could interrupt a calendar left open for hours. This changes no endpoint, provider data or permission. The exact signed 0.3.15/code131 APK passed private build/160 JVM tests/lint/privacy and Note8-first same-package/signer in-place update with matching pulled hash, original first-install time, Home Assistant connected state and old `.dev` intact. Complete this public tree's build/parity/CI, exact artifact and website gates before replacing live code130. Pixel code130-to-code131 unattended update is the remaining physical gate.

Code130 conditional self-update runtime: a release-signed Android 16 synthetic emulator installed exact live code130 from code129 using HAM's background worker without an approval screen; hash/signer, first-install retention and relaunch passed. The Pixel installed exact code130 in place with its original first-install time, but system Package Installer UI was present while HAM was foreground, so unattended physical installation is not accepted. Pixel background usage was enabled by the owner. Repeat physical automatic-install acceptance on the next substantive higher-version release; do not downgrade or clear data to force a rerun.

Code130 automatic-update source: the audited standalone public tree now contains canonical 0.3.14/code130 source. Android 12+ may use a background, unmetered, checksum/package/signer-verified self-update session when the owner has allowed installs from HAM; Android can still require approval. Settings has an opt-out, and failed/no-action requests fall back to the normal foreground installer. Note8 accepted the exact signed code130 APK as an in-place update over private code129 with its original first-install time, matching pulled APK hash and intact old `.dev` package. Physical Pixel code129-to-code130 automatic installation remains the decisive runtime gate; no claim of silent installation is made from source or tests alone. Older status entries are historical.

Code127 event-entry source candidate: the separate public tree now contains the generic Quick Add and screenshot-review redesign corresponding to canonical 0.3.11/code127, without private history or device content. It adds readable date/time pickers, shorthand time parsing, explicit suggested durations, optional location, better OCR venue filtering, encrypted unfinished Quick Add state, and opt-in Android Geocoder lookup; it removes the prior direct Nominatim client. The exact signed code127 APK passed Note8 in-place update, unchanged first-install time, signer/hash read-back, a synthetic OCR review without an event save, and Home Assistant Connected UI after restart. Public build/tests/privacy and publication checks must complete before this source is called released. The canonical update feed is not yet live.

Physical Pixel 8 startup acceptance: the installed public code124 APK reproduced the same Calendar Provider permission crash observed on Android 16 emulator. Signed code125/0.3.9 passed same-package/signer/higher-code preflight and installed in place without uninstall or data clear. Its first-install time remained unchanged; device-pulled APK SHA-256 `8FA775776360CE195CA232EECC41A2C5C84D50F35E7DF4253DCFEFFBC610467E` matched Note8/staged/live. HAM stayed foreground on launch and after force-stop/relaunch with no new crash. The Pixel shows first-run account/calendar choices and has no connected source yet; provider access is still unaccepted. The earlier Pixel-pending note below is historical.

Canonical 0.3.9/code125 is the current public production download. The signed APK fixes a reproduced Android 16 first-launch Calendar Provider permission crash, and passed clean emulator no-permission/grant/revocation checks plus Note8 in-place update with preserved first-install time, HA Connected state and old `.dev` package. Separate public source commit `ca56ce4` passed clean build/tests/lint, source privacy/Gitleaks and GitHub CI. Website commit `bcc8474`, Pages preview `08214372`, served the anonymous exact APK at `https://tinkercobble.com/downloads/ham/ham-0.3.9-code125.apk`, SHA-256 `8FA775776360CE195CA232EECC41A2C5C84D50F35E7DF4253DCFEFFBC610467E`. Matching source ZIP SHA-256 `AD8B46D66F631C217A2E35F9A833C8C67804930C2DE2A726D941ACA09B402BC6`. Real Pixel 8 device acceptance remains open because wireless ADB has not connected; old code124/121/DEV routes remain available. Candidate and code124 notes below are historical.

Canonical 0.3.9/code125 source candidate fixes an Android 16 first-launch crash: the foreground Calendar Provider observer now registers only after calendar permission is granted and Android calendars are enabled, with a safe permission-revocation race path. The exact public code124 APK crashed on a clean Pixel 8 Android 16 emulator before permission; signed code125 stayed open without permission, after grant, and after revocation/restart. Existing foreground refresh instrumentation passed. Signed code125 SHA-256 `8FA775776360CE195CA232EECC41A2C5C84D50F35E7DF4253DCFEFFBC610467E` installed in place on Note8 with retained first-install time, old `.dev` and Home Assistant Connected state. This code125 source snapshot is prepared separately from private Git history. The code124 public website remains live until exact code125 source/archive/artifact/site checks and deployment complete; real Pixel 8 acceptance is still open.

Canonical 0.3.8/code124 public distribution is live. Separate public source commit `a3958f9` passed clean build, 156 JVM tests, lint, source privacy, Gitleaks current/history and GitHub privacy CI. The exact audited source ZIP SHA-256 is `F911124ACC6D096D3C0C5BB80F2F69C70ED10CA635F7154BC90AD274DCA7EEC9`. The signed APK SHA-256 `00BA5D75CD4DB0FCEE4C37155910C5FC0D0451793078CF9F686EC289D8975276` matched the Note8 candidate and anonymous live `https://tinkercobble.com/downloads/ham/ham-0.3.8-code124.apk`; its downloaded package/version/signer were verified. Website commit `a97b35f` deployed through Pages preview `86cba304`. Old code121/DEV routes remain. Pixel 8 installation, canonical update feed and full feature acceptance remain open. The candidate note below is historical pre-promotion status.

## Canonical 0.3.8/code124 source candidate

This separate public repository stages the standalone canonical `com.tinkercobble.ham` source for the owner-approved 0.3.8/code124 website release. It contains no private development Git history or signing material. The private Note8-installed signed APK has SHA-256 `00BA5D75CD4DB0FCEE4C37155910C5FC0D0451793078CF9F686EC289D8975276`. A clean public-source unsigned release build passed; every APK ZIP member matched the private unsigned candidate except build-generated `META-INF/version-control-info.textproto`. Public-source privacy and Gitleaks current/history checks passed locally. Exact source-archive and live website checks remain before distribution is complete.

Note8 synthetic iCloud acceptance covered timed location and description edits plus one stale-version conflict without overwriting the newer provider record. Other providers, recurrence, widgets, and wider feature acceptance remain ongoing work. The old `.dev` package and its separate data remain for migration compatibility. The historical DEV status below is retained as history; it does not describe this canonical source snapshot.

The public app/source baseline remains experimental HAM DEV 0.1.12-dev, versionCode 13, package `com.tinkercobble.ham.dev`; Stable is unpublished. No APK, update feed, app version, or phone installation changed in the privacy repair.

Public source commit `1a02fc1426c57de1592018650425f416bdd8ccfd` repaired the privacy workflow's broken Gitleaks installation using the official v8.30.1 Linux release archive and pinned SHA-256. It split history scanning, source checks, and exact published-artifact checks into independent fail-closed jobs. Commit `8ad4c67b237a327c6b9d796e7b09f85a2881cab7` then made checksum-file paths derive from the pinned release URLs for future versions. [GitHub Actions run 39513781309](https://github.com/TinkerCobble/HAM/actions/runs/39513781309) completed on that commit with all three jobs and every required step successful.

The sanitized audit of eight reachable public commits, six public demo screenshots, four publicly downloadable DEV APK/source pairs, current HAM website files, and source data flows is in [PRIVACY_AUDIT_20261020.md](PRIVACY_AUDIT_20261020.md). No secret or personal-data exposure was identified in the inspected material. The privacy page's Maps handoff and encryption wording was corrected in the separate website source at `1bce9aa968b2f5f577803cc4ae88b1329d7fff72`, deployed to the existing Pages project and verified at the canonical domain. The current byte-verified APK remains code 13; the next app release still follows Note8 acceptance, then Pixel 8 OTA, with no automatic installation.

The workflow is a regression gate, not a guarantee that static or binary scans can identify every personal detail. Isolated synthetic tests verified positive detection. Actual owner-device network traffic, private server storage, and unreachable Git objects were outside this audit. Before future publication, review the exact candidate APK and staged website files as described in [PRIVACY_RELEASE_CHECKLIST.md](PRIVACY_RELEASE_CHECKLIST.md).

## Live artifact verification

The independent publisher check tracks the current CinderDiem 0.3.84 download, corresponding source package and updater. This pin describes the TinkerCobble website, independent of the app variant in this checkout.

## Publication privacy checks

Release maintainers must review public identity, history, screenshots, app data flows, documents, release notes and final packages before each publication. Run the source checks, the secret scanner and the publisher artifact review. The history scan also covers annotated tags and commit messages. Keep operational details in the private publishing workspace. This change does not alter Android behavior.

## CinderDiem7 1.0.9 build 10 | Direct updates

The Android 7.1 edition checks its signed CinderCat Apps release list. A compatible release must belong to the tablet package and use the approved signing certificate and matching versioned GitHub release. Android 7.1 requires confirmation for every install. On Android 12 or later, automatic installation also needs Android authorization. Earlier versions need one in-place upgrade. Calendar accounts and offline behavior are unchanged.

## Wall Calendar week start — CinderDiem7 1.0.8

The separate Wall Calendar preference sets the first column in Month and Week. It can follow the app-wide week setting, use a fixed weekday, or follow Today. It is local to the device and does not change calendar data.

## Version 0.3.62 / code178

Month view has a calendar picker, calendar-color highlights for all-day events, and week rows that grow to fit all visible events. A 24-event test verifies the last item remains reachable on a narrow screen.

## Version 0.3.60 / code176

Startup restores the last saved calendar view before checking connected providers. Flyer review keeps its original image in view and opens Calendar on save. Also included are folded CalDAV line handling, current-month agenda navigation and event detail improvements.

## Version 0.3.52 / code168

Compact Settings with full-row clickable summaries, source-specific setup and missing-calendar recovery. Calendar visibility and advanced options are separated. Existing provider identities, data and authorization safeguards remain intact. 200 unit tests, release/lint, four navigation tests on Android 9 and Android 16, and signed device UI acceptance passed. Pixel installation remains unverified.

# Public HAM status — 2026-11-27


## Version 0.3.51 / code167

Unifies photo and screenshot import under Import from image. Reviewed events use the selected calendar provider; original-image storage in Home Assistant is optional. Locale-aware time editing retains AM/PM in US locale. Explicit expiration labels are recognized, ambiguous times require review, and resolved missing-time warnings clear. Uncertain saves retain a protected draft until reviewed before retry.

200 unit tests, debug/release builds and lint, focused Android 9/16 provider/UI tests and signed Note8 in-place acceptance passed. Pixel installation and real optional HA attachment acceptance remain unverified. No new permission, telemetry or network destination. Only generic source and synthetic fixtures are included. This source accompanies the owner-approved code167 publication.

## Local code166 source audit — publication pending

This isolated public-source branch adds opt-in Keep until Done to the existing local reminder scheduler. Ordinary reminders remain generic. The opt-in snapshot is encrypted in the app's Android Keystore-backed local store, while the lock-screen preview remains generic. Synthetic unit and Android instrumentation tests cover long event text, all-day and recurring occurrences, notification actions, permission denial, and reboot rescheduling. The same signed code166 APK passed in-place Note8 and Pixel 8 installation with matching hashes and preserved first-install times; both opened HAM and the Pinned Reminders screen. The Note8 used one disposable synthetic Android event to verify a real alert and Done cleanup. The public source, website download and update feed remain at code146 until source publication, CI, and remaining release gates pass.

## Local code164 source audit — not published

The isolated public audit worktree now includes the reviewed code164/0.3.48 application correction for page Back and read-only existing Android event discovery. Its clean unsigned APK SHA-256 matches the private clean build exactly (`44B4718FD5BA059104B7E502EB350F7DB205AED322901490A5DA6439094E9499`). JVM tests, release lint/build, source privacy and Gitleaks current/history passed. The same privately signed code164 APK installed Note8 first and Pixel second in place; both launched. This local source branch cannot be pushed or run in public CI because the connected GitHub account has read-only access to `TinkerCobble/HAM`. Disposable real-provider write acceptance and persistent private-service acceptance remain open. Public website/feed remains code146; no artifact or source was published.

## Local code160 source audit — not published

This isolated worktree stages canonical 0.3.44/code160 application and synthetic-test source as reviewed files from the private development tree. It contains no private Git history, signing material, personal calendar records or device captures. The public download and update feed remain code146. Local 193 JVM tests, release lint/build, source privacy and Gitleaks scans pass. The unsigned release APK SHA-256 matches the private code160 source build exactly. The signed code160 APK is installed privately on Note8 and Pixel, where the current-date month screen was checked. Disposable real-provider write acceptance, private sync startup acceptance, public CI and exact signed artifact/source/site/feed publication remain open. This audit branch is local and is not a public release.

An attempted push of this audit branch was rejected with HTTP 403 because local Git authenticated with the wrong account. No public branch or CI run exists. The local commit and verified private recovery bundle remain available for a later authorized push.

## 2026-11-03 code146 public release

HAM 0.3.30/code146 is the current public download and canonical update feed. The signed APK was installed in place Note8 first, then Pixel and tablet; hashes, signer, package and first-install dates matched. Public source snapshot `5e514bc` passed GitHub privacy CI and exact unsigned build parity. Public APK/source downloads and feed were read back successfully. Broader provider acceptance and full project completion remain open; Android can require install approval.

**2026-11-03 code146 source candidate:** This separate public tree carries canonical 0.3.30/code146 application source without private Git history or signing material. It adds calendar setup and week-start controls, offline queuing and diagnostics, and a read-only check for uncertain Home Assistant changes. A clean source build matched the clean private unsigned APK byte for byte; 169 JVM tests, release build/lint and current-file privacy scans passed. The exact signed APK was installed in place on the Note8 first, then Pixel and tablet with package/signer/first-install continuity and APK hash read-back. Public APK/source/website/feed publication remains pending at this checkpoint. Broader provider and feature acceptance remain open.

Code131 physical Pixel update (later 2026-10-29): HAM background worker initiated the live code131 update on unmetered Wi-Fi. Pixel owner completed Play Protect Scan app and Install app prompts. Exact pulled code131 APK hash/signer and original first-install time matched Note8/staging/live, HAM process ran, and no bounded fresh HAM fatal marker was found. This verifies automatic detection/download and HAM-initiated approval-based installation, not no-tap Pixel installation. The Android 16 release-signed emulator separately passed a no-prompt code129-to-code130 update. Full feature matrix remains open.

Code131 public release (later 2026-10-29): Note8-accepted signed APK/source are anonymously live with exact staged/R2/live hashes; public source `a37cb02` passed build/CI/privacy and private/public unsigned application-member parity except generated VCS metadata. Website content `2e8216c` and feed-last `d0224d2` deployed with live code131 URL/hash/no-cache read-back. Pixel code130 remains backgrounded awaiting its natural update; physical unattended acceptance and full feature matrix are open.

Code131 foreground safety correction: the audited source now keeps updater foreground visibility in process memory, avoiding code130's one-hour expiry that could interrupt a calendar left open for hours. This changes no endpoint, provider data or permission. The exact signed 0.3.15/code131 APK passed private build/160 JVM tests/lint/privacy and Note8-first same-package/signer in-place update with matching pulled hash, original first-install time, Home Assistant connected state and old `.dev` intact. Complete this public tree's build/parity/CI, exact artifact and website gates before replacing live code130. Pixel code130-to-code131 unattended update is the remaining physical gate.

Code130 conditional self-update runtime: a release-signed Android 16 synthetic emulator installed exact live code130 from code129 using HAM's background worker without an approval screen; hash/signer, first-install retention and relaunch passed. The Pixel installed exact code130 in place with its original first-install time, but system Package Installer UI was present while HAM was foreground, so unattended physical installation is not accepted. Pixel background usage was enabled by the owner. Repeat physical automatic-install acceptance on the next substantive higher-version release; do not downgrade or clear data to force a rerun.

Code130 automatic-update source: the audited standalone public tree now contains canonical 0.3.14/code130 source. Android 12+ may use a background, unmetered, checksum/package/signer-verified self-update session when the owner has allowed installs from HAM; Android can still require approval. Settings has an opt-out, and failed/no-action requests fall back to the normal foreground installer. Note8 accepted the exact signed code130 APK as an in-place update over private code129 with its original first-install time, matching pulled APK hash and intact old `.dev` package. Physical Pixel code129-to-code130 automatic installation remains the decisive runtime gate; no claim of silent installation is made from source or tests alone. Older status entries are historical.

Code127 event-entry source candidate: the separate public tree now contains the generic Quick Add and screenshot-review redesign corresponding to canonical 0.3.11/code127, without private history or device content. It adds readable date/time pickers, shorthand time parsing, explicit suggested durations, optional location, better OCR venue filtering, encrypted unfinished Quick Add state, and opt-in Android Geocoder lookup; it removes the prior direct Nominatim client. The exact signed code127 APK passed Note8 in-place update, unchanged first-install time, signer/hash read-back, a synthetic OCR review without an event save, and Home Assistant Connected UI after restart. Public build/tests/privacy and publication checks must complete before this source is called released. The canonical update feed is not yet live.

Physical Pixel 8 startup acceptance: the installed public code124 APK reproduced the same Calendar Provider permission crash observed on Android 16 emulator. Signed code125/0.3.9 passed same-package/signer/higher-code preflight and installed in place without uninstall or data clear. Its first-install time remained unchanged; device-pulled APK SHA-256 `8FA775776360CE195CA232EECC41A2C5C84D50F35E7DF4253DCFEFFBC610467E` matched Note8/staged/live. HAM stayed foreground on launch and after force-stop/relaunch with no new crash. The Pixel shows first-run account/calendar choices and has no connected source yet; provider access is still unaccepted. The earlier Pixel-pending note below is historical.

Canonical 0.3.9/code125 is the current public production download. The signed APK fixes a reproduced Android 16 first-launch Calendar Provider permission crash, and passed clean emulator no-permission/grant/revocation checks plus Note8 in-place update with preserved first-install time, HA Connected state and old `.dev` package. Separate public source commit `ca56ce4` passed clean build/tests/lint, source privacy/Gitleaks and GitHub CI. Website commit `bcc8474`, Pages preview `08214372`, served the anonymous exact APK at `https://tinkercobble.com/downloads/ham/ham-0.3.9-code125.apk`, SHA-256 `8FA775776360CE195CA232EECC41A2C5C84D50F35E7DF4253DCFEFFBC610467E`. Matching source ZIP SHA-256 `AD8B46D66F631C217A2E35F9A833C8C67804930C2DE2A726D941ACA09B402BC6`. Real Pixel 8 device acceptance remains open because wireless ADB has not connected; old code124/121/DEV routes remain available. Candidate and code124 notes below are historical.

Canonical 0.3.9/code125 source candidate fixes an Android 16 first-launch crash: the foreground Calendar Provider observer now registers only after calendar permission is granted and Android calendars are enabled, with a safe permission-revocation race path. The exact public code124 APK crashed on a clean Pixel 8 Android 16 emulator before permission; signed code125 stayed open without permission, after grant, and after revocation/restart. Existing foreground refresh instrumentation passed. Signed code125 SHA-256 `8FA775776360CE195CA232EECC41A2C5C84D50F35E7DF4253DCFEFFBC610467E` installed in place on Note8 with retained first-install time, old `.dev` and Home Assistant Connected state. This code125 source snapshot is prepared separately from private Git history. The code124 public website remains live until exact code125 source/archive/artifact/site checks and deployment complete; real Pixel 8 acceptance is still open.

Canonical 0.3.8/code124 public distribution is live. Separate public source commit `a3958f9` passed clean build, 156 JVM tests, lint, source privacy, Gitleaks current/history and GitHub privacy CI. The exact audited source ZIP SHA-256 is `F911124ACC6D096D3C0C5BB80F2F69C70ED10CA635F7154BC90AD274DCA7EEC9`. The signed APK SHA-256 `00BA5D75CD4DB0FCEE4C37155910C5FC0D0451793078CF9F686EC289D8975276` matched the Note8 candidate and anonymous live `https://tinkercobble.com/downloads/ham/ham-0.3.8-code124.apk`; its downloaded package/version/signer were verified. Website commit `a97b35f` deployed through Pages preview `86cba304`. Old code121/DEV routes remain. Pixel 8 installation, canonical update feed and full feature acceptance remain open. The candidate note below is historical pre-promotion status.

## Canonical 0.3.8/code124 source candidate

This separate public repository stages the standalone canonical `com.tinkercobble.ham` source for the owner-approved 0.3.8/code124 website release. It contains no private development Git history or signing material. The private Note8-installed signed APK has SHA-256 `00BA5D75CD4DB0FCEE4C37155910C5FC0D0451793078CF9F686EC289D8975276`. A clean public-source unsigned release build passed; every APK ZIP member matched the private unsigned candidate except build-generated `META-INF/version-control-info.textproto`. Public-source privacy and Gitleaks current/history checks passed locally. Exact source-archive and live website checks remain before distribution is complete.

Note8 synthetic iCloud acceptance covered timed location and description edits plus one stale-version conflict without overwriting the newer provider record. Other providers, recurrence, widgets, and wider feature acceptance remain ongoing work. The old `.dev` package and its separate data remain for migration compatibility. The historical DEV status below is retained as history; it does not describe this canonical source snapshot.

The public app/source baseline remains experimental HAM DEV 0.1.12-dev, versionCode 13, package `com.tinkercobble.ham.dev`; Stable is unpublished. No APK, update feed, app version, or phone installation changed in the privacy repair.

Public source commit `1a02fc1426c57de1592018650425f416bdd8ccfd` repaired the privacy workflow's broken Gitleaks installation using the official v8.30.1 Linux release archive and pinned SHA-256. It split history scanning, source checks, and exact published-artifact checks into independent fail-closed jobs. Commit `8ad4c67b237a327c6b9d796e7b09f85a2881cab7` then made checksum-file paths derive from the pinned release URLs for future versions. [GitHub Actions run 39513781309](https://github.com/TinkerCobble/HAM/actions/runs/39513781309) completed on that commit with all three jobs and every required step successful.

The sanitized audit of eight reachable public commits, six public demo screenshots, four publicly downloadable DEV APK/source pairs, current HAM website files, and source data flows is in [PRIVACY_AUDIT_20261020.md](PRIVACY_AUDIT_20261020.md). No secret or personal-data exposure was identified in the inspected material. The privacy page's Maps handoff and encryption wording was corrected in the separate website source at `1bce9aa968b2f5f577803cc4ae88b1329d7fff72`, deployed to the existing Pages project and verified at the canonical domain. The current byte-verified APK remains code 13; the next app release still follows Note8 acceptance, then Pixel 8 OTA, with no automatic installation.

The workflow is a regression gate, not a guarantee that static or binary scans can identify every personal detail. Isolated synthetic tests verified positive detection. Actual owner-device network traffic, private server storage, and unreachable Git objects were outside this audit. Before future publication, review the exact candidate APK and staged website files as described in [PRIVACY_RELEASE_CHECKLIST.md](PRIVACY_RELEASE_CHECKLIST.md).
