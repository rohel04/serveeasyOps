# ServeEasy Ops - how it works and where everything lives

This app uses the same structure as your `FirstNative` project: `core / data / domain / di / features / navigation / ui`, Hilt for DI, Retrofit + kotlinx serialization, `UIState`, ViewModel + StateFlow, string `Routes`, `BottomNavItem`, `AppBar`.
New pieces added on top: Room, WorkManager, DataStore, EncryptedSharedPreferences, Maps, Location service, Firebase, Flutter module.

All Kotlin paths below are under `app/src/main/java/com/example/serveeasyops/`.

## 1. Folder map

| Folder | What is inside |
|---|---|
| `core/component/AppBar.kt` | Top bar (same as FirstNative, plus an `actions` slot) |
| `core/ui/UIState.kt` | Loading / Success / Error (same as FirstNative) |
| `core/ui/Formatters.kt` | Status colour, status label, "Last synced" text |
| `core/analytics/Analytics.kt` | `Analytics` interface + Firebase implementation (events + Crashlytics non-fatal) |
| `core/notification/` | `Notifier` (channels + notification with deep link), `ServeEasyMessagingService` (FCM), `DeviceRegistrar` (sends FCM token to `/devices`) |
| `core/location/LocationService.kt` | Foreground service (type location) + `LocationSharing` helper to start/stop it |
| `core/network/ConnectivityObserver.kt` | Online/offline as a Flow |
| `core/flutter/CatalogueBridge.kt` | Cached FlutterEngine + MethodChannel + EventChannel |
| `data/model/` | Booking (Room entity AND JSON model), PendingChange (offline queue row), Auth models, request models, LiveEvent |
| `data/local/` | Room (`AppDatabase`, `BookingDao`, `PendingChangeDao`, `Converters`), `SessionStore` (encrypted token), `SyncPrefs` (DataStore, last synced time) |
| `data/remote/` | `ApiService` (Retrofit), `AuthInterceptor`, `MockServer` (fake backend), `MockLiveUpdates` (fake WebSocket), `OkHttpLiveUpdates` (real WebSocket) |
| `data/repository/` | `BookingRepositoryImpl`, `AuthRepositoryImpl`, `LiveSync`, `SafeCall.kt` (error to message) |
| `data/work/` | `SyncWorker` + `WorkSyncScheduler` (WorkManager offline queue) |
| `domain/model/` | `BookingStatus` (the transition rules), `Role`, `DateRange` |
| `domain/repository/` | Interfaces: `BookingRepository`, `AuthRepository`, `LiveUpdateSource`, `SyncScheduler` |
| `di/` | `NetworkModule` (OkHttp, Retrofit, mock vs real), `RepositoryModule` (Room, bindings) |
| `features/<name>/screen, viewmodel, components` | auth, dashboard, bookings, map, services |
| `navigation/` | `Route.kt` (route strings), `AppNavigation.kt` (NavHost, bottom bar, login redirect, deep link) |
| `ui/theme/` | Colors, theme (light + dark), typography |
| `ServeEasyOpsApp.kt` | Application: Hilt, WorkManager config, StrictMode (debug), channels, starts live sync, warms up Flutter |
| `catalogue/` (project root) | Flutter module |

## 2. The main data flow (bookings)

```
Screen  <--StateFlow--  ViewModel  --calls-->  BookingRepository (interface)
                                                     |
                                           BookingRepositoryImpl
                                          /          |            \
                                      Room DAO     ApiService     SyncScheduler -> WorkManager
```

Rule: **Room is the single source of truth.** Screens only read from Room (through Flow). Network results are written into Room, and the screens update on their own.

- Read: `BookingDao.observe(...)` returns `Flow<List<Booking>>`. `BookingListViewModel` combines it with filters and exposes one `StateFlow<BookingListState>`.
- Refresh: `BookingRepositoryImpl.refresh(page)` calls `GET admin/bookings`, then `merge()` and `dao.upsert()`.
- `merge()` does two things: keeps old status history if the list item has none, and keeps a status that is still waiting in the offline queue (so a refresh does not undo your offline change).

## 3. Status change + offline queue (the most important flow)

1. User taps an action on `BookingDetailScreen` (only `status.next` buttons are shown).
2. `BookingDetailViewModel.changeStatus()` calls `repository.changeStatus(id, target)`.
3. `BookingRepositoryImpl.changeStatus()`:
   - asks `BookingStatus.canMoveTo()` (domain rule, not only hidden buttons). Invalid: returns failure.
   - valid: updates Room status immediately (optimistic), inserts a `PendingChange` row, calls `scheduler.schedule()`.
4. `WorkSyncScheduler` enqueues `SyncWorker` with constraint `NetworkType.CONNECTED`. No network: WorkManager waits. Network back: it runs.
5. `SyncWorker` calls `repository.syncPending()`:
   - success: delete queue row, store the server booking.
   - **409 / other 4xx**: set local status back to `oldStatus`, mark the row `failed` with a reason. Later queued changes for the same booking are also failed.
   - IO error or 5xx: return `false`, worker returns `Result.retry()` (exponential backoff).
6. Failed rows are shown at the top of the booking list (`ConflictBanner`) until the user taps Dismiss.

Tests for this: `app/src/test/.../data/BookingRepositoryTest.kt`.

## 4. Live updates (WebSocket)

- `ServeEasyOpsApp.onCreate` calls `LiveSync.start()`.
- `LiveSync` watches the session. When logged in it collects `LiveUpdateSource.events()` and calls `repository.applyLive(event)`, which writes into Room.
- Which source is used is decided in `NetworkModule.provideLiveSource`: `mock` flavor uses `MockLiveUpdates` (every 25 seconds a new booking or a status change), `staging` uses `OkHttpLiveUpdates` (real WebSocket, reconnect with backoff 1s, 2s, 4s ... up to 30s).

## 5. Login and session

- `LoginViewModel.login()` validates, then `AuthRepositoryImpl.login()` calls `POST auth/login`.
- Role check: only `ADMIN` or `STAFF` (`domain/model/Role.kt`). Others get "Only admin or staff can sign in".
- Token is saved by `SessionStore` into `EncryptedSharedPreferences` (key in Android Keystore). It is loaded again on start, so the session survives app restart and process death. It also stores the expiry time.
- `AuthInterceptor` adds `Authorization: Bearer ...`. On a 401 (not the login call) it calls `store.clear()`.
- `AppNavigation` watches `SessionViewModel.session`. Session becomes null: it navigates to Login. Login success: it navigates to Dashboard.

## 6. Mock API

`data/remote/MockServer.kt` is an OkHttp interceptor that answers the requests itself (no real network). Added only when `BuildConfig.USE_MOCK` is true (`mock` flavor).

Logins: `admin@serveeasy.com / admin123` (ADMIN), `staff@serveeasy.com / staff123` (STAFF), `customer@serveeasy.com / customer123` (gets 403).

Error demos: wrong password is 401, malformed body is 400, unknown id is 404, `q=error500` on the list call is a 500 (the UI filters locally, so you only see it by calling the API with that query), booking `b-07` (Gita Basnet) always returns 409 when you change its status (use this to see the rollback; turn on airplane mode first to see the queue).

Base URL per variant: `app/build.gradle.kts`, `productFlavors` (`BASE_URL`).

## 7. Map and location

- `MapScreen`: asks for location permission when opened. Handles denied (button "Allow location") and "don't ask again" (button "Open settings"). Markers are coloured by status. Tapping a marker opens the detail screen.
- Moving a booking to `IN_PROGRESS`: `BookingDetailScreen` asks for location permission first, then `BookingDetailViewModel` calls `LocationSharing.start()`.
- `LocationService` runs as a foreground service (`foregroundServiceType="location"`) with an ongoing notification that has a Stop button. Every 60 seconds it checks the booking is still `IN_PROGRESS` and sends `POST staff/location`. It stops itself on COMPLETED or CANCELLED (including a cancel that arrives by push or live update, within 60 seconds).
- Maps key comes from `local.properties` (`MAPS_API_KEY`) through `manifestPlaceholders`.

## 8. Push notifications

- `ServeEasyMessagingService.onMessageReceived` handles data messages `type = new_booking` or `booking_cancelled` with `booking_id`. It updates Room, then shows a notification on its own channel.
- Tapping the notification opens `serveeasyops://bookings/{id}`. `AppNavigation` has `navDeepLink` for it. `MainActivity` is `singleTop`, so it works from foreground, background and cold start.
- Notification permission (Android 13+) is asked on the dashboard right after login.
- Firebase is optional to build: the Google services plugins are applied only if `app/google-services.json` exists, and `Analytics` does nothing if Firebase is not set up.

## 9. Flutter catalogue

Project: `catalogue/` (a Flutter module). Android loads it from an AAR built into `catalogue/build/host/outputs/repo` (see README).

Kotlin side: `core/flutter/CatalogueBridge.kt`
- `warmUp()` creates the FlutterEngine once and puts it in `FlutterEngineCache` (started from `ServeEasyOpsApp`). `open()` starts `FlutterActivity.withCachedEngine`.
- MethodChannel `serveeasy/native`: `getToken`, `getBaseUrl` (Flutter never stores the token), `serviceSaved` (logs analytics `service_saved`, refreshes bookings so the dashboard updates).
- EventChannel `serveeasy/status`: sends `{online, pendingBookings}` using `ConnectivityObserver` + `observePendingCount()`.

Flutter side (`catalogue/lib`):
- `bridge/native_bridge.dart` - the channels
- `data/service_api.dart` - HTTP API (real) and in-memory API (used when base URL contains "mock")
- `state/catalogue_provider.dart` - state (Provider + ChangeNotifier)
- `screens/` - list with search + toggle, detail, create/edit form
- `widgets/status_header.dart` - online/pending header fed by the EventChannel

State choice: **Provider**. The catalogue has one list and a few actions, so `ChangeNotifier` is the least code and easy to read. BLoC or Riverpod would add structure this small module does not need.

## 10. Tests

| Test | File |
|---|---|
| Transition rules | `app/src/test/.../domain/BookingStatusTest.kt` |
| Repository (queue, rollback, live) | `app/src/test/.../data/BookingRepositoryTest.kt` |
| ViewModel with Turbine | `app/src/test/.../features/BookingListViewModelTest.kt` |
| Fakes used by the tests | `app/src/test/.../Fakes.kt` |
| Room DAO (device test) | `app/src/androidTest/.../BookingDaoTest.kt` |
| Compose UI (device test) | `app/src/androidTest/.../BookingItemTest.kt` |
| Flutter | `catalogue/test/` |

## 11. Not done (bonus, or needs your own accounts)

Not built: Baseline profile, Glance widget, refresh-token Authenticator, multi-module Gradle, CI, tablet layout, performance note. `ktlint`/`detekt` is not set up. `flutter analyze` only reports "deprecated" infos because the installed Flutter is a very new master build. Screenshots, video, GitHub release and signed AAB need your keystore and accounts. Firebase and Maps need your own keys (README).
