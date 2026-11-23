# RouteSync — Simple Step-by-Step Build Guide

Welcome! This is your plain-English playbook for building **RouteSync** from start to finish using **Android Studio** + **Antigravity CLI**, with near-zero crashes and zero guesswork.

---

## 1. What Every Folder & File Does

Once you extract this workspace into your repo root (`D:\Sunil\Documents\routesync\`), here is what you have:

| File / Folder | What It Is For |
| :--- | :--- |
| **`GEMINI.md`** | Root auto-instruction file. Antigravity CLI reads this automatically so it knows our rules on every run. |
| **`.antigravity/config.md`** | Guardrails preventing the CLI from breaking AGP `9.4.1`, adding Hilt, or using removed Firebase `-ktx` libraries. |
| **`ai_workspace/MASTER_SYSTEM_PROMPT.md`** | The project constitution (locked versions, offline-first law, zero-login rule, white-label rule). |
| **`ai_workspace/ARCHITECTURE_AND_STRUCTURE.md`** | Complete folder tree, Room tables, Firestore layout, and edge-case checklist. |
| **`ai_workspace/agents/` (7 files)** | Specialized AI roles (Lead Architect, DB Agent, Engine Agent, Compose UI, OSMdroid Map, Firebase Portals, QA Gatekeeper). |
| **`ai_workspace/prompts/` (10 files)** | Exact phase-by-phase build prompts (`PHASE_01` through `PHASE_10`). Every phase compiles and runs on your phone! |
| **`ai_workspace/HOW_TO_BUILD_GUIDE.md`** | This guide. |

---

## 2. One-Time Setup Before Starting Phase 01

1. **Extract the Workspace:** Unzip `routesync_ai_workspace.zip` directly into `D:\Sunil\Documents\routesync\` so `GEMINI.md`, `.antigravity/`, and `ai_workspace/` sit right next to `app/` and `gradle/`.
2. **Push the Blueprint First (So Your Team Has It):**
   Open the **Terminal** inside Android Studio (`>_` icon at bottom-left) and run:
   ```powershell
   git add GEMINI.md .antigravity ai_workspace gradle/libs.versions.toml
   git commit -m "docs: add RouteSync architecture, AI agents, and phased build plan"
   git push origin master
   ```
   *(Tell your teammates to run `git pull origin master` and work on feature branches like `feat/phase-02-db`, `feat/phase-06-map`, etc.)*
3. **Connect Your Phone (or Emulator):**
   - Enable **Developer Options → USB Debugging** on your Android phone and plug it in via USB (faster and smoother than an emulator on ARM laptops!).

---

## 3. Exact Build Order (How to Run Every Phase)

Open Android Studio's built-in Terminal (`>_`), launch **Antigravity CLI**, and execute **ONE phase at a time** in strict order:

### The Golden Loop (Repeat for Phase 01 → Phase 10)
1. **Run the Phase Prompt in Antigravity CLI:**
   Give Antigravity CLI this exact short command (changing the phase number each time):
   > *"Read `ai_workspace/MASTER_SYSTEM_PROMPT.md`, `ai_workspace/ARCHITECTURE_AND_STRUCTURE.md`, the agent file(s) listed inside, and execute `ai_workspace/prompts/PHASE_01_FOUNDATION_AND_BRANDING.md` completely. Stop after running `./gradlew.bat :app:assembleDebug` cleanly."*
2. **Sync & Run in Android Studio:**
   - If Gradle files changed (Phase 01 and Phase 08), click **Sync Now** in Android Studio.
   - Click the green **Run (`▶`)** button to install on your phone.
3. **Follow That Phase's "Phone Verification Steps":**
   - Tap through every test listed at the bottom of that phase's `.md` file.
4. **Lock In Your Progress With Git:**
   - **ONLY after it works 100% on your phone**, commit your work:
     ```powershell
     git add .
     git commit -m "feat(phase-01): completed and tested on device"
     git push origin master
     ```
   - *Why?* If a future phase ever breaks something, `git checkout -- .` brings you back to a working app in 1 second!

### Quick Phase Sequence Checklist
- [ ] **Phase 01:** `PHASE_01_FOUNDATION_AND_BRANDING.md` *(Gradle + White-Label + App Shell)*
- [ ] **Phase 02:** `PHASE_02_OFFLINE_DB_AND_SEED_DATA.md` *(Room DB + 4 Vamanjoor Routes JSON)*
- [ ] **Phase 03:** `PHASE_03_ARRIVAL_ENGINE_AND_REPOSITORY.md` *(±2.5m Engine + Unit Tests)*
- [ ] **Phase 04:** `PHASE_04_COMMUTER_LIST_AND_STOP_TIMETABLE.md` *(Route Selector, Swap `⇅`, Bus Cards, Stop Timetable, Share)*
- [ ] **Phase 05:** `PHASE_05_ALARM_REMINDERS_AND_FAVOURITES.md` *(Favourites + Offline Alarms)*
- [ ] **Phase 06:** `PHASE_06_OSMDROID_EXPANDABLE_MAP_AND_PINS.md` *(Expandable 40%↔88% Map + Clickable Stop Pins)*
- [ ] **Phase 07:** `PHASE_07_SIMULATED_LIVE_TRACKING.md` *(Route Polyline + Moving Bus + `trackerHashId`)*
- [ ] **>>> MANUAL FIREBASE STEP (See Section 4 Below!) <<<**
- [ ] **Phase 08:** `PHASE_08_FIREBASE_SYNC_AND_DRIVER_ALERTS.md` *(Firestore Version Sync + Driver 90-Min Alerts)*
- [ ] **Phase 09:** `PHASE_09_ADMIN_PORTALS_AND_FLEET_CONTROL.md` *(Bus Admin Editor + Super Admin Fleet Control)*
- [ ] **Phase 10:** `PHASE_10_UX_POLISH_QA_AND_DEMO_READINESS.md` *(R8 Rules, Polish, 2-Phone Demo Rehearsal)*

---

## 4. One-Time Manual Steps (And Exact Timing)

You only have **ONE** manual cloud step in the entire project—and you do **NOT** need to do it until right before **Phase 08**:

### Before Starting Phase 08 (Firebase Setup — Takes 5 Minutes)
1. Go to [console.firebase.google.com](https://console.firebase.google.com) and click **Create a project** (Free **Spark Plan** is 100% enough!).
2. Click the **Android icon** to register your app:
   - **Android package name:** `com.example.routesync` *(must match `applicationId` in `app/build.gradle.kts` exactly!)*.
3. Download **`google-services.json`** and copy it into:
   `D:\Sunil\Documents\routesync\app\google-services.json`
4. In Firebase Console left sidebar, click **Build → Firestore Database → Create database** → choose a nearby region (e.g., `asia-south1` Mumbai) → start in **Test Mode** for your project demo.
5. Now run **Phase 08** in Antigravity CLI!

---

## 5. What To Do If a Small Bug or Build Error Pops Up

Do not panic or rewrite whole files! Follow this 3-step fix:
1. **Copy the exact red error** from Android Studio's **Build** tab or **Logcat** tab (filter Logcat by `RouteSync` or `AndroidRuntime`).
2. **Paste it straight into Antigravity CLI** with:
   > *"Keep all rules in `MASTER_SYSTEM_PROMPT.md`. Fix ONLY this exact error without changing unrelated files: [paste error]"*
3. If an edit ever gets messy, run `git status` and `git checkout -- <file>` (or `git reset --hard HEAD`) to snap back to your last clean phase commit instantly.

---

## 6. How to Change the App Name, Logo, or Rules Later (Rebranding in 2 Minutes)

Because everything is centralized by design, changing the brand never breaks code:

1. **Change App Name:** Edit `app_name` inside `app/src/main/res/values/strings.xml`.
2. **Change App Logo:** Replace `app/src/main/res/drawable/ic_brand_logo.xml` (and update launcher icon via Android Studio: Right-click `res/` → **New → Image Asset**).
3. **Change Tagline or WhatsApp Share Text:** Edit `app/src/main/java/com/example/routesync/core/config/AppBranding.kt`.
4. **Change Colors:** Edit `app/src/main/java/com/example/routesync/ui/theme/Color.kt`.
5. **Change Arrival Window (`±2.5 min`), Alert Expiry (`90 min`), or Simulation Speed:** Edit `app/src/main/java/com/example/routesync/core/config/TransitConfig.kt`.

Hit **Run (`▶`)** and your entire app updates cleanly everywhere!
