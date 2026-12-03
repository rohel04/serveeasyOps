# ServeEasy Ops

Android app for admins and field staff of a service booking system. Native Kotlin + Jetpack Compose for bookings, map, push and location. The service catalogue is a Flutter module inside the same app.

How the code is organised: see [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Versions used

Android Studio with AGP 9.4.1, Gradle 9.6, Kotlin 2.2.10, JDK 25 (Gradle toolchain), compileSdk 37, minSdk 26. Flutter 3.x (built with the master channel, Dart 3.15).

## First-time setup

1. Build the Flutter module into an AAR (needed before Gradle sync):
   ```
   cd catalogue
   flutter pub get
   flutter build aar --no-profile
   cd ..
   ```
   On Windows set `ANDROID_HOME` first if the build says SDK location not found.
2. Open the project in Android Studio and sync.

Rebuild the AAR every time you change code in `catalogue/`.

## Build variants

| Variant | Base URL | Backend |
|---|---|---|
| `mock` | `https://mock.serveeasy.local/` | Built-in fake server and fake live events |
| `staging` | `https://staging.serveeasy.example/` | Real server (change the URL in `app/build.gradle.kts`) |

```
./gradlew assembleMockDebug
./gradlew assembleStagingDebug
```

Mock logins: ADMIN `admin@serveeasy.com` / `admin123`, STAFF `staff@serveeasy.com` / `staff123`.

## Local config (`local.properties`)

`local.properties` is git-ignored. Copy the template and fill it in:
```
cp local.properties.example local.properties
```
It holds `MAPS_API_KEY` and the optional release signing values. Get a free Maps key from the Google Cloud console (enable Maps SDK for Android). Without a key the map is blank.

## Firebase

1. Create a Firebase project, add the Android app `com.example.serveeasyops`.
2. Put `google-services.json` in `app/` (it is git-ignored). Without it the app still runs; Firebase calls do nothing.
3. Test push: Firebase console, Cloud Messaging, send a message with **data** (not notification) keys: `type=new_booking` (or `booking_cancelled`) and `booking_id=b-01`. Tap the notification to open the booking.

## Debug APK

```
./gradlew assembleMockDebug
```
Output: `app/build/outputs/apk/mock/debug/app-mock-debug.apk`. Attach it to a GitHub release.

## Signed release bundle

Put in `local.properties` (see `local.properties.example`) or environment variables: `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`. Then:
```
./gradlew bundleMockRelease
```
Output: `app/build/outputs/bundle/mockRelease/app-mock-release.aab` (R8 on).

## Demo video

Recorded outside the repo (too large for Git; link it from the submission): login errors, dashboard sync, bookings, map zoom, pin to booking detail, status change to In progress (location notification), Flutter catalogue.

## Tested on

- Physical Samsung Galaxy S24 Ultra (SM-S928B), 1440x3120, mock variant.
- Not yet tested on an API 26 emulator, API 34+ emulator or a small screen. Fill this in before submitting.

## Tests

```
./gradlew testMockDebugUnitTest
./gradlew connectedMockDebugAndroidTest
cd catalogue && flutter test
```

## Try the main flows (mock)

- Offline then sync: Bookings, open a PENDING booking, turn on airplane mode, tap Move to Confirmed. Status changes at once. Turn airplane mode off: WorkManager sends it.
- Conflict rollback: do the same on booking `b-07` (Gita Basnet, Confirmed). The server answers 409, status goes back, a red banner explains it.
- Live updates: stay on the Bookings tab, every 25 seconds a booking appears or changes.
- Location sharing: move a Confirmed booking to In progress, allow location. A notification "Sharing your location" appears.
