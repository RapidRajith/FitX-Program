-- FitX-Program: Phase 1 Normalized Schema
-- Hierarchy: Admin (Fitness Influencer) -> Coaches -> Clients (with unique Client ID)
-- Supports 1-on-1 sessions, 4/8/12-week plans, daily gym training uploads, and daily food intake uploads.

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. Admins (Fitness Influencers running the program)
CREATE TABLE IF NOT EXISTS public.admins (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    auth_user_id UUID UNIQUE NOT NULL,
    full_name TEXT NOT NULL,
    brand_name TEXT NOT NULL,
    email TEXT UNIQUE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. Coaches working under an Admin
CREATE TABLE IF NOT EXISTS public.coaches (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    admin_id UUID NOT NULL REFERENCES public.admins(id) ON DELETE CASCADE,
    auth_user_id UUID UNIQUE NOT NULL,
    full_name TEXT NOT NULL,
    specialty TEXT NOT NULL DEFAULT 'Personal Training',
    email TEXT UNIQUE NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (id, admin_id)
);

-- 3. Clients assigned to a Coach under an Admin (each with a unique client_code)
CREATE TABLE IF NOT EXISTS public.clients (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    admin_id UUID NOT NULL,
    coach_id UUID NOT NULL,
    auth_user_id UUID UNIQUE NOT NULL,
    client_code TEXT UNIQUE NOT NULL, -- e.g., 'FX-CL-1001'
    full_name TEXT NOT NULL,
    goal TEXT NOT NULL,
    requirements_notes TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    FOREIGN KEY (coach_id, admin_id) REFERENCES public.coaches(id, admin_id) ON DELETE RESTRICT
);

-- 4. Structured 4 / 8 / 12-Week Training Plans assigned by Coaches to Clients
CREATE TABLE IF NOT EXISTS public.training_plans (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    coach_id UUID NOT NULL REFERENCES public.coaches(id) ON DELETE CASCADE,
    client_id UUID NOT NULL REFERENCES public.clients(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    duration_weeks INTEGER NOT NULL CHECK (duration_weeks IN (4, 8, 12)),
    start_date DATE NOT NULL DEFAULT CURRENT_DATE,
    goal_focus TEXT NOT NULL DEFAULT '',
    status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('draft', 'active', 'completed', 'paused')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 5. Plan Days inside a 4 / 8 / 12-Week Plan
CREATE TABLE IF NOT EXISTS public.plan_days (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    plan_id UUID NOT NULL REFERENCES public.training_plans(id) ON DELETE CASCADE,
    week_number INTEGER NOT NULL CHECK (week_number BETWEEN 1 AND 12),
    day_number INTEGER NOT NULL CHECK (day_number BETWEEN 1 AND 7),
    title TEXT NOT NULL,
    workout_summary TEXT NOT NULL DEFAULT '',
    target_calories INTEGER,
    target_protein_g INTEGER,
    is_rest_day BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (plan_id, week_number, day_number)
);

-- 6. 1-on-1 Coaching Sessions scheduled by Coaches for Client requirements
CREATE TABLE IF NOT EXISTS public.one_on_one_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    coach_id UUID NOT NULL REFERENCES public.coaches(id) ON DELETE CASCADE,
    client_id UUID NOT NULL REFERENCES public.clients(id) ON DELETE CASCADE,
    scheduled_at TIMESTAMPTZ NOT NULL,
    duration_minutes INTEGER NOT NULL DEFAULT 45 CHECK (duration_minutes > 0),
    focus_topic TEXT NOT NULL,
    client_requirements TEXT NOT NULL DEFAULT '',
    meeting_location TEXT NOT NULL DEFAULT 'In-App Video / Gym Floor',
    status TEXT NOT NULL DEFAULT 'scheduled' CHECK (status IN ('scheduled', 'completed', 'canceled')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 7. Daily Gym Training Session Uploads
CREATE TABLE IF NOT EXISTS public.daily_gym_uploads (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    client_id UUID NOT NULL REFERENCES public.clients(id) ON DELETE CASCADE,
    plan_day_id UUID REFERENCES public.plan_days(id) ON DELETE SET NULL,
    session_date DATE NOT NULL DEFAULT CURRENT_DATE,
    workout_title TEXT NOT NULL,
    exercises_summary TEXT NOT NULL,
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes > 0),
    effort_rpe INTEGER CHECK (effort_rpe BETWEEN 1 AND 10),
    media_url TEXT,
    notes TEXT NOT NULL DEFAULT '',
    coach_feedback TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 8. Daily Food Intake Uploads
CREATE TABLE IF NOT EXISTS public.daily_food_uploads (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    client_id UUID NOT NULL REFERENCES public.clients(id) ON DELETE CASCADE,
    log_date DATE NOT NULL DEFAULT CURRENT_DATE,
    meal_type TEXT NOT NULL CHECK (meal_type IN ('breakfast', 'lunch', 'dinner', 'snack')),
    food_items TEXT NOT NULL,
    calories INTEGER NOT NULL CHECK (calories >= 0),
    protein_g INTEGER NOT NULL DEFAULT 0 CHECK (protein_g >= 0),
    carbs_g INTEGER NOT NULL DEFAULT 0 CHECK (carbs_g >= 0),
    fats_g INTEGER NOT NULL DEFAULT 0 CHECK (fats_g >= 0),
    water_liters NUMERIC(4,2) NOT NULL DEFAULT 0.0,
    photo_url TEXT,
    notes TEXT NOT NULL DEFAULT '',
    coach_feedback TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Helpful Indexes
CREATE INDEX IF NOT EXISTS idx_coaches_admin_id ON public.coaches(admin_id);
CREATE INDEX IF NOT EXISTS idx_clients_coach_id ON public.clients(coach_id);
CREATE INDEX IF NOT EXISTS idx_clients_admin_id ON public.clients(admin_id);
CREATE INDEX IF NOT EXISTS idx_plans_client_id ON public.training_plans(client_id);
CREATE INDEX IF NOT EXISTS idx_sessions_coach_client ON public.one_on_one_sessions(coach_id, client_id, scheduled_at);
CREATE INDEX IF NOT EXISTS idx_gym_uploads_client_date ON public.daily_gym_uploads(client_id, session_date DESC);
CREATE INDEX IF NOT EXISTS idx_food_uploads_client_date ON public.daily_food_uploads(client_id, log_date DESC);
