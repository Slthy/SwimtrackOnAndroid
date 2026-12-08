# SwimTrack Mobile: Features, Implementation, and APIs

This overview describes the Android checkout as inspected on December 2, 2026. It distinguishes implemented functionality from what was verified in the recorded demo.

## Purpose

SwimTrack Mobile is a native Android companion for athletes, coaches, and administrators. Athletes record wellness, training effort, lift results, and reaction performance. Coaches review team data and manage schedules and exercises. One APK provides different navigation according to the authenticated user's role.

## Features

| Feature | User experience | Implementation |
| --- | --- | --- |
| Authentication | Email/password login, invited account registration, logout, session restoration | Firebase Authentication; registration goes through the SwimTrack backend to check invitation eligibility. |
| Remember credentials | Login fields can be restored on the device | Preferences DataStore stores encrypted email and password; AES-GCM encryption uses a key held by Android Keystore. This is separate from Firebase's session state. |
| Athlete Home | Seven-day date rail, scheduled tasks, completion states, recent performance | Schedule, logs, and dashboard data are loaded into shared application state. Selecting a date refreshes the corresponding schedule. |
| Daily wellness | Soreness, academic stress, nutrition, sleep hours, and resting heart rate | Validated form input is submitted through the repository to the logs endpoint. Duplicate entries can trigger a replacement confirmation. Cancel exits without saving. |
| Swim practice and tests | Session RPE and fatigue; test-specific swim measurements where applicable | Forms depend on the scheduled occurrence. Practice and test submissions use the logs API; a normal practice does not necessarily expose test fields. |
| Track Lift | Assigned workouts, blocks, exercises, set results, and session effort | Lift details are fetched by ID; set-level results and effort are posted through the lift endpoint. |
| Trends | Summary statistics, wellness chart, recent effort, comparable swim changes, reaction history | Backend dashboard responses are mapped into UI models; reaction history is fetched separately for athletes. |
| History | Review previous wellness, practice, and test submissions | Previously saved logs are loaded and filtered in the interface. |
| Profile | Athlete context and lift-time editing | Profile reads and updates use the profile endpoint. |
| Reaction training | Calibrate neutral position, follow left/right cues, complete a 20-trial round | Android accelerometer readings drive a coroutine-based state machine. Completed results are posted to the reaction API. |
| Coach Overview | Team analytics and athlete-specific context | The dashboard endpoint accepts an optional athlete ID. Staff can choose an athlete and reload related data. |
| Coach Athletes | Search the directory and inspect athlete details | Directory and profile endpoints supply athlete context. |
| Coach Entries | Review and filter wellness, practice, and test submissions | Staff read logs through the same backend used by athlete submissions. A refresh retrieves newly saved data. |
| Coach Schedule | Create sessions, cancel or restore occurrences, and manage future status changes | Schedule POST and PATCH requests perform mutations. |
| Coach Exercises | Create, edit, archive, and restore dictionary entries | Exercise POST and PATCH routes, with archived entries available in reads. |
| Localization | English and Italian interface resources | Android string resources in `values` and `values-it`; authored API content retains its supplied language. |
| Feedback and recovery | Loading indicators, save notices, validation errors, and retry/refresh | ViewModels expose loading, notice, and error state; repository results distinguish saved, duplicate, and error outcomes. |

## How the Android app is structured

The app uses **Kotlin**, **Jetpack Compose**, and **Material 3**. It supports Android API 33 and above; this checkout compiles and targets API 37. Compose renders the screens and adapts navigation between compact athlete layouts and wider staff layouts.

The main data flow is:

```text
Compose screen → ViewModel → repository → Retrofit/OkHttp → SwimTrack REST API
                       ↑                                      ↓
                 StateFlow UI state ← mapped response ← JSON response
```

- `ui/app/AdaptiveSwimTrackApp.kt` contains the main role-aware interface.
- `ui/app/AppViewModel.kt` coordinates bootstrap, date selection, athlete selection, refreshes, and mutations using Kotlin coroutines and StateFlow.
- `data/LiveAthleteRepository.kt` implements data operations and maps API responses to application models.
- `data/SwimTrackApi.kt` declares the Retrofit endpoint contract and authentication interceptor.
- `auth/` contains Firebase login, invitation-based registration, and encrypted remembered credentials.
- `reaction/` contains sensor integration, scoring, and reaction-round state.

Independent reads run concurrently during a refresh. Successful mutations trigger a fresh data load and a save notice. The app requires connectivity for server reads and writes; this is not an offline synchronization implementation.

## Which APIs and services we use

### SwimTrack native REST API

The app's main API is our **SwimTrack backend**, under `/api/native/v1/`. Retrofit defines HTTP requests, Gson handles JSON conversion, and OkHttp attaches authentication. The server base URL comes from `SWIMTRACK_API_BASE_URL` in local configuration and is compiled into BuildConfig.

The demo configuration uses an isolated mobile API preview hosted on Vercel. Backend configuration documentation identifies Supabase as the application data store. The Android app calls the native REST routes rather than directly connecting to the Supabase database. Firebase is used for identity; Firestore is not the app's data store.

| Method | Route after `/api/native/v1/` | Purpose |
| --- | --- | --- |
| GET | `bootstrap` | Current user, role, and initial application context |
| GET | `schedule` | Occurrences for `from`/`to`, optionally including cancelled sessions |
| POST / PATCH | `schedule` | Create sessions or update their status |
| GET | `logs` | Entries by date range and optional athlete ID |
| POST | `logs` | Save wellness, practice, or test entries |
| GET | `analytics/dashboard` | Summary and trends; optional athlete and week-window filters |
| GET / POST | `reaction-sessions` | Read athlete reaction history or save a completed round |
| GET | `athletes` | Staff athlete directory |
| GET / PATCH | `profile` | Read profile context or update supported fields |
| GET / POST | `exercises` | List or create exercise dictionary entries |
| PATCH | `exercises/{id}` | Edit, archive, or restore an exercise |
| GET / POST | `lifts/{id}` | Retrieve lift detail or save lift results |
| POST | `auth/firebase/signup` | Register an eligible invited email |

### Firebase Authentication

Firebase handles email/password authentication. Once signed in, the client obtains a Firebase ID token and sends it as `Authorization: Bearer <token>` with API requests. If the API returns HTTP 401, the interceptor refreshes the token and retries once. The backend is responsible for validating identity and authorizing access to athlete or staff data.

### Android device APIs

Reaction training uses the accelerometer through the app's sensor abstraction. Android Keystore protects the credential-encryption key, and DataStore persists the encrypted values. These are device services, separate from the remote SwimTrack API.

## Reaction training implementation

A round progresses through ready, calibration, waiting, cue, complete, or error states. Calibration averages 20 horizontal sensor readings. Each of the 20 trials uses a randomized wait of 1–3 seconds and a balanced left/right cue sequence. A horizontal change of at least 2 sensor units triggers a response; the app checks direction and measures elapsed time with Android's monotonic clock.

The score includes correct trials, accuracy, incorrect responses, and median reaction time for correct responses. Only completed rounds reach the save operation. Reaction submissions use the device's current date, rather than the date selected on the athlete schedule.

## What the demo verified and current limits

The recorded walkthrough verified that December 1 wellness and swim practice submissions were saved through the athlete app and appeared in the coach's Entries screen. It also verified a completed 20-trial reaction round, the saved result after refreshing athlete trends, and logout/login on both devices with remembered credentials.

The current staff state loader deliberately skips reaction-history reads, and the coach interface does not display reaction results. The recorded reaction result therefore appears only on the athlete side and is dated December 2. Coach tools, lift submission, localization, and other listed capabilities are supported by the inspected implementation, but were not all exercised end to end in this recording.

## Source references

- [Project README](../README.md)
- [Configuration](configuration.md)
- [API contract](../app/src/main/java/com/aborsato/swimtrack/data/SwimTrackApi.kt)
- [Shared application ViewModel](../app/src/main/java/com/aborsato/swimtrack/ui/app/AppViewModel.kt)
- [Reaction ViewModel](../app/src/main/java/com/aborsato/swimtrack/reaction/ReactionViewModel.kt)
- [Credential storage](../app/src/main/java/com/aborsato/swimtrack/auth/CredentialsStore.kt)
