# Fitness Influencer Platform — Project Overview & Architecture

## 1. Executive Summary
A two-sided mobile marketplace connecting **Fitness Influencers (Creators)** with **Trainees (End Users)**. The platform combines structured multi-week workout programming, high-definition exercise video streaming, active session tracking, and subscription monetization. Designed around three core roles—**Trainees**, **Influencers**, and **Admins**—the system enforces clean separation of concerns, strict role-based access control, and offline-first gym session reliability.

---

## 2. Core Feature Breakdown

| Module | Trainee (End User) Features | Influencer (Creator) Features |
| :--- | :--- | :--- |
| **Onboarding & Profiles** | Fitness goal setup (hypertrophy, weight loss, endurance), baseline metrics (weight, height, experience level), equipment availability filter. | Verified creator profile, bio, specialization tags, transformation gallery, social links, and program catalog. |
| **Program & Content Engine** | Browse/filter programs by goal, duration, and trainer; structured multi-week calendar view; offline workout caching. | Drag-and-drop program builder (weeks $\rightarrow$ days $\rightarrow$ exercises), video upload/embedding, set/rep/rest prescription templates. |
| **Active Workout Player** | Step-by-step exercise video loops, built-in rest timers, weight/rep logging per set, exercise swap suggestions. | Form-cue annotations, audio voiceover prompts, progressive overload notes. |
| **Progress & Analytics** | Body weight/measurement logs, personal record (PR) tracking, streak counters, completion rate charts. | Program completion metrics, drop-off point analytics (which week users quit), subscriber engagement stats. |
| **Nutrition & Coaching** | Macro calculator, daily meal/water checklist, downloadable PDF meal guides. | Macro targets per program, recipe posts, custom diet plan attachments. |
| **Community & Monetization** | Program-specific Q&A threads, progress photo check-ins, tiered subscriptions (Free vs. Pro/Creator Pass). | Paywall configuration (one-time program purchase vs. monthly subscription), announcement broadcasts, Q&A moderation. |

### Admin Capabilities
* **Creator Verification:** Review and approve influencer applications and certifications.
* **Content Moderation:** Flagged comment/post review and media compliance checks.
* **Platform Analytics & Payouts:** Monitor active subscriptions, churn metrics, and simulated creator revenue splits.

---

## 3. Recommended Tech Stack

| Layer | Technology Choice | Justification |
| :--- | :--- | :--- |
| **Mobile Frontend** | **React Native (Expo)** or **Flutter** | Single codebase for iOS/Android, rich animation libraries for workout timers, and robust local storage/video playback plugins. |
| **Backend & Database** | **Supabase (PostgreSQL)** or **Firebase** | Supabase provides strong relational modeling (Users $\rightarrow$ Subscriptions $\rightarrow$ Programs $\rightarrow$ Workout Logs) and built-in Row-Level Security (RLS). |
| **Media Hosting** | **Mux**, **Cloudflare Stream**, or **AWS S3 + CloudFront** | Adaptive bitrate video streaming ensures short exercise demonstration loops load instantaneously on weak cellular networks. |
| **Payments (Sandbox)** | **Stripe SDK (Test Mode)** or **RevenueCat** | Enables realistic testing of subscription paywalls, webhooks, and creator monetization workflows without real financial transactions. |
| **Local Persistence** | **SQLite / WatermelonDB / MMKV** | Supports offline caching of active workouts and queues set/rep logs when gym Wi-Fi/cellular drops. |

---

## 4. Key Software Engineering Deliverables

To maximize academic evaluation on software architecture and engineering rigor, the implementation and documentation should highlight:

1. **Normalized Relational Data Modeling:** Clean entity relationships separating reusable `Exercise_Library` items from `Program_Exercises` (prescribed sets/reps) and `User_Exercise_Logs` (actual performance), enabling cross-program strength progression analytics.
2. **Role-Based Access Control (RBAC) & Row-Level Security:** Database-enforced policies ensuring Trainees can only query paid program schedules if an active subscription record exists, and Creators can only mutate their own programs.
3. **Offline-First Synchronization Engine:** Local queue mechanism that writes workout logs locally during active sessions and reconciles timestamps/records with the cloud database upon reconnection.
4. **Background-Resilient State Management:** Timestamp-based rest timers (`targetEndTime - Date.now()`) rather than simple `setInterval` ticks, ensuring timers remain accurate when the user locks their phone or switches apps mid-set.

---

## 5. Phased Semester Roadmap

* **Phase 1 (Weeks 1–3): Requirements & Design** — Software Requirements Specification (SRS), Entity-Relationship Diagrams (ERD), UI/UX wireframes, repository setup, and Auth/RBAC implementation.
* **Phase 2 (Weeks 4–7): Core MVP** — Influencer program builder, Trainee program discovery/enrollment, and the Active Workout Player with set/rep logging.
* **Phase 3 (Weeks 8–10): Engagement, Nutrition & Monetization** — Progress analytics dashboards, Stripe sandbox paywalls, macro/nutrition guides, and program Q&A threads.
* **Phase 4 (Weeks 11–13): Testing, Offline Sync & Polish** — Unit/integration testing, offline sync stress-testing, performance optimization, bug fixes, and final presentation demo.