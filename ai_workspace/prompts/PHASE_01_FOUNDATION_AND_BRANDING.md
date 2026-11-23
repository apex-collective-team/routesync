# Phase 01: Project Foundation, Gradle Setup & White-Label Config

## Objective
Configure all verified Gradle dependencies (without activating Google Services yet), establish the clean package architecture, set up Manual DI (`AppContainer`), and create the centralized White-Label Branding & Tuning configuration so the app compiles cleanly and displays a branded foundation screen.

## Agents to Use
- **Primary:** `ai_workspace/agents/01_LEAD_ARCHITECT.md`
- **Review:** `ai_workspace/agents/07_BUILD_QA_GATEKEEPER.md`

## Exact Deliverables & Logic
1. **Update `gradle/libs.versions.toml`:**
   - Keep `agp = "9.4.1"`, `kotlin = "2.4.21"`, `composeBom = "2026.11.01"`, `coreKtx = "1.19.1"`, `lifecycleRuntimeKtx = "2.11.1"`, `activityCompose = "1.13.0"`.
   - Add versions & libraries:
     - `ksp = "2.3.12"` (plugin `com.google.devtools.ksp`)
     - `room = "2.8.0"` (`androidx.room:room-runtime`, `androidx.room:room-ktx`, `androidx.room:room-compiler`)
     - `datastore = "1.3.0"` (`androidx.datastore:datastore-preferences`)
     - `navigationCompose = "2.10.2"` (`androidx.navigation:navigation-compose`)
     - `osmdroid = "6.1.20"` (`org.osmdroid:osmdroid-android`)
     - `firebaseBom = "35.2.0"` (`com.google.firebase:firebase-bom`, `com.google.firebase:firebase-firestore`)
     - `googleServices = "4.6.0"` (plugin `com.google.gms.google-services`)
     - `androidx-lifecycle-viewmodel-compose`, `androidx-lifecycle-runtime-compose` (`version.ref = "lifecycleRuntimeKtx"`)
     - `androidx-compose-material-icons-extended` (version via Compose BOM)
2. **Update Root `build.gradle.kts` & `app/build.gradle.kts`:**
   - Apply `ksp` plugin in `app/build.gradle.kts`.
   - Keep `alias(libs.plugins.google.services)` **commented out** in `app/build.gradle.kts` with a clear `// Enable in Phase 08 after adding app/google-services.json` comment.
   - Do NOT add any `repositories {}` block in `app/build.gradle.kts`.
3. **White-Label & Config Layer:**
   - Update `res/values/strings.xml` with `app_name` (`RouteSync`) and base UI strings.
   - Create `res/drawable/ic_brand_logo.xml` (clean vector transit/bus-route icon).
   - Create `core/config/AppBranding.kt` (tagline, corridor title, WhatsApp/share message formatter).
   - Create `core/config/TransitConfig.kt` (`ARRIVAL_WINDOW_HALF_SECONDS = 150L`, `DRIVER_ALERT_EXPIRY_MS = 90L * 60 * 1000`, `SIMULATION_TICK_MS = 2000L`, `DEFAULT_MAP_LAT = 12.9102`, `DEFAULT_MAP_LNG = 74.8986`, `DEFAULT_MAP_ZOOM = 13.5`, `MAP_COLLAPSED_HEIGHT_FRACTION = 0.40f`, `MAP_EXPANDED_HEIGHT_FRACTION = 0.88f`, `LOCAL_SEED_VERSION = 1L`).
   - Update `ui/theme/Color.kt` and `Theme.kt` with clean transit brand colors + semantic status colors (`StatusDeparted`, `StatusNextWindow`, `StatusDelayed`, `StatusUpcoming`).
4. **Application & Manual DI Skeleton:**
   - Create `core/di/AppContainer.kt` and `RouteSyncApplication.kt` (registered via `android:name=".RouteSyncApplication"` in `AndroidManifest.xml`).
   - Add baseline permissions to `AndroidManifest.xml`: `INTERNET`, `ACCESS_NETWORK_STATE`.
   - Create `ui/navigation/AppNavGraph.kt` and wire `MainActivity.kt` to show a clean branded landing scaffold confirming App Name, Logo, and Theme render cleanly.

## Edge Cases to Watch Out For
- Verify `compileSdk = 37` and `agp = "9.4.1"` remain untouched.
- Ensure no `firebase-*-ktx` dependencies are added.
- Ensure `RouteSyncApplication` does not crash if OSMdroid or Firebase aren't initialized yet.

## Build Check
Run in Android Studio Terminal:
```powershell
.\gradlew.bat :app:assembleDebug
```
Must finish with `BUILD SUCCESSFUL` and 0 errors.

## Phone / Emulator Verification Steps
1. Click **Run (`▶`)** in Android Studio to install on your phone/emulator.
2. Confirm the app launches immediately with zero crashes.
3. Confirm the top bar displays the **RouteSync** title and the custom vector logo (`ic_brand_logo`).
4. Test changing `app_name` in `strings.xml` temporarily (or inspect it) to verify the UI reads dynamically from resources, then keep it set to `RouteSync`.
5. Commit your milestone: `git commit -m "feat(phase-01): gradle setup, white-label config, and app foundation"`.
