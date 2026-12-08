# FitX-Program — Phased Implementation Plan (Kotlin Android + Supabase)

## 1. System Hierarchy & Domain Model

```text
Admin (Fitness Influencer)
 ├── manages Coaches (working under the Admin)
 │    └── manages Assigned Clients (each with a unique Client ID, e.g., FX-CL-1001)
 │         ├── 1-on-1 Coaching Sessions (scheduled by Coach per Client requirements)
 │         ├── Structured Training Plan (4, 8, or 12 weeks)
 │         └── Daily Uploads (Gym Training Session + Daily Food Intake)
```

### Core Roles & Responsibilities
1. **Admin (Fitness Influencer):** Runs the overall fitness program brand, onboards and manages coaches, oversees client rosters across coaches, and monitors program-wide adherence.
2. **Coach:** Operates under an Admin; manages a dedicated roster of personal training clients (identified by unique Client IDs); schedules 1-on-1 sessions tailored to client requirements; creates/assigns **4-, 8-, or 12-week training plans**; reviews daily gym and food logs.
3. **Client (Trainee):** Assigned to a Coach under an Admin with a unique **Client ID**; views their 4/8/12-week workout calendar and upcoming 1-on-1 sessions; uploads **daily gym training sessions** and **daily food intake** logs.

---

## 2. Phased Execution Plan

### Phase 1: Foundation, Database Schema & Kotlin Domain Layer
- **Database (`supabase/migrations/`):**
  - `0001_hierarchy_roles.sql`: Tables for `admins`, `coaches`, `clients` (with unique `client_code`), `one_on_one_sessions`, `training_plans` (`4`, `8`, or `12` weeks constraint), `plan_days`, `daily_gym_uploads`, and `daily_food_uploads`.
  - `0002_rls_policies.sql`: Strict Row-Level Security enforcing Admin $\rightarrow$ Coach $\rightarrow$ Client data isolation.
  - `seed.sql`: Sample Admin, Coaches, and Clients with Client IDs.
- **Android Project Scaffold (`apps/android/`):**
  - Gradle Kotlin DSL setup (`settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `app/build.gradle.kts`, `AndroidManifest.xml`).
  - Domain models (`Models.kt`), `FitXRepository`, and seeded `InMemoryFitXRepository`.

### Phase 2: Role-Based Jetpack Compose UI & Daily Uploads
- **Role Login (`RoleLoginScreen.kt`):** Instant role selection (Admin, Coach, Client by Client ID).
- **Admin Dashboard (`AdminDashboardScreen.kt`):** Manage coaches under the Fitness Influencer and monitor assigned clients.
- **Coach Workspace (`CoachDashboardScreen.kt`):** Manage assigned clients, schedule **1-on-1 sessions**, assign **4/8/12-week plans**, and inspect daily uploads.
- **Client Portal (`ClientHomeScreen.kt` & `DailyUploadScreen.kt`):** View Client ID, Coach, 1-on-1 sessions, active 4/8/12-week plan, and upload **daily gym training sessions** and **daily food intake**.
- **Unit Tests (`FitXRepositoryTest.kt`):** Verify hierarchy queries, 4/8/12-week constraints, 1-on-1 scheduling, and daily upload persistence.

### Phase 3: Live Supabase Backend, Auth & Media Upload
- Implement `SupabaseFitXRepository` using `supabase-kt` (Auth, PostgREST, Storage).
- Connect Android photo/video picker (`PickVisualMedia`) to upload gym session clips and meal photos.
- Add push notifications (FCM) for upcoming 1-on-1 sessions and coach feedback.

### Phase 4: Offline-First Sync, Analytics & Polish
- Persist workout & food uploads locally via Room (SQLite) + WorkManager sync queue.
- Add macro summary charts, PR history, and timestamp-based rest timers (`targetEndTime - System.currentTimeMillis()`).
