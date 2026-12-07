
# Product Requirements Document (PRD)
**Project Name:** FitCreator (Fitness Influencer Mobile Platform)  
**Document Version:** 1.0  
**Target Platform:** iOS & Android (Cross-Platform Mobile Application)  

---

## 1. Product Vision & Objectives
**Vision:** Empower fitness influencers to package, monetize, and deliver interactive training programs while giving trainees an intuitive, offline-capable gym companion that tracks progressive overload and nutrition.

**Core Objectives:**
1. Provide creators with a structured authoring tool to publish multi-week fitness and nutrition programs.
2. Deliver a distraction-free, real-time workout execution interface for trainees.
3. Enforce secure subscription gating and role-based access control across all data endpoints.
4. Ensure uninterrupted workout logging in low-connectivity gym environments.

---

## 2. User Personas & Roles
* **Trainee (Standard User):** Seeks structured workout plans from trusted fitness influencers, logs weights/reps at the gym, tracks body metrics, and interacts in program Q&As.
* **Influencer (Creator):** Verified fitness coach who builds multi-week workout routines, uploads exercise demonstration videos, sets macro guidelines, and monetizes programs.
* **Administrator:** Platform moderator who verifies creator accounts, oversees reported community content, and monitors system health.

---

## 3. Core Database Entities (High-Level Schema)
* `Users`: `id`, `email`, `role` (`trainee`, `influencer`, `admin`), `full_name`, `avatar_url`, `created_at`
* `Trainee_Profiles`: `user_id`, `goal`, `experience_level`, `weight_kg`, `height_cm`, `available_equipment[]`
* `Influencer_Profiles`: `user_id`, `bio`, `specialties[]`, `is_verified`, `social_links`
* `Programs`: `id`, `influencer_id`, `title`, `description`, `duration_weeks`, `difficulty`, `price_cents`, `billing_type` (`one_time`, `subscription`), `is_published`
* `Program_Days`: `id`, `program_id`, `week_number`, `day_number`, `title`, `is_rest_day`
* `Exercises`: `id`, `influencer_id`, `name`, `muscle_group`, `video_url`, `form_cues`
* `Day_Exercises`: `id`, `program_day_id`, `exercise_id`, `order_index`, `target_sets`, `target_reps`, `rest_seconds`, `notes`
* `Subscriptions`: `id`, `trainee_id`, `program_id`, `status` (`active`, `expired`, `canceled`), `expires_at`
* `Workout_Logs`: `id`, `trainee_id`, `program_day_id`, `started_at`, `completed_at`, `sync_status`
* `Set_Logs`: `id`, `workout_log_id`, `day_exercise_id`, `set_number`, `weight_kg`, `reps_completed`, `rpe`

---

## 4. Phased Functional Requirements

### Phase 1: Foundation, Auth & System Architecture (Weeks 1–3)
**Goal:** Establish project infrastructure, database schema, authentication, and role-based onboarding.

* **FR-1.1 User Registration & Login:** Users shall register and authenticate via email/password and OAuth (Google/Apple) with persistent session tokens.
* **FR-1.2 Role Selection & Onboarding:**
  * Trainees shall complete an onboarding wizard capturing primary fitness goal, experience level, body metrics, and equipment access.
  * Influencers shall submit a creator profile setup including bio, certifications, and social handles (pending Admin verification).
* **FR-1.3 Role-Based Access Control (RBAC):** Database row-level security policies shall prevent unauthorized read/write operations across `trainee`, `influencer`, and `admin` roles.
* **FR-1.4 Admin Verification Portal (Basic):** Admins shall have a dedicated view to approve or reject pending Influencer profiles.

### Phase 2: Core MVP — Program Builder & Active Workout Player (Weeks 4–7)
**Goal:** Deliver the end-to-end core loop: Creator publishes a program $\rightarrow$ Trainee enrolls $\rightarrow$ Trainee executes and logs a workout.

* **FR-2.1 Exercise Video Library (Influencer):** Influencers shall upload short vertical/square demonstration videos (MP4, max 60s) with muscle group tags and text form cues.
* **FR-2.2 Multi-Week Program Builder (Influencer):** Influencers shall create programs organized by `Weeks` $\rightarrow$ `Days`, assigning exercises with prescribed `Sets`, `Rep Ranges`, `Rest Duration`, and `Tempo/Notes`.
* **FR-2.3 Program Discovery & Catalog (Trainee):** Trainees shall browse published programs with search and filters (Goal, Duration, Difficulty, Equipment).
* **FR-2.4 Program Enrollment & Calendar View (Trainee):** Enrolled trainees shall view a structured week-by-week calendar showing completed, upcoming, and rest days.
* **FR-2.5 Active Workout Player (Trainee):**
  * Display looping exercise demonstration video alongside target sets/reps and previous session history (e.g., *"Last time: 60kg $\times$ 10"*).
  * Allow real-time input of actual `Weight` and `Reps` per set with a single-tap completion checkbox.
  * Trigger an automatic countdown rest timer upon completing a set, with $+15\text{s} / -15\text{s}$ adjustments and audio/haptic alerts.
  * Provide an "Exercise Swap" modal suggesting alternative movements targeting the same muscle group.

### Phase 3: Engagement, Nutrition & Monetization (Weeks 8–10)
**Goal:** Add retention drivers, analytical feedback loops, nutrition tools, and subscription paywalls.

* **FR-3.1 Trainee Progress & PR Analytics:**
  * Auto-calculate Personal Records (1RM estimates and max weight lifted) per exercise.
  * Display line charts for body weight trends, weekly workout volume, and adherence streaks.
* **FR-3.2 Influencer Creator Dashboard:** Display total active subscribers, program completion rates, and week-by-week user drop-off metrics.
* **FR-3.3 Nutrition & Macro Module:**
  * Built-in BMR/TDEE macro calculator tailored to the trainee's onboarding metrics and active program goals.
  * Support for influencers to attach downloadable PDF meal guides and daily macro targets to programs.
* **FR-3.4 Monetization & Paywall Gating (Sandbox):**
  * Influencers can mark programs as `Free` or `Paid` (one-time unlock or monthly subscription).
  * Integrate Stripe Test Mode checkout sheet; restrict `Day_Exercises` API responses for paid programs unless an active `Subscriptions` record exists.
* **FR-3.5 Program Community Q&A:** Program-specific discussion threads where trainees can ask form/routine questions and influencers receive a highlighted "Creator" badge on replies.

### Phase 4: Offline Sync, Testing & Production Polish (Weeks 11–13)
**Goal:** Harden reliability for real-world gym usage and validate software quality through automated testing.

* **FR-4.1 Offline Workout Caching:** Trainees can pre-download an entire program week (metadata + compressed exercise video loops) to local device storage.
* **FR-4.2 Offline Log Queue & Conflict Resolution:** When offline, `Workout_Logs` and `Set_Logs` save to local SQLite/storage and automatically batch-sync to the backend when network connectivity is restored.
* **FR-4.3 Background Timer Resilience:** Rest timers shall calculate remaining time using system timestamps so lock-screen or background app switching does not drift or reset the countdown.
* **FR-4.4 Push Notifications:** Scheduled workout reminders, rest-timer completion alerts, and influencer announcement broadcasts.

---

## 5. Non-Functional Requirements (NFRs)

| Category | Requirement Specification |
| :--- | :--- |
| **Performance** | Exercise demonstration videos must begin playback within $< 1.5\text{ seconds}$ on a standard 4G connection via adaptive bitrate streaming or local pre-caching. |
| **Reliability & Offline** | 100% of active workout logging actions (logging sets, running timers) must function with zero network connectivity without data loss. |
| **Security** | All API traffic encrypted via TLS 1.3; media URLs signed or token-gated to prevent unauthorized scraping of paid influencer videos; passwords hashed via bcrypt/Argon2. |
| **Usability** | Active workout player controls (weight incrementers, set checkboxes, timer skip) must feature large touch targets ($\ge 44 \times 44\text{ dp}$) suitable for one-handed use during exercise. |
| **Maintainability** | Codebase structured with modular separation (UI components, state hooks, API service layer) with $\ge 70\%$ unit test coverage on workout logging, PR calculation, and offline sync logic. |

---

## 6. Acceptance Criteria & Definition of Done (Semester Demo)
A feature is considered complete when:
1. Code is merged into the main branch with zero critical linter or build errors.
2. Backend RBAC rules are verified via negative test cases (e.g., an unsubscribed user attempting to fetch paid workout days receives a `403 Forbidden` response).
3. End-to-end user flows work smoothly on both iOS and Android simulators/devices, including an airplane-mode workout logging demonstration.