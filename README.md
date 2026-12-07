# FitCreator (Fitness Influencer Platform)

A two-sided mobile marketplace connecting **Fitness Influencers (Creators)** with **Trainees (End Users)**. The platform combines structured multi-week workout programming, high-definition exercise video streaming, active session tracking, nutrition tools, and subscription monetization—built around three core roles (**Trainees**, **Influencers**, and **Admins**) with strict role-based access control and offline-first gym session reliability.

## Documentation

* [Project Overview & Architecture](./project_overview_architecture.md)
* [Product Requirements Document (PRD)](./product_requirements_document_prd.md)

---

## Tech Stack

| Layer | Technology Choice | Purpose |
| :--- | :--- | :--- |
| **Mobile Frontend** | React Native (Expo) + TypeScript | Single iOS/Android codebase, workout timer animations, and video/local storage plugins |
| **Backend & Database** | Supabase (PostgreSQL) | Relational data modeling and database-enforced Row-Level Security (RLS) |
| **Media Hosting** | Mux / Cloudflare Stream / AWS S3 + CloudFront | Adaptive bitrate video streaming for short exercise demonstration loops |
| **Payments (Sandbox)** | Stripe SDK (Test Mode) / RevenueCat | Subscription paywalls, webhooks, and simulated creator monetization |
| **Local Persistence** | SQLite / WatermelonDB + MMKV | Offline workout caching and queued set/rep logs in low-connectivity gyms |

---

## Project File Structure (Planned Architecture)

```text
FitX-Program/
├── README.md
├── docs/                                   # Architecture, requirements & academic deliverables
│   ├── project_overview_architecture.md    # Executive summary, stack, deliverables & roadmap
│   ├── product_requirements_document_prd.md# Functional & non-functional requirements (PRD)
│   ├── srs.md                              # Software Requirements Specification (Phase 1)
│   ├── erd/                                # Normalized relational schema diagrams
│   └── wireframes/                         # Trainee, Influencer, and Admin UI/UX flows
│
├── apps/
│   └── mobile/                             # React Native (Expo) cross-platform iOS/Android app
│       ├── app.config.ts                   # Expo config (permissions, notifications, Stripe scheme)
│       ├── package.json
│       ├── tsconfig.json
│       └── src/
│           ├── app/                        # Expo Router file-based navigation & role gating
│           │   ├── _layout.tsx             # Root providers (Auth, Query/Sync, Theme, Notifications)
│           │   ├── (auth)/                 # Login, registration, OAuth, and role selection
│           │   ├── (onboarding)/           # Trainee metrics/equipment wizard & Creator application
│           │   ├── (trainee)/              # Trainee role tabs & flows
│           │   │   ├── catalog/            # Program discovery, search, and goal/equipment filters
│           │   │   ├── calendar/           # Multi-week enrolled program schedule & offline downloads
│           │   │   ├── workout/[dayId].tsx # Active Workout Player (video loops, sets, rest timer)
│           │   │   ├── progress/           # Body metrics, 1RM/PR tracking, streaks & completion charts
│           │   │   ├── nutrition/          # Macro calculator, meal/water checklist & PDF meal guides
│           │   │   └── community/          # Program Q&A threads & progress photo check-ins
│           │   ├── (influencer)/           # Creator role tabs & flows
│           │   │   ├── builder/            # Drag-and-drop program builder (Weeks -> Days -> Exercises)
│           │   │   ├── library/            # Reusable Exercise Library (video uploads & form cues)
│           │   │   ├── nutrition/          # Macro targets, recipes & diet PDF attachments
│           │   │   ├── analytics/          # Completion rates, week drop-off & subscriber stats
│           │   │   └── monetization/       # Free/Paid pricing, broadcasts & Q&A moderation
│           │   └── (admin)/                # Admin moderation & operations portal
│           │       ├── verification/       # Influencer application & certification review
│           │       ├── moderation/         # Flagged Q&A/comments & media compliance queue
│           │       └── analytics/          # Active subscriptions, churn & simulated payout splits
│           │
│           ├── components/                 # Reusable UI primitives & domain components
│           │   ├── common/                 # Accessible buttons (>= 44x44dp touch targets), modals, badges
│           │   ├── workout/                # SetLoggerRow, RestTimerBar, ExerciseVideoLoop, SwapModal
│           │   ├── program/                # WeekDayAccordion, ExercisePrescriptionCard, PaywallGate
│           │   ├── charts/                 # Volume, PR progression, adherence & drop-off visualizations
│           │   └── nutrition/              # MacroRing, MealChecklistItem
│           │
│           ├── features/                   # Feature-scoped hooks, business logic & state
│           │   ├── auth/                   # Session management & role-based route guards
│           │   ├── workout-player/         # Background-resilient timer (targetEndTime - Date.now())
│           │   ├── analytics/              # PR/1RM calculations & streak aggregation
│           │   ├── nutrition/              # BMR/TDEE & macro calculation helpers
│           │   └── payments/               # Stripe Test Mode / RevenueCat checkout integration
│           │
│           ├── offline/                    # Offline-First Synchronization Engine
│           │   ├── db/                     # Local SQLite / WatermelonDB schema & migrations
│           │   ├── mmkv/                   # Fast key-value store (active timer state, user prefs)
│           │   ├── queue/                  # Offline Workout_Logs & Set_Logs mutation queue
│           │   ├── syncEngine.ts           # Connectivity listener, batch sync & timestamp conflict resolution
│           │   └── mediaCache.ts           # Pre-download manager for weekly workout metadata & video loops
│           │
│           ├── services/                   # External API & SDK clients
│           │   ├── supabase.ts             # Supabase client & typed database queries
│           │   ├── media.ts                # Mux / Cloudflare Stream / CloudFront signed playback URLs
│           │   └── notifications.ts        # Rest-timer completion alerts, reminders & broadcasts
│           │
│           ├── types/                      # Shared TypeScript interfaces & generated Supabase DB types
│           └── utils/                      # Formatting, validation & metric conversion helpers
│
├── supabase/                               # Backend, PostgreSQL schema, RBAC & Edge Functions
│   ├── config.toml
│   ├── migrations/                         # Normalized relational schema & RLS policies
│   │   ├── 0001_users_and_profiles.sql     # Users, Trainee_Profiles, Influencer_Profiles
│   │   ├── 0002_programs_and_exercises.sql # Exercise_Library, Programs, Program_Days, Program_Exercises
│   │   ├── 0003_logs_and_analytics.sql     # Workout_Logs, Set_Logs / User_Exercise_Logs
│   │   ├── 0004_subscriptions_qa.sql       # Subscriptions, nutrition guides, Q&A & moderation flags
│   │   └── 0005_rls_policies.sql           # RBAC policies (paid program gating, creator ownership)
│   ├── seed.sql                            # Sample exercises, programs & test roles for demo
│   └── functions/                          # Supabase Edge Functions (Deno/TypeScript)
│       ├── stripe-webhook/                 # Sandbox checkout & subscription lifecycle sync
│       ├── media-upload-token/             # Signed upload/playback tokens for Mux / Stream / S3
│       └── admin-payout-sim/               # Simulated creator revenue split calculations
│
└── tests/                                  # Automated verification (Phase 4 & CI)
    ├── unit/                               # PR math, macro calculator, timestamp timer & sync queue tests
    ├── integration/                        # Offline-to-online sync stress tests & Stripe webhook mocks
    └── rbac/                               # Negative RLS tests (e.g., unsubscribed 403/denied checks)
```

---

## Architecture-to-Folder Mapping

| Folder | Maps to Architecture Layer / Deliverable |
| :--- | :--- |
| `apps/mobile/src/app/(trainee\|influencer\|admin)/` | Strict role separation for **Trainees**, **Influencers**, and **Admins** |
| `apps/mobile/src/features/workout-player/` | **Background-Resilient State Management** (`targetEndTime - Date.now()` rest timers) |
| `apps/mobile/src/offline/` | **Offline-First Synchronization Engine** (SQLite/WatermelonDB + MMKV queue & video pre-caching) |
| `supabase/migrations/` | **Normalized Relational Data Modeling** & **RBAC / Row-Level Security (RLS)** |
| `supabase/functions/` | **Media Hosting** signed URLs (Mux/Stream/S3), **Stripe (Test Mode)** webhooks & simulated payouts |
| `tests/` | Unit coverage, offline sync stress tests, and negative **RBAC** policy verification |

---

## Phased Semester Roadmap

1. **Phase 1 (Weeks 1–3) — Requirements & Design:** SRS, ERD, UI/UX wireframes, repository setup, and Auth/RBAC implementation.
2. **Phase 2 (Weeks 4–7) — Core MVP:** Influencer program builder, Trainee program discovery/enrollment, and Active Workout Player with set/rep logging.
3. **Phase 3 (Weeks 8–10) — Engagement, Nutrition & Monetization:** Progress analytics dashboards, Stripe sandbox paywalls, macro/nutrition guides, and program Q&A threads.
4. **Phase 4 (Weeks 11–13) — Testing, Offline Sync & Polish:** Unit/integration testing, offline sync stress-testing, performance optimization, bug fixes, and final demo.
