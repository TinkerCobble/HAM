"""Fail closed on known HAM privacy regressions; manual runtime review remains required."""

import argparse
import pathlib
import re
import sys
import urllib.error
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parents[1]
APP = ROOT / "app/src/main"
EXPECTED_PERMISSIONS = {
    # Direct APK updates still require the owner's Android installation approval.
    "android.permission.REQUEST_INSTALL_PACKAGES",
    "android.permission.UPDATE_PACKAGES_WITHOUT_USER_ACTION",
    "android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE",
    "com.tinkercobble.ham.legacy.MIGRATE",
    "android.permission.READ_CALENDAR", "android.permission.WRITE_CALENDAR",
    "android.permission.POST_NOTIFICATIONS", "android.permission.SCHEDULE_EXACT_ALARM",
    "android.permission.RECEIVE_BOOT_COMPLETED",
}
EXPECTED_LIBRARIES = {
    "androidx-core-ktx", "androidx-activity-compose", "androidx-lifecycle-runtime-ktx",
    "androidx-lifecycle-viewmodel-compose", "androidx-compose-bom", "androidx-compose-ui",
    "androidx-compose-ui-tooling-preview", "androidx-compose-material3",
    "androidx-compose-foundation", "androidx-compose-ui-tooling", "junit", "okhttp",
    "androidx-test-ext-junit", "androidx-test-runner", "androidx-work-runtime-ktx",
}
ALLOWED_HOSTS = {"tinkercobble.com", "your-home-assistant.example",
                 "nominatim.openstreetmap.org", "caldav.icloud.com"}
# XML protocol identifiers are URIs, independent of network destinations.
XML_FEATURE_URIS = ("http://apache.org/xml/features/", "http://xml.org/sax/features/",
                    "http://apple.com/ns/ical/")


def check() -> list[str]:
    errors = []
    manifest = (APP / "AndroidManifest.xml").read_text(encoding="utf-8")
    permissions = set(re.findall(r'<uses-permission\s+android:name="([^"]+)"', manifest))
    if permissions != EXPECTED_PERMISSIONS:
        errors.append(f"Android permission drift: {sorted(permissions)}")
    if 'android:allowBackup="false"' not in manifest:
        errors.append("Android backup setting changed; review local-data policy")
    if 'android:exported="false"' not in manifest or 'HomeAssistantLoginActivity' not in manifest:
        errors.append("Authorization activity exposure changed")
    for receiver in ("LocalReminderReceiver", "LocalReminderRestoreReceiver"):
        if not re.search(r'<receiver\s+android:name="\.' + receiver +
                         r'"\s+android:exported="false"', manifest):
            errors.append(f"Local reminder receiver exposure changed: {receiver}")
    if not re.search(r'<receiver\s+android:name="\.updates\.UpdateInstallReceiver"\s+'
                     r'android:exported="false"', manifest):
        errors.append("Automatic update result receiver exposure changed")

    if 'androidx.core.content.FileProvider' not in manifest or 'android:exported="false"' not in manifest:
        errors.append("Private update FileProvider missing from canonical manifest")
    if 'com.tinkercobble.ham.dev.migration' not in manifest:
        errors.append("Legacy settings import visibility missing")

    catalog = (ROOT / "gradle/libs.versions.toml").read_text(encoding="utf-8")
    libraries = set(re.findall(r'^([a-z][a-z0-9-]+)\s*=\s*\{\s*module\s*=', catalog, re.M))
    if libraries != EXPECTED_LIBRARIES:
        errors.append(f"Dependency inventory changed: {sorted(libraries ^ EXPECTED_LIBRARIES)}")
    build = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
    if ('else "com.tinkercobble.cinderdiem7"' not in build or 'productFlavors' in build
            or 'if (tabletPilot.get()) it.enable = false' not in build):
        errors.append("CinderDiem7 release package or pilot isolation changed")
    links = (APP / "java/com/tinkercobble/ham/PublisherLinks.kt").read_text(encoding="utf-8")
    product_identity = all(declaration in links for declaration in (
        'const val HOST = "tinkercobble.com"', 'const val HOME = "https://$HOST/"',
        'const val PRODUCT = "${HOME}ham/"',
    ))
    policy = (APP / "java/com/tinkercobble/ham/updates/UpdatePolicy.kt").read_text(encoding="utf-8")
    if not (product_identity and 'const val UPDATE_FEED = "${PRODUCT}update.json"' in links and
            'const val FEED_URL = "https://apps.cindercat.cc/cinderdiem7/releases.json"' in policy and
            'const val PACKAGE = "com.tinkercobble.cinderdiem7"' in policy and
            'const val CHANNEL = "stable"' in policy and
            'private const val DOWNLOADS = "https://github.com/TinkerCobble/HAM/releases/download/"' in policy):
        errors.append("CinderDiem7 update feed or release host changed")
    if 'cz.adaptech.tesseract4android:tesseract4android:4.9.0' not in build:
        errors.append("Pinned on-device OCR dependency missing or changed")
    if 'org.mnode.ical4j:ical4j:4.4.0' not in build:
        errors.append("Pinned local iCalendar parser dependency missing or changed")
    if 'work = "2.12.0"' not in catalog or 'implementation(libs.androidx.work.runtime.ktx)' not in build:
        errors.append("Reviewed WorkManager background scheduler missing or changed")
    if 'android.intent.action.SEND' not in manifest or 'android:mimeType="image/*"' not in manifest:
        errors.append("Image share surface changed")
    attachment = ROOT / "home-assistant/custom_components/ham_attachments/__init__.py"
    if not attachment.exists() or 'requires_auth = True' not in attachment.read_text(encoding="utf-8"):
        errors.append("Authenticated screenshot store missing")

    sources = {p: p.read_text(encoding="utf-8") for flavor in ("main", "dev", "stableDirect", "stablePlay", "stableFdroid")
               for p in (ROOT / "app/src" / flavor / "java").rglob("*.kt")}
    for path, source in sources.items():
        for match in re.finditer(r'https?://([A-Za-z0-9.-]+)', source):
            # The tablet edition has its own feed. Restrict the new destinations to
            # exact constants in UpdatePolicy; keep the global host set unchanged.
            if path == APP / "java/com/tinkercobble/ham/updates/UpdatePolicy.kt" and source[match.start():].startswith(
                    ('https://apps.cindercat.cc/cinderdiem7/releases.json\"' , 'https://github.com/TinkerCobble/HAM/releases/download/\"')):
                continue
            if (match.group(1).lower() not in ALLOWED_HOSTS and
                    not source.startswith(XML_FEATURE_URIS, match.start())):
                errors.append(f"New hardcoded network host in {path.relative_to(ROOT)}: {match.group(1)}")
        if re.search(r'\b(Log\.(?:d|i|w|e|v)|Timber\.|FirebaseAnalytics|Crashlytics|AdvertisingIdClient)\b', source):
            errors.append(f"Potential logging/tracking added in {path.relative_to(ROOT)}")
    auth = (APP / "java/com/tinkercobble/ham/auth/HomeAssistantAuth.kt").read_text(encoding="utf-8")
    callback = (APP / "java/com/tinkercobble/ham/auth/AuthIdentity.kt").read_text(encoding="utf-8")
    client = (APP / "java/com/tinkercobble/ham/data/HomeAssistantClient.kt").read_text(encoding="utf-8")
    session = (APP / "java/com/tinkercobble/ham/auth/SecureSession.kt").read_text(encoding="utf-8")
    login = (APP / "java/com/tinkercobble/ham/HomeAssistantLoginActivity.kt").read_text(encoding="utf-8")
    for label, okay in {
        "application-specific OAuth identity": (product_identity and
            'const val CLIENT_ID = PublisherLinks.PRODUCT' in callback and
            'const val LEGACY_CLIENT_ID = PublisherLinks.HOME' in callback),
        "OAuth state validation": 'expectedState' in callback and 'params.count { it.first == "state" } == 1' in callback,
        "no REST bearer redirect": 'instanceFollowRedirects = false' in client,
        "no WebSocket bearer redirect": 'followRedirects(false).followSslRedirects(false)' in client,
        "encrypted session": 'AES/GCM/NoPadding' in session,
        "revocation failure result": 'requestRevocation(session: Session): Boolean' in auth,
        "authorization WebView cleanup": 'removeAllCookies' in login and 'deleteAllData' in login,
        "privacy data-flow inventory": (ROOT / "docs/PRIVACY_DATA_FLOW.md").exists(),
        "privacy draft": (ROOT / "docs/legal/PRIVACY_POLICY.md").exists(),
        "terms draft": (ROOT / "docs/legal/TERMS_OF_USE.md").exists(),
    }.items():
        if not okay:
            errors.append(f"Missing or changed {label}; review before release")
    return errors


def check_public() -> list[str]:
    errors = []
    for path in ("privacy/", "terms/"):
        url = f"https://tinkercobble.com/ham/{path}"
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "HAM-privacy-check"}), timeout=15) as response:
                html = response.read().decode("utf-8")
                if response.status != 200 or not re.search(r"\b(?:CinderDiem|HAM)\b", html) or "mailto:" not in html:
                    errors.append(f"Public legal page incomplete: {url}")
        except (urllib.error.URLError, TimeoutError, UnicodeError) as exc:
            errors.append(f"Public legal page unavailable: {url} ({type(exc).__name__})")
    return errors


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--public", action="store_true", help="also require live public legal pages")
    args = parser.parse_args()
    problems = check() + (check_public() if args.public else [])
    for problem in problems:
        print("FAIL:", problem)
    if problems:
        sys.exit(1)
    print("Source privacy checks passed. Runtime network and policy review remain manual gates.")
