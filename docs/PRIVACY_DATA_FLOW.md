## Opening calendar links

The exported launcher accepts calendar event intents, webcal, shared text and granted calendar files. Treat all fields as untrusted. Parse recognized templates locally without loading the linked page, logging the URL or copying it to the regular draft. Shared file reads use the bounded ICS importer. Review before saving. A webcal link opens HTTPS subscription setup. Only connecting uses the existing feed service. Calendar sharing applies to saved events. No additional permissions, tracking, account access or libraries.

## Optional PDF event merging

Matching runs on the device using a bounded read of the chosen calendar. Preview and confirmation both recheck the selected dates. New notes only go to the existing destination after confirmation, via the regular event details editor. Existing calendar sharing applies to these notes. No additional permissions, telemetry, file retention, services or dependencies.

## Schedule PDFs

The Android file picker grants access only to the selected document. A temporary file in the private cache makes streamed content seekable and is unlinked after opening. PDF pages render one at a time for on-device text recognition. Review uses in-memory suggestions. The file and rendered pages are not attached or sent to the calendar. On Save, the selected calendar is checked for duplicates and selected event details follow the existing provider path. No new permission, tracking, server or SDK is required.

## Supporting documents

Calendar events can contain HTTPS attachment links, document links in their notes and existing Home Assistant original-image references. Attachment URLs use the encrypted calendar cache. On request, Android opens document links in the selected viewer without receiving CinderDiem7 credentials. The existing Home Assistant connection loads original images on request. Offline mode blocks these actions.

## Version 0.3.62 / code178

Month view uses the existing event cache and calendar visibility preferences. Showing and hiding calendars or scrolling busy days does not edit provider events or add a new transfer of calendar data.

## Version 0.3.60 / code176

Startup uses the existing encrypted calendar cache and current provider permissions. Flyer OCR runs on-device and saves selected event fields only after review. The source image stays local during flyer import. Address checks remain user-triggered through the Android geocoder and respect Offline mode.

# HAM data flow in the canonical source


## Version 0.3.51 / code167

Unifies photo and screenshot import under Import from image. Reviewed events use the selected calendar provider; original-image storage in Home Assistant is optional. Locale-aware time editing retains AM/PM in US locale. Explicit expiration labels are recognized, ambiguous times require review, and resolved missing-time warnings clear. Uncertain saves retain a protected draft until reviewed before retry.

200 unit tests, debug/release builds and lint, focused Android 9/16 provider/UI tests and signed Note8 in-place acceptance passed. Pixel installation and real optional HA attachment acceptance remain unverified. No new permission, telemetry or network destination. Only generic source and synthetic fixtures are included. This source accompanies the owner-approved code167 publication.

Code166 makes Keep until Done optional for each HAM local event reminder. Only opted-in pins retain the title, end, location and exact source/occurrence identity in the existing Android Keystore AES-GCM local reminder store; ordinary reminders retain no event text. Alarm and action intents contain an opaque reminder ID. The unlocked notification may display full event details, with a generic public lock-screen version. Done removes the protected snapshot; confirmed removal or successful complete calendar reads reconcile the reminder, while failed/offline reads do not infer deletion. Android backup is disabled. No new network endpoint, analytics, external server, or Android permission is added.

Code164 adds a user-triggered read-only exact-event lookup in the existing Android Calendar Provider, using the app's existing calendar read permission. Its result stays in the current UI state so the user can open an already saved event. No new network request, permission, analytics, calendar write, or external HAM service is involved. The public download/feed remains code146 until release acceptance and corresponding audited source/artifact publication complete.

Code146 adds a manual Offline switch and a read-only check for each uncertain Home Assistant create. Offline pauses HAM-controlled remote requests while existing encrypted Home Assistant and CalDAV queues retain supported changes. Android account synchronization remains controlled by Android. The pending check reuses the existing direct authenticated read and shows fixed outcome labels in memory; it does not resend a create, log event details or call a TinkerCobble service. No new endpoint, account, analytics or permission is added by these changes. The exact signed APK and corresponding source require artifact and live publication scans before the public download changes.

Code131 updater lifecycle correction: HAM no longer persists a foreground timestamp/flag for automatic updates; the same-process volatile activity state guards the worker before network check and install commit. No new endpoint, permission, account/calendar transfer, or stored device identifier is introduced. The code130 public-feed, verified APK cache and Android approval fallback remain.

Code130 update path: the app checks only the canonical public HTTPS update feed. On Android 12+ an enabled background worker may download a newer APK on an unmetered network, verify its SHA-256, canonical package, higher version and installed signing identity, then ask Android PackageInstaller for a self-update without a foreground prompt. Android may still require approval, in which case HAM offers its existing manual update path next time it opens. This uses an app-private APK cache and stores no account, calendar, event or device identifier in the work request. The owner can turn automatic installation off in Settings. Network requests expose ordinary request metadata to the website host; no calendar or account payload is sent.

Code127 event entry: typed times, suggested durations, date choices and OCR venue classification run on-device. Unfinished Quick Add text is encrypted in app-private storage with a dedicated Android Keystore key. The screenshot review draft also retains the original OCR text under its existing protected store; the image remains app-private without additional HAM encryption. Address verification is off by default. After opt-in and entry of a complete street address, HAM calls Android's Geocoder once for that address; Android's location service may send it to its provider. HAM does not send event titles, calendar contents or screenshot images for this lookup, and no returned address replaces the original until selected. An unavailable lookup never blocks saving. The old direct Nominatim lookup has been removed. No new permission, TinkerCobble endpoint or AI scheduling path is introduced.

Code125 permission handling: the foreground Android Calendar Provider observer starts only after Android calendars are enabled and the app has current `READ_CALENDAR` permission. A permission-race denial leaves the observer unregistered. No new permission, account flow, endpoint, stored field or third-party transfer is introduced.

HAM is a native Android application. It calls the Home Assistant server, Android Calendar Provider, and calendar services that the user connects. Calendar providers own their records. HAM has no TinkerCobble account, analytics, advertising, AI scheduling service, or hosted calendar backend.

Home Assistant authorization runs through its own sign-in and consent screen. HAM receives the Android callback and stores access and refresh tokens in Keystore-protected app-private storage. The public HAM website is the OAuth client identity and software download site; it does not receive authorization codes or calendar records. The app supports a compatibility sign-in when a Home Assistant server does not advertise PKCE S256. It uses PKCE S256 when supported. Home Assistant tokens may authorize more than calendar access; HAM does not describe them as calendar-only.

Calendar lists, events, app preferences, selected sources, cached views, saved groups, local tasks, templates, and pending offline changes stay on the device. Sensitive account details, private feed URLs, cached records, and pending changes use app-private protected storage where their respective stores specify it. Android backup is disabled in the manifest. The user may export selected information through Android's document picker or create an encrypted local backup; the selected destination then receives those bytes. Calendar changes are sent directly to the selected provider and retained for review if HAM cannot confirm a write.

Android Calendar Provider access uses Android calendar permissions and only the selected calendars are displayed. Existing Android account sync, including Google where configured, is controlled by Android and the provider. iCloud and generic CalDAV connect directly to their HTTPS endpoints using credentials entered in HAM. Read-only ICS subscriptions connect directly to the supplied feed; private URLs are treated as sensitive. Home Assistant and CalDAV writes are capability-gated and conditional where supported. Providers can see the event details sent for a requested write and ordinary network metadata.

Screenshot import performs OCR on-device. The reviewed text is protected in app-private storage; the source image is app-private but is **not additionally encrypted by HAM**. Optional address verification uses Android's Geocoder as described above. Tapping Maps passes the address to the chosen map app. An attachment saved to a Home Assistant server is accessible to its authorized administrators and backups; HAM does not add server-side encryption.

The public download page and any enabled update check receive ordinary network metadata such as IP address, path, and time. They receive no HAM credentials or calendar content from the app. The exact external destinations, storage behavior, permissions, and legal copy require renewed review when the app changes. See the [current privacy policy](https://tinkercobble.com/ham/privacy/).

## CinderDiem7 direct APK updates

When online, the tablet edition checks the signed CinderCat Apps release list for its separate package. The publisher can see ordinary network request details such as address and time. No event, calendar, account, address book, or device identifier is sent. Installation uses the public GitHub release and its HTTPS asset host. The app checks the signed Android package, version, file digest and installed certificate before handing it to Android. Android 7.1 requires confirmation. Android 12 and newer can permit a background installation from the same publisher. Offline mode suspends automatic checks and installs. Manage updates in Settings.
