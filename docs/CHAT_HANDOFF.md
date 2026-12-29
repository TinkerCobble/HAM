## December 29, 2026 | Publisher verification

The TinkerCobble release check tracks CinderDiem 0.3.87 build 203. Both calendar editions passed the signed Android 9 emulator upgrade and launch checks. No physical-device acceptance is claimed. Use the official feeds for version availability. Preserve per-release privacy review and never publish private records.

## CinderDiem 0.3.87 | Build 203

- **Changes** — From 3ebffe1. Android can send Google and Outlook add-event templates, text shares, calendar files, webcal subscriptions and native event requests to the app. CalendarInput and CalendarLinks route these through existing review screens. Keep regular drafts separate. No automatic event creation.
- **Use** — Open a supported link, share its URL or use Add → More → Paste calendar link. Browsers and default apps may handle unverified third-party domains directly. Verify the title, destination and local time. Only same-day timed entries or all-day ranges are supported. Existing event IDs and private meeting pages do not carry an event template.
- **Verification** — 238 unit tests and eight Android tests passed, including template parsing, intent routing, shared text, native event insertion review, draft preservation, navigation and PDF imports. The source tag is a build input. Check the signed catalog for distribution. No schema migration. Use a higher build and the same signer for corrections.

## December 28, 2026 | Publisher verification

The TinkerCobble release check tracks CinderDiem 0.3.86 build 202. Both calendar editions passed the signed Android 9 emulator upgrade and launch checks. No physical-device acceptance is claimed. Use the official feeds for version availability. Preserve per-release privacy review and never publish private records.

## CinderDiem 0.3.86 | Build 202

- **Changes** — From 68e4712. The PDF schedule review keeps Check all, Clear all, the destination and the action in reach. Bulk selection includes suggested years and times. Verify the printed dates before saving. Invalid or processed rows stay excluded.
- **Merge** — Off by default. Scope to the destination, normalized name, date and matching start when both rows are timed. Review distinct note additions before writing. Preserve prior notes, timing and location. Recheck the preview after a calendar change. Keep ambiguous, recurring and unsafe records untouched.
- **Verification** — 232 unit tests and six Android tests passed, including a synthetic PDF, changing a record during confirmation and reading back the merged event. The source tag is a build input. Check the signed catalog for distribution. No schema migration. Use a higher build and the same signer for corrections.

## December 28, 2026 | Publisher verification

The TinkerCobble release check tracks CinderDiem 0.3.85 build 201. Both calendar editions passed the signed Android 9 emulator upgrade and launch checks. No physical-device acceptance is claimed. Use the official feeds for version availability. Preserve per-release privacy review and never publish private records.

## CinderDiem 0.3.85 | Build 201

- **Changes** — From 91f9562. New event puts the title, destination and dates first and keeps Review visible. PDF and Photo are available directly. More contains ICS and templates. Use Details for calendar sync failures.
- **PDF** — Choose a document in the system picker. Review the proposed events and open the original page to verify them. Inferred years and suggested end times require individual review. Printed lists work best. Check grids, multi-column layouts and ranges manually. Up to 32 pages and 25 MB. No cloud recognition.
- **Verification** — 228 local unit tests passed. Android test coverage includes a generated two-page document with a scanned page and duplicate date, malformed input, opt-in selection, the compact notice, navigation, saving and duplicate handling. The source tag is a build input. Check the signed catalog for actual distribution. No database migration. Roll back by building a corrected higher version with the original signing identity.

## Live artifact verification

The independent publisher check tracks the current CinderDiem 0.3.84 download, corresponding source package and updater. This pin describes the TinkerCobble website, independent of the app variant in this checkout.

## Publication privacy checks

Release maintainers must review public identity, history, screenshots, app data flows, documents, release notes and final packages before each publication. Run the source checks, the secret scanner and the publisher artifact review. The history scan also covers annotated tags and commit messages. Keep operational details in the private publishing workspace. This change does not alter Android behavior.

## Wall Calendar week start — CinderDiem 0.3.78

- **Behavior** — Wall Calendar settings has a separate **Week starts on** choice. Follow app setting preserves the existing layout, named weekdays set a fixed first column, and Today starts each visible week on the current weekday. The choice applies to Wall Calendar in Month and Week views. The main calendar keeps its own setting.
- **Storage** — The existing local Wall Calendar preferences store the selection by name. Missing or unknown selections follow the app setting. No changes to provider data, accounts, or sync are required.
- **Validation** — Both Wall Calendar instrumentation tests passed on an isolated Android 16 emulator. They exercise the Sunday, custom weekday and Today choices, the first column in Month and Week, and saved settings. Existing calendar events and the app-wide week preference were preserved.
- **Release** — CinderDiem 0.3.78 build 194 is available from the [publisher](https://tinkercobble.com/ham/). The live updater, signed APK and corresponding source matched the tested release. Pixel 8 and Note8 upgraded in place with their original install times. Note8 displayed the new control.

## December 21, 2026 | Supporting documents in Calendar

- **Source** Local branch codex/calendar-supporting-documents starts at the published 0.3.75 source. Candidate 0.3.76 uses build code 192.
- **Behavior** A day menu opens supporting documents grouped by visible event. Event details show the same documents. The viewer recognizes HTTPS iCalendar attachments, document links in notes and existing Home Assistant original-image references. The full-screen original image supports pinch to zoom. Nothing downloads until the user selects it.
- **Validation** 216 JVM tests, debug lint and both debug builds passed. The Month day-menu test passed on Android 9 and Android 16 isolated emulators. The privacy source scanner passed. No school links or personal fixtures are in the Android source.
- **Release** Source and candidate validation are local. The published binary remains 0.3.75 build 191.

## Version 0.3.62 / code178

Build 178 contains the roomy Month view. See [status](STATUS.md) for behavior and [TinkerCobble](https://tinkercobble.com/ham/) for the signed versioned download and corresponding source.

## Version 0.3.60 / code176

Audited release source includes saved-calendar startup, flyer review and CalDAV read improvements. Existing consent, provider write and protected-storage behavior apply. See the status and pinned artifacts for release read-back.

## Version 0.3.52 / code168

Compact Settings with full-row clickable summaries, source-specific setup and missing-calendar recovery. Calendar visibility and advanced options are separated. Existing provider identities, data and authorization safeguards remain intact. 200 unit tests, release/lint, four navigation tests on Android 9 and Android 16, and signed device UI acceptance passed. Pixel installation remains unverified.

# Public HAM — Chat and Codex handoff


## Version 0.3.51 / code167

Unifies photo and screenshot import under Import from image. Reviewed events use the selected calendar provider; original-image storage in Home Assistant is optional. Locale-aware time editing retains AM/PM in US locale. Explicit expiration labels are recognized, ambiguous times require review, and resolved missing-time warnings clear. Uncertain saves retain a protected draft until reviewed before retry.

200 unit tests, debug/release builds and lint, focused Android 9/16 provider/UI tests and signed Note8 in-place acceptance passed. Pixel installation and real optional HA attachment acceptance remain unverified. No new permission, telemetry or network destination. Only generic source and synthetic fixtures are included. This source accompanies the owner-approved code167 publication.

## 2026-11-27 code166 local publication audit

- **Source:** isolated `codex/code166-publication-audit` branch includes reviewed code166 app and synthetic tests only. No private Git history, device captures, account values or signing material were copied.
- **Checks:** 196 JVM tests, release build/lint, source privacy and Gitleaks current/history passed. A clean unsigned release build matched the clean private code166 source build byte for byte. The same signed code166 APK installed Note8 first and Pixel 8 second, with matching installed hashes and original install times preserved; both opened the Pinned Reminders screen. The Note8 also passed a disposable real Android reminder delivery/Done check.
- **Release:** the public GitHub connection has read-only access to `TinkerCobble/HAM`; this candidate has no public source branch, CI run or tag. The website download and feed still serve code146. Keep the feed unchanged until the audited source, signed APK and site pass their publication gates.

## 2026-11-25 code164 local publication audit

- **Source:** isolated local `codex/code164-publication-audit` at `2e99c39`, based on the existing code160 candidate; reviewed app files advance to code164 with page Back and read-only existing-event navigation. Private Git history and sensitive project records were not copied.
- **Checks:** clean unsigned APK matches the clean private code164 build byte for byte; JVM tests, release lint/build, source privacy and Gitleaks current/history pass.
- **Release state:** the exact signed APK was installed Note8 first and Pixel second, but public source push/CI is blocked by read-only GitHub access. Disposable provider write and private-service acceptance are still open. Website/feed stays code146; no public release occurred.

## 2026-11-25 local code160 audit candidate

An isolated public-repository worktree stages reviewed canonical 0.3.44/code160 app and synthetic test source without private Git history or data. Local 193 JVM tests, release lint/build, current-file privacy/Gitleaks and exact private/public unsigned APK SHA-256 parity passed. The current anonymous public site/feed remain code146. Physical disposable provider-write and private service startup gates, public CI, signed artifact/source archive audit and feed-last deployment are pending. Do not present this worktree as an already published release.

## Code146 public publication — 2026-11-03

- **Source:** audited code146 source snapshot `5e514bc` was merged through PR 1 after all three GitHub checks passed. Separate public history contains no private development commits.
- **Checks:** 169 JVM tests, release build/lint, source privacy, current/history Gitleaks, staged artifact scan, and identical private/public unsigned APK bytes passed. The signed APK was installed Note8 first, then Pixel and tablet with retained first-install dates and matching device hashes.
- **Live:** exact 0.3.30/code146 APK and matching GPL source are anonymously available on the HAM page. Staged, R2 read-back and public URL SHA-256 values matched. The canonical feed now advertises code146 with no-cache and matching hash. Android may still request user approval to install an update.
- **Limits:** wider provider and scheduling acceptance remains open. The old DEV app remains intact. No account or calendar records were changed for this publication.

## Code146 audited source candidate — 2026-11-03

- **Source:** standalone public `codex/ham-code146-public` branch, based on the existing public repository. It copies only generic tracked application/build/license material from the privately verified code146 source; no private Git history is merged.
- **Checks:** 169 JVM tests, release build/lint, source privacy and current/history Gitleaks passed locally. Clean private and public unsigned release APKs matched byte for byte. The exact signed code146 APK was installed Note8 first, then Pixel and tablet in place with signer/package/install-history and pulled-hash verification.
- **Release:** public source commit, source ZIP, GitHub CI, website artifact checks, immutable upload, anonymous read-back and feed-last deployment remain pending at this checkpoint. The live public download/feed remain code131 until those checks pass. Wider feature/provider acceptance remains open.

## Code131 physical Pixel update acceptance — 2026-10-29

- **Observed:** with HAM backgrounded on unmetered Wi-Fi, its scheduled worker found the live code131 feed and initiated Android installation. Pixel required owner Play Protect Scan app and Install app taps. Android records HAM as installer; installed code131 SHA-256 `EBB67BA83ED1028BB9054B24CB0DB65B0148DC7627FA34392377DA90E1523EF6`, signer and unchanged first-install time matched Note8/staging/live. HAM process ran afterward with no bounded fresh fatal marker.
- **Scope:** automatic detection/download and HAM-initiated approval-based installation passed on Pixel; no-tap installation did not. A release-signed Android 16 emulator separately demonstrated no-prompt code129-to-code130 self-update. Android may require approval on future devices/updates. Keep conditional product wording and the manual fallback. Wider provider and scheduling acceptance remains open.

## Code131 public release — 2026-10-29

- **Accepted release:** exact signed 0.3.15/code131 APK SHA-256 `EBB67BA83ED1028BB9054B24CB0DB65B0148DC7627FA34392377DA90E1523EF6` passed Note8-first in-place package/signer/data/Home Assistant acceptance; matching separate audited source ZIP SHA-256 `043370C8EECB12E66AED66BB23EEF375A8ECB242FA568427A8F876ED00C25BCC` and APK are anonymously live with staged/R2/live hash equality.
- **Source and feed:** this public source at `a37cb02` passed 160 JVM tests, build/lint, privacy/Gitleaks, unsigned APK member parity except generated VCS metadata and GitHub CI. Website content `2e8216c` and feed-last `d0224d2` deployed; live feed code/hash/URL/no-cache read-back passed.
- **Open physical gate:** Pixel code130 is waiting for its natural background code131 check. The owner enabled background usage and left HAM backgrounded, but unattended physical installation is not accepted until code131 exact installed bytes and data retention are observed without manual approval. Full provider/feature completion remains open.

## Code131 source candidate — 2026-10-29

- **Change:** replace the self-updater's persisted foreground flag/one-hour expiry with process-local activity state. A long-visible calendar no longer becomes eligible for a background install merely because an hour passed; process death cannot leave a stale persistent foreground state.
- **Note8:** exact signed code131 accepted in place over code130 with established package/signer, matching pulled APK, unchanged first-install time, Home Assistant Connected and old `.dev` present.
- **Open:** complete audited public build/unsigned parity/Gitleaks/CI, source ZIP, live APK/source read-back and feed-last deployment, then observe Pixel code130-to-code131 background behavior. Do not claim unattended Pixel installation yet.

## Code130 runtime update — 2026-10-29

- **Accepted:** signed Android 16 synthetic emulator code129 used its background worker and PackageInstaller self-update to install exact live public code130 without an approval screen; installed hash/signer, first-install time and relaunch matched the accepted release. This validates the conditional path on the emulator.
- **Pixel:** the physical Pixel later reached exact code130 with its original first-install time and signer. Android's system installer UI appeared with HAM foreground, and the owner confirmed manual download or installation; physical unattended installation is not accepted for that cycle. The owner enabled HAM background usage after Android had restricted its scheduled job. Use code131 for the next higher-code test without a destructive downgrade.

## Current session — 2026-10-29, code130 conditional self-update

- **Source:** standalone audited public tree includes canonical code130 automatic-update implementation, without private Git history. It adds background unmetered feed checks, exact APK verification, conditional Android 12+ PackageInstaller self-update, Settings opt-out and foreground approval fallback. Android 9 retains the existing interactive update path.
- **Device gate:** Note8 accepted the exact signed 0.3.14/code130 APK as a same-package/signer in-place update over code129, retaining first-install time and the old `.dev` package. Pixel 8 is on private code129 with install-source allowance; a published higher-code feed is needed to test the real background self-install. No silent-install acceptance is claimed yet.
- **Privacy:** only generic source, synthetic tests and public release metadata belong here. Run privacy/Gitleaks, full build/lint, unsigned parity, public CI and exact public artifact read-back before calling this source published. Keep the older code127 feed until the new APK and source are live and verified.

## Latest session — 2026-10-29, physical Pixel 8 code125 acceptance

- **Diagnosis/action:** the actual Pixel 8's public code124 APK reproduced the same permission-denied Calendar Provider observer crash as the emulator. The same-signer, higher-code public code125 APK installed over canonical HAM without uninstall or data clear.
- **Verification:** original first-install time retained; device-pulled APK SHA-256 `8FA775776360CE195CA232EECC41A2C5C84D50F35E7DF4253DCFEFFBC610467E` matched Note8/staged/live. HAM remained foreground after initial launch and force-stop/relaunch with no new crash. First-run screen has no connected HA or Android calendar source, so provider access is not claimed. No private log, endpoint, device identifier, calendar or credential entered this public repository.
- **Next:** owner may connect accounts through Pixel screens; continue provider/feature matrix and canonical update-feed work. Prior Pixel-pending entries are historical.

## Latest session — 2026-10-29, code125 source and live download

- **Repository/branch:** separate public `TinkerCobble/HAM` `main` source commit `ca56ce4`, pushed and remote-read back; private development history stayed private. A documentation commit follows this record.
- **Change:** canonical 0.3.9/code125 guards foreground Calendar Provider observation until Android calendars are enabled and current `READ_CALENDAR` permission exists, handling a revocation race. This fixes a code124 `SecurityException` reproduced on a clean Android 16 Pixel 8 emulator.
- **Verification:** clean public build/tests/lint, source privacy, Gitleaks current/history, exact source ZIP and signed APK scans, and GitHub privacy CI passed. Public/private unsigned APK members matched except generated VCS metadata. Signed code125 passed emulator no-permission/grant/revocation checks and Note8 same-signer in-place update with original first-install time and HA Connected state. Anonymous live APK SHA-256 `8FA775776360CE195CA232EECC41A2C5C84D50F35E7DF4253DCFEFFBC610467E`, source ZIP SHA-256 `AD8B46D66F631C217A2E35F9A833C8C67804930C2DE2A726D941ACA09B402BC6`; downloaded identity/signer checked.
- **Release/next:** website `main@bcc8474`, Pages preview `08214372`, public no-sign-in code125 download live. Real Pixel 8 in-place update and data acceptance await wireless ADB/device access. Canonical auto-update feed remains unpublished; old code124/121/DEV objects remain. Wider feature/provider gates stay in the private HAM matrix.

## Latest session — 2026-10-29, code125 Android 16 startup repair source

- **Cause/change:** exact public code124 reproduced a permission-denied startup crash on a clean Android 16 Pixel 8 emulator. Canonical 0.3.9/code125 guards Calendar Provider observer registration until `READ_CALENDAR` is held and Android calendars are enabled; no permission, account, storage or network path was added.
- **Source:** only `MainActivity.kt` and `app/build.gradle.kts` changed from the audited code124 app source; private development Git history and signing material remain separate. The public code124 website download is still live while this source candidate is audited.
- **Verification:** private clean JVM suite/lint/release build and focused foreground observer instrumentation passed; exact signed code125 hash is `8FA775776360CE195CA232EECC41A2C5C84D50F35E7DF4253DCFEFFBC610467E`. Clean Android 16 launch, grant and revocation/restart passed. Code125 installed in place on Note8 with original first-install time, old `.dev`, Connected HA state and exact device APK hash preserved. Public-source clean build, scan, source ZIP, website release and real Pixel 8 checks follow.

## Latest session — 2026-10-29, canonical code124 source publication

- **Repository/branch:** standalone public `TinkerCobble/HAM` `main` commit `a3958f9`, pushed and remote-read back. Private development Git history was not imported. The private HAM and website repositories were independently confirmed private before release.
- **Changed:** copied audited canonical 0.3.8/code124 app source and matching build files into this existing separate public repository; removed obsolete public DEV flavor source, kept historical release artifacts/tooling, and updated source/privacy documentation. Public unsigned release APK matched private candidate ZIP members except generated version-control metadata.
- **Verified:** clean release build, 156 JVM tests, debug lint, source privacy, Gitleaks current/history, exact source ZIP and signed APK scans passed. GitHub Actions privacy workflow on `a3958f9` completed successfully. Public source ZIP SHA-256 `F911124ACC6D096D3C0C5BB80F2F69C70ED10CA635F7154BC90AD274DCA7EEC9`; signed APK SHA-256 `00BA5D75CD4DB0FCEE4C37155910C5FC0D0451793078CF9F686EC289D8975276` matched anonymous live bytes.
- **Release:** source ZIP and signed APK are live from the HAM product page; website commit `a97b35f`, Pages preview `86cba304`. Pixel 8 and canonical update-feed acceptance remain open; broader feature/provider acceptance stays in the private matrix.
- Recovery material is kept privately. Earlier public source remains available.

## Current session — 2026-10-29, canonical code124 source preparation

- **Repository:** `TinkerCobble/HAM` is the public corresponding-source repository. Its history is independent of the development checkout.
- **Source:** 0.3.8/code124 canonical app source and build configuration were copied as tracked files from the verified private candidate. Obsolete public DEV/Stable source flavors were removed; public-specific working rules and release/privacy tooling remain.
- **Verification:** a clean public unsigned release APK has the same size and all ZIP-member bytes as the private code124 unsigned candidate except build-generated version-control metadata. Public source privacy and Gitleaks current/history passed. The signed Note8 candidate SHA-256 is `00BA5D75CD4DB0FCEE4C37155910C5FC0D0451793078CF9F686EC289D8975276`; it stays outside Git.
- **Release:** publication and Pixel 8 installation are pending at this checkpoint. The existing public code121 APK and source stay available. Finish exact archive/artifact scans, public source push, R2/site deployment and live read-back before reporting code124 public.
- **Privacy:** no real account, server address, calendar record, token, device ID, private log, screenshot or signing material is part of this source snapshot. Runtime privacy review remains ongoing.

## Latest session — 2026-10-20, privacy CI and public-file audit

- **Repository and branch:** Public `TinkerCobble/HAM` `main`, based on code 13 source `24a8772bd253f5fe1800d6b0627f520bc3a49dbf`. Privacy repair commit `1a02fc1426c57de1592018650425f416bdd8ccfd` and checker refinement `8ad4c67b237a327c6b9d796e7b09f85a2881cab7` were pushed and remote-read back; later audit/handoff documentation commits are visible in `main` history.
- **What changed and why:** Replaced the incompatible Gitleaks Go install with a pinned, checksum-verified official binary. History, source, and published-artifact checks run independently. The data-flow document now accurately describes DEV updates, screenshot storage, address lookup, and Maps. See [audit](PRIVACY_AUDIT_20261020.md) and [release checklist](PRIVACY_RELEASE_CHECKLIST.md).
- **Validation:** Gitleaks 8.30.1 scanned all initially reachable eight public commits and current source with no findings. Source and current live-artifact checks passed locally. Private temporary synthetic fixtures proved clean and finding exit behavior without publishing the fixtures. [GitHub Actions run 39513781309](https://github.com/TinkerCobble/HAM/actions/runs/39513781309) passed all three jobs after the checker refinement. The separate website privacy correction was deployed and read back at the canonical site.
- **Release state:** Documentation and checks only; code 13 remains the installed/public DEV version. No APK, feed, Stable release, or phone installation changed.
- **Migrations and recovery:** None. Public commits have separate history from private development. The previous public commit remains available for a normal Git revert; release artifacts are unchanged.
- **Blockers and next actions:** Continue manual privacy review and exact staged APK/website preflight before any future release. Device network capture and private server storage were outside this audit. Future app promotion remains Note8 then Pixel 8 OTA.
