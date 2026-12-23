# FitX Program

A coaching-hierarchy fitness platform where an **Admin (Fitness Influencer)** runs the program, manages **Coaches** working under them, and each Coach manages assigned **Clients** (identified by unique **Client IDs** such as `FX-CL-1001`) with **1-on-1 coaching sessions**, **4 / 8 / 12-week training plans**, and **daily gym training & food intake uploads**.

## Documentation

* [Implementation Plan](./docs/implementation_plan.md)
* [Project Overview & Architecture](./project_overview_architecture.md)
* [Product Requirements Document (PRD)](./product_requirements_document_prd.md)

## Run the website

From the repository root, run the following with Node.js 22 LTS installed.

```powershell
cd apps/web
npm.cmd ci
Copy-Item .env.example .env.local
npm.cmd run dev
```

Set `VITE_SUPABASE_URL` and `VITE_SUPABASE_PUBLISHABLE_KEY` in `.env.local` before starting Vite to enable sign-in with existing FitX accounts. Open [the local website](http://localhost:5173). The site opens in demo mode for preview and uses the existing Supabase schema, accounts, and role policies after sign-in.

The client dashboard shows a 12-week workout calendar. Each filled dot represents a day with at least one logged gym session. Select a dot to see the workouts logged that day.

Run `npm.cmd run build` to produce the static website in `apps/web/dist`.

---

## Current Implemented Structure (Phases 1 & 2)

```text
FitX-Program/
├── .gitignore
├── README.md
├── product_requirements_document_prd.md
├── project_overview_architecture.md
├── docs/
│   └── implementation_plan.md                  # 4-phase execution plan (Admin -> Coach -> Client)
│
├── scripts/
│   └── verify_schema_and_flows.py            # Local Python + SQLite verification suite
│
├── supabase/                                   # PostgreSQL schema, storage & Row-Level Security
│   ├── migrations/
│   │   ├── 0001_hierarchy_roles.sql            # admins, coaches, clients, plans (4/8/12w), 1-on-1s, daily uploads
│   │   ├── 0002_rls_policies.sql               # Role-isolated RLS policies
│   │   └── 0003_storage_and_views.sql          # Storage buckets, storage RLS & daily_macro_summary view
│   └── seed.sql                                # Sample Influencer Admin, Coaches, Clients & logs
│
└── apps/
    └── android/                                # Kotlin + Jetpack Compose Android app
        ├── settings.gradle.kts
        ├── build.gradle.kts
        ├── gradle.properties
        ├── gradle/libs.versions.toml
        └── app/
            ├── build.gradle.kts
            ├── proguard-rules.pro
            └── src/
                ├── main/
                │   ├── AndroidManifest.xml
                │   ├── res/values/
                │   │   ├── strings.xml
                │   │   └── themes.xml
                │   └── java/com/fitx/program/
                │       ├── MainActivity.kt
                │       ├── domain/
                │       │   ├── model/Models.kt                 # Hierarchy, 4/8/12w plans, 1-on-1s, gym & food logs
                │       │   ├── repository/FitXRepository.kt    # Repository interface
                │       │   └── usecase/
                │       │       ├── MacroSummaryCalculator.kt   # Daily calorie/macro/water aggregation
                │       │       └── RestTimerState.kt           # Timestamp-based background-resilient rest timer
                │       ├── data/
                │       │   ├── local/
                │       │   │   ├── FitXDatabase.kt             # Device-local SQLite storage
                │       │   │   ├── InMemoryFitXRepository.kt   # Local coaching flows with demo seed data
                │       │   │   └── OfflineUploadQueue.kt       # Offline-first gym/food sync queue
                │       │   └── remote/
                │       │       ├── SupabaseConfig.kt           # Phase 3 Supabase config & bucket/table constants
                │       │       └── SupabaseDtoMappers.kt       # PostgreSQL DTOs & domain mappers
                │       └── ui/
                │           ├── FitXViewModel.kt
                │           ├── theme/Theme.kt
                │           ├── navigation/FitXNavHost.kt
                │           └── screens/
                │               ├── auth/RoleLoginScreen.kt     # Admin, Coach, or Client ID login
                │               ├── admin/AdminDashboardScreen.kt
                │               ├── coach/CoachDashboardScreen.kt
                │               └── client/
                │                   ├── ClientHomeScreen.kt
                │                   └── DailyUploadScreen.kt    # Daily gym session & daily food intake upload
                └── test/java/com/fitx/program/
                    ├── FitXRepositoryTest.kt                   # JUnit tests for hierarchy, plans & daily logs
                    └── FitXDomainLogicTest.kt                  # Unit tests for macros, rest timer, queue & DTOs
```

---

## Opening & Running in Android Studio (Once Installed)

1. Install **Android Studio** (includes Android SDK + Gradle wrapper sync).
2. Open the folder `apps/android/` in Android Studio (`File -> Open -> FitX-Program/apps/android`).
3. Allow Gradle Sync to download dependencies from `gradle/libs.versions.toml` (requires Android SDK 35 + JDK 17/21).
4. Run unit tests (`FitXRepositoryTest`) or launch on an Android Emulator / device:
   - Log in as **Admin (Fitness Influencer)** to add coaches and assign clients (auto-generates unique `FX-CL-XXXX` Client IDs).
   - Log in as a **Coach** to schedule **1-on-1 sessions**, assign **4 / 8 / 12-week plans**, and review client uploads.
   - Log in as a **Client** (e.g., `FX-CL-1001`) to view plans/sessions and upload **daily gym training** and **daily food intake**.

The local demo creates a SQLite database on first launch and seeds it with demo records. Coaches, clients, plans, sessions, gym and food logs, and feedback stay available after the app restarts.

### Supabase coaching workspace

Apply the SQL files in `supabase/migrations/` in order. Create a user in Supabase Auth and link its user ID to an `admins.auth_user_id` profile. Add the project connection values to the ignored `apps/android/local.properties` file alongside the Android SDK settings:

```properties
supabase.url=https://your-project-ref.supabase.co
supabase.publishableKey=sb_publishable_your_key
```

Rebuild the app to enable **FitX sign-in**. The signed-in account's role determines its workspace. Admins can add coaches and clients, coaches can assign plans, schedule sessions, and give feedback, and clients can submit gym and food logs. **Refresh** fetches records saved on other devices.

New coach and client roster entries initially have an empty `auth_user_id`. To activate sign-in, create or invite the person under **Authentication → Users**, then copy that user's UID to the matching row's `auth_user_id` in **Table Editor**. Use the coach's email or the client's generated Client ID to locate the correct row. Coaches and clients then sign in using their Supabase email and password.

Clients can attach a workout photo or video or a meal photo from Android’s photo picker. Each attachment can be up to 20 MB. The files are stored in private Supabase buckets, and clients and assigned coaches open them through short-lived links.

**Open local demo** opens the SQLite coaching workflows. Automatic offline sync is still pending.
