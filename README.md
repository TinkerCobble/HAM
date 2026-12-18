# CinderDiem7

CinderDiem7 is the Android 7.1-and-later edition of CinderDiem. It uses the independent application ID `com.tinkercobble.cinderdiem7`. It provides an offline agenda and can connect to Android calendars or to a user-configured HTTPS CalDAV server. Tablets can independently hide their navigation menu and Month calendar list.

The application and its project artwork are GPL-3.0-only. See [LICENSE](LICENSE) and [third-party notices](THIRD_PARTY_NOTICES.md).

## Build from source

Use an OpenJDK 21 installation, the Android SDK with platform 37, and the checked-in Gradle wrapper. Build the unsigned release with `./gradlew :app:assembleRelease`. Run `./gradlew :app:lintRelease :app:testDebugUnitTest` for local checks. Distribution builds use a release signing key held outside source. The app uses repository-managed updates.

The tagged source builds the corresponding release from this branch. [CinderCat Apps](https://apps.cindercat.cc/cinderdiem7/) documents distribution and compatibility.
