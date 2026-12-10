# Product Requirements Document (PRD)
**Project Name:** FitX-Program (Influencer Coaching & Personal Training Platform)  
**Document Version:** 2.0  
**Target Platform:** Android Native (Kotlin + Jetpack Compose) with Supabase (PostgreSQL + RLS + Storage)  

---

## 1. Product Vision & Objectives
**Vision:** Empower a Fitness Influencer (**Admin**) to scale their coaching business by managing a team of **Coaches**, where each Coach delivers structured **4 / 8 / 12-week plans**, personalized **1-on-1 sessions**, and daily accountability (**daily gym training & food intake uploads**) to assigned **Clients** identified by unique Client IDs.

**Core Objectives:**
1. Model a strict three-tier organizational hierarchy: **Admin (Fitness Influencer) $\rightarrow$ Coaches $\rightarrow$ Clients**.
2. Assign every Client a unique **Client ID** (e.g., `FX-CL-1001`) linked to their Coach and Admin.
3. Enable Coaches to schedule **1-on-1 coaching sessions** and prescribe **4-, 8-, or 12-week training plans** tailored to each Client's requirements.
4. Provide Clients with a dedicated **Daily Upload** workflow to submit daily **gym training sessions** (exercises, sets/reps/weights, duration, RPE, video/photo) and **daily food intake** (meal type, items, calories, macros, water, meal photo), with Coach feedback.
5. Enforce role-based data isolation via PostgreSQL Row-Level Security (RLS) and support offline-first reliability for gym environments.

---

## 2. User Personas & Role Hierarchy
* **Admin (Fitness Influencer):** Owns and runs the fitness program brand; onboards and manages Coaches working under them; assigns or reassigns Clients; monitors active 4/8/12-week plans and program-wide adherence.
* **Coach:** Works under an Admin; manages an assigned roster of personal training Clients; books **1-on-1 sessions** based on client requirements; creates and assigns **4 / 8 / 12-week plans**; reviews daily gym and food uploads and provides coaching feedback.
* **Client (Trainee):** Assigned to a Coach under an Admin with a unique **Client ID** (`FX-CL-XXXX`); signs in to view their active plan, upcoming 1-on-1 sessions, and coach feedback; uploads daily gym sessions and daily food intake.

---

## 3. Core Database Entities (PostgreSQL / Supabase)
* `admins`: `id`, `auth_user_id`, `full_name`, `brand_name`, `email`, `created_at`
* `coaches`: `id`, `admin_id`, `auth_user_id`, `full_name`, `specialty`, `email`, `is_active`, `created_at`
* `clients`: `id`, `admin_id`, `coach_id`, `auth_user_id`, `client_code` (unique, e.g., `FX-CL-1001`), `full_name`, `goal`, `requirements_notes`, `created_at`
* `training_plans`: `id`, `coach_id`, `client_id`, `title`, `duration_weeks` (`4 | 8 | 12`), `start_date`, `goal_focus`, `status`, `created_at`
* `plan_days`: `id`, `plan_id`, `week_number`, `day_number`, `title`, `workout_summary`, `target_calories`, `target_protein_g`, `is_rest_day`
* `one_on_one_sessions`: `id`, `coach_id`, `client_id`, `scheduled_at`, `duration_minutes`, `focus_topic`, `client_requirements`, `meeting_location`, `status`
* `daily_gym_uploads`: `id`, `client_id`, `plan_day_id`, `session_date`, `workout_title`, `exercises_summary`, `duration_minutes`, `effort_rpe`, `media_url`, `notes`, `coach_feedback`, `created_at`
* `daily_food_uploads`: `id`, `client_id`, `log_date`, `meal_type` (`breakfast | lunch | dinner | snack`), `food_items`, `calories`, `protein_g`, `carbs_g`, `fats_g`, `water_liters`, `photo_url`, `notes`, `coach_feedback`, `created_at`

---

## 4. Phased Functional Requirements

### Phase 1: Foundation, Hierarchy Schema & Domain Layer *(Implemented)*
* **FR-1.1 Role-Based Entry:** Users can authenticate/select their workspace by role (`Admin`, `Coach`, or `Client` via unique `client_code`).
* **FR-1.2 Admin Roster Management:** Admin can add Coaches under their brand and create/assign Clients with auto-generated unique Client IDs (`FX-CL-XXXX`).
* **FR-1.3 Row-Level Security (RLS):** Database policies isolate data so Admins see only their organization, Coaches access only their assigned Clients, and Clients access only their own plans, 1-on-1 sessions, and daily uploads.

### Phase 2: Core Coaching Flows & Daily Uploads *(Implemented locally in Kotlin/Compose)*
* **FR-2.1 4 / 8 / 12-Week Plan Assignment (Coach):** Coaches can create and assign structured `4`, `8`, or `12`-week training plans to any of their assigned Clients.
* **FR-2.2 1-on-1 Session Scheduling (Coach):** Coaches can schedule 1-on-1 coaching sessions specifying date/time, duration, focus topic, and client requirements.
* **FR-2.3 Client Portal:** Clients view their unique Client ID, assigned Coach, active 4/8/12-week plan progress, upcoming 1-on-1 sessions, and Coach feedback.
* **FR-2.4 Daily Gym Session Upload (Client):** Clients log workout title, exercises/sets/reps/weights summary, duration, RPE (1–10), optional video/photo attachment, and form-check notes.
* **FR-2.5 Daily Food Intake Upload (Client):** Clients log meal type (`Breakfast`, `Lunch`, `Dinner`, `Snack`), food items, calories, protein/carbs/fats (g), water intake (L), optional meal photo, and notes.
* **FR-2.6 Coach Review & Feedback:** Coaches inspect daily gym and food uploads from assigned Clients and save feedback per entry.

### Phase 3: Live Supabase Sync, Media Upload & Notifications *(In Preparation / Post-Android Studio)*
* **FR-3.1 Live Auth & PostgREST Sync:** Replace local `InMemoryFitXRepository` with `SupabaseFitXRepository` using `supabase-kt` Auth, PostgREST, and Storage.
* **FR-3.2 Media Attachments:** Integrate Android `PickVisualMedia` to upload workout clips (`gym-session-media` bucket) and meal photos (`daily-food-photos` bucket) with signed URL access.
* **FR-3.3 Daily Macro Aggregation & Reminders:** Automatically compute daily calorie/macro totals and notify Clients of upcoming 1-on-1 sessions and Coach feedback.

### Phase 4: Offline-First Queue, Timers & Analytics *(Planned)*
* **FR-4.1 Offline Upload Queue:** Persist daily gym and food uploads locally in Room/SQLite when gym connectivity drops and batch-sync upon reconnection.
* **FR-4.2 Background-Resilient Rest Timer:** Calculate remaining rest seconds via `targetEndTimeMillis - System.currentTimeMillis()` so lock-screen or background switching never drifts.
* **FR-4.3 Adherence & Progress Dashboards:** Show weekly workout completion, calorie/protein consistency, and client drop-off analytics for Coaches and Admins.

---

## 5. Non-Functional Requirements (NFRs)

| Category | Requirement Specification |
| :--- | :--- |
| **Security & RBAC** | Every PostgreSQL table enforces RLS (`admin_id`, `coach_id`, `client_id` scoping); Storage buckets restrict uploads/reads to the owning Client and their assigned Coach/Admin. |
| **Offline Reliability** | Clients must be able to queue daily gym sessions and meal logs offline without data loss and reconcile timestamps on reconnect. |
| **Usability** | Material 3 Jetpack Compose UI with clear role separation and accessible touch targets ($\ge 48 \times 48\text{ dp}$ on primary actions). |
| **Maintainability** | Clean separation across `domain/` (models, repository contract, pure use cases), `data/` (local/offline queue & remote DTOs), and `ui/` (Compose screens & ViewModel), with unit tests covering domain and repository logic. |

---

## 6. Acceptance Criteria & Definition of Done
1. Admin can add Coaches and assign Clients with unique `FX-CL-XXXX` Client IDs.
2. Coach sees only their assigned Clients, can assign `4`, `8`, or `12`-week plans, can book 1-on-1 sessions, and can leave feedback on daily uploads.
3. Client can log in via Client ID and submit both **Daily Gym Training** and **Daily Food Intake** uploads, with Coach feedback visible in their feed.
4. All schema constraints, RLS policies, and domain unit tests pass cleanly.
