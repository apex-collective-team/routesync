# RouteSync

RouteSync is an offline-first Android transit companion for commuters on the Vamanjoor corridor and connected city routes. It is built with Kotlin and Jetpack Compose.

## App preview

| Live route overview | Bus tracking |
| --- | --- |
| ![Route overview with multiple transit corridors](docs/images/image2.jpeg) | ![Live bus tracking on the RouteSync map](docs/images/image1.jpeg) |

| Driver operations | Fleet administration |
| --- | --- |
| ![Driver portal for publishing service alerts](docs/images/image8.jpeg) | ![Super admin fleet management portal](docs/images/image3.jpeg) |

## Highlights

- Browse locally stored routes, stops, buses, trips, and stop timetables without a network connection.
- See smart arrival windows, swap travel direction, save favourites, and schedule departure reminders.
- Explore routes and simulated live buses on an expandable OpenStreetMap view.
- Surface driver service alerts and optionally synchronize schedules through Firebase Firestore.
- Manage operations through driver, bus-admin, and super-admin portals.

## How it works

RouteSync ships with an initial transit catalog in `app/src/main/assets/seed_routes.json`. On first launch, the app imports this data into a local Room database, so route discovery and timetables are available even in Airplane Mode. Favourites and reminders remain on the device.

When Firebase is configured and a network is available, the app can check for newer schedules and receive driver alerts. Cloud synchronization augments the local experience; the commuter flow does not require an account or a persistent network connection.

## Main experiences

### Commuter app

- View upcoming buses and smart arrival windows for a selected route and direction.
- Switch between inbound and outbound services, inspect stop-level timetables, and save favourites.
- Track a simulated bus position on an expandable map.
- Create a departure reminder; RouteSync restores scheduled reminders after a device restart.
- Receive service-status information, including active driver alerts, when connectivity is available.

### Staff portals

- **Driver:** publish or clear operational alerts, such as a delay, breakdown, roadblock, or full bus.
- **Bus admin:** edit trip timings and publish a schedule update.
- **Super admin:** manage fleet records, staff accounts, corridor data, and initial cloud synchronization.

## Screens

<p align="center">
  <img src="docs/images/image6.jpeg" alt="Expanded RouteSync tracking map" width="30%" />
  <img src="docs/images/image7.jpeg" alt="Driver portal with available alert actions" width="30%" />
  <img src="docs/images/image5.jpeg" alt="Super admin corridor synchronization screen" width="30%" />
</p>

## Tech stack

- Kotlin, Jetpack Compose, and Material 3
- Room and DataStore for on-device storage
- OSMdroid for maps
- Firebase Firestore for optional schedule synchronization and live alerts

## Architecture

The app keeps its UI, domain logic, and data access separate:

```text
ui/        Compose screens, navigation, and view models
domain/    Transit models, arrival calculations, alarms, and tracking logic
data/      Room database, seed-data import, preferences, and Firestore sync
core/      Application configuration, dependency container, and shared utilities
```

`TransitConfig.kt` centralizes operational values such as the ±2.5-minute arrival window, reminder lead time, alert expiry, map defaults, and simulation interval. Branding strings and share-message copy are kept in `AppBranding.kt` and Android resources.

## Prerequisites

- Android Studio with an Android SDK that supports API 37
- JDK 11
- A Firebase project with Cloud Firestore enabled and its Android configuration file; the current Gradle configuration requires `app/google-services.json` to build

## Setup

1. Clone the repository and open it in Android Studio.
2. Register the Android package `com.apex.routesync` in your Firebase project and place the downloaded configuration file at `app/google-services.json`.
3. Build and run the debug app:

   ```powershell
   .\gradlew.bat :app:assembleDebug
   ```

4. Run the unit tests:

   ```powershell
   .\gradlew.bat :app:testDebugUnitTest
   ```

`app/google-services.json` is intentionally excluded from version control. The local transit catalog in `app/src/main/assets/seed_routes.json` lets the app operate offline from first launch.

## Firebase configuration

Firebase is used for optional Firestore synchronization and live alerts. Enable Cloud Firestore in the Firebase project associated with `com.apex.routesync`, then add the Android configuration file as described above. Do not commit that file or any other credentials.

The app is designed to retain its local catalog if Firebase is unavailable. This makes it possible to validate the core commuter experience without cloud connectivity after the project has been built.

## Permissions

RouteSync declares the following Android permissions:

- **Internet and network state:** used for optional Firestore sync and map tiles.
- **Notifications:** used for departure reminders on Android 13 and later.
- **Exact alarms and boot completed:** used to schedule reminders and restore them after a restart.

Users can continue browsing offline transit data if optional permissions are declined.

## Development workflow

Run the full local verification suite before opening a pull request:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

For a device or emulator, select the `app` run configuration in Android Studio or install the generated debug APK from `app/build/outputs/apk/debug/`.

## Customization

| What to change | Location |
| --- | --- |
| Transit catalog, routes, stops, and seeded staff data | `app/src/main/assets/seed_routes.json` |
| App name and UI text | `app/src/main/res/values/strings.xml` |
| Brand wording and share copy | `core/config/AppBranding.kt` |
| Colors and typography | `ui/theme/` |
| Arrival, reminder, alert, and map settings | `core/config/TransitConfig.kt` |

## Project structure

```text
app/
  src/main/java/com/example/routesync/  Application source
  src/main/assets/seed_routes.json      Initial offline transit catalog
  src/test/                             Unit tests
  src/androidTest/                      Instrumented tests
```

## Contributing

Keep changes focused, add or update tests for behavior changes, and run the verification command above before submitting a pull request. Do not include Firebase configuration files, keystores, local IDE settings, or generated build artifacts in commits.

## License

No license has been specified for this repository.
