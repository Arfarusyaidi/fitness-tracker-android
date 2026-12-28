# Fitness Tracker Android (`fitness-tracker-android`)

![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white)
![Min SDK](https://img.shields.io/badge/minSdk-26-3DDC84?logo=android&logoColor=white)
![Room](https://img.shields.io/badge/Room-2.8.4-4285F4)
![Retrofit](https://img.shields.io/badge/Retrofit-2.11.0-48B983)
![License](https://img.shields.io/badge/License-MIT-blue.svg)

An Android fitness-tracking application built with **Kotlin**, **Room**, **Retrofit 2**, **WorkManager**, and custom Canvas views for UTeM coursework (**BITP3453 — Mobile Application Development**).

> **Disclaimer:** This is an **educational, unaffiliated** fitness tracker inspired by Garmin Connect (some UI strings reference "Garmin Connect" and "Forerunner 965" as part of the original lab prototype). It is not affiliated with, endorsed by, or connected to Garmin Ltd.

## Features

- **Activity Dashboard (`DashboardFragment`)** — Displays daily metrics using custom views (`CircularGaugeView`, `HeartRateSparklineView`) and a swipeable focus card (`InFocusPagerAdapter`).
- **Workout Logging & Local Persistence (`ActivityListFragment`, `WorkoutRepository`)** — Add, edit, filter, search, favorite, and swipe-to-delete workouts (`SwipeGestureCallback`, `WorkoutSheetsHelper`) persisted locally in **Room (`AppDatabase`, v3)** via KSP.
- **Exercise Coach via REST API (`CoachFragment`, `CoachViewModel`)** — Fetches exercise categories and guides from the public **[wger Workout Manager REST API v2](https://wger.de/api/v2/)** (no API key required) using Retrofit `2.11.0`, OkHttp logging, Gson, and Coil `2.7.0`.
- **Calendar & History (`CalendarFragment`, `CalendarDayAdapter`)** — Browse logged workouts across dates.
- **Background Watch Sync (`SyncWorker`, `WatchSyncService`)** — Simulated device sync powered by **WorkManager** with status notifications (`NotificationHelper`).
- **Local Login & Storage Management (`LoginActivity`, `SharedPrefActivity`, `MoreFragment`)** — MVVM login form validation and `SharedPreferences` session management.

## Architecture Overview

```mermaid
flowchart TD
    UI["UI Layer (Activities, Fragments & Custom Views)"] --> VM["ViewModels (WorkoutViewModel, CoachViewModel, LoginViewModel)"]
    VM --> REPO["Repositories (WorkoutRepository, FitnessTutorRepository, LoginRepository)"]
    REPO --> ROOM["Room Database (AppDatabase / WorkoutDao)"]
    REPO --> API["RetrofitClient -> wger REST API v2"]
    UI --> WM["WorkManager (SyncWorker / WatchSyncService)"]
    WM --> NOTIF["NotificationHelper"]
```

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| Language | Kotlin (Java 11 bytecode target) |
| SDK Levels | `minSdk 26` · `compileSdk 37` · `targetSdk 37` |
| UI | ViewBinding, Material Components, Navigation (`2.8.5`), RecyclerView, ConstraintLayout, Compose BOM |
| Local DB | Room `2.8.4` (`room-runtime`, `room-ktx`, KSP) + `SharedPreferences` |
| Networking | Retrofit `2.11.0`, Gson converter, OkHttp `4.12.0`, Coil `2.7.0` |
| Background Work | WorkManager `2.10.0` |
| Testing | JUnit 4, Espresso, Compose UI Test |

## Project Structure

```text
app/src/
├── main/java/com/example/lab3_ui/
│   ├── data/
│   │   ├── db/            # Room entity, DAO, AppDatabase, WorkoutViewModel
│   │   ├── model/         # LoggedInUser model
│   │   └── remote/        # RetrofitClient, WgerApiService, DTOs, FitnessTutorRepository
│   ├── ui/
│   │   ├── coach/         # CoachFragment, CoachViewModel, ExerciseGuideAdapter
│   │   ├── login/         # LoginActivity, LoginViewModel & form state
│   │   ├── theme/         # Material 3 Compose theme tokens
│   │   └── views/         # CircularGaugeView, HeartRateSparklineView
│   ├── DashboardFragment.kt
│   ├── ActivityListFragment.kt
│   ├── CalendarFragment.kt
│   ├── MoreFragment.kt
│   ├── SyncWorker.kt
│   ├── WatchSyncService.kt
│   └── MainActivity.kt
└── test/java/com/example/lab3_ui/
    ├── FitnessTutorTest.kt
    ├── LoginLogicTest.kt
    ├── WorkoutMetricsFormatterTest.kt
    └── ExampleUnitTest.kt
```

## Getting Started

1. Clone the repository:
   ```bash
   git clone https://github.com/Arfarusyaidi/fitness-tracker-android.git
   ```
2. Open the project folder in **Android Studio** and allow Gradle sync to finish.
3. Run the app on an Android emulator or physical device (API 26+). No API keys or `.env` setup is required — the Coach tab uses the public wger REST API v2.

## Running Unit Tests

```bash
# macOS / Linux
./gradlew testDebugUnitTest

# Windows
.\gradlew.bat testDebugUnitTest
```

## Screenshots

*Screenshots coming soon — place emulator captures under `docs/screenshots/`.*

## License

Released under the [MIT License](LICENSE).
