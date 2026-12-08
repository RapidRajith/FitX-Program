-- FitX-Program: Phase 1 Row-Level Security (RLS) Policies
-- Enforces strict isolation across Admin (Fitness Influencer) -> Coach -> Client.

ALTER TABLE public.admins ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.coaches ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.clients ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.training_plans ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.plan_days ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.one_on_one_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.daily_gym_uploads ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.daily_food_uploads ENABLE ROW LEVEL SECURITY;

-- Identity Helper Functions
CREATE OR REPLACE FUNCTION public.current_admin_id()
RETURNS UUID LANGUAGE SQL STABLE SECURITY DEFINER AS $$
    SELECT id FROM public.admins WHERE auth_user_id = auth.uid() LIMIT 1;
$$;

CREATE OR REPLACE FUNCTION public.current_coach_id()
RETURNS UUID LANGUAGE SQL STABLE SECURITY DEFINER AS $$
    SELECT id FROM public.coaches WHERE auth_user_id = auth.uid() AND is_active = TRUE LIMIT 1;
$$;

CREATE OR REPLACE FUNCTION public.current_client_id()
RETURNS UUID LANGUAGE SQL STABLE SECURITY DEFINER AS $$
    SELECT id FROM public.clients WHERE auth_user_id = auth.uid() LIMIT 1;
$$;

-- ADMINS: An Admin sees/updates only their own influencer record.
CREATE POLICY admins_self_access ON public.admins
    FOR ALL USING (auth_user_id = auth.uid());

-- COACHES: Admin manages coaches under them; Coach reads own profile.
CREATE POLICY coaches_admin_manage ON public.coaches
    FOR ALL USING (admin_id = public.current_admin_id());

CREATE POLICY coaches_self_read ON public.coaches
    FOR SELECT USING (auth_user_id = auth.uid());

-- CLIENTS: Admin oversees all clients under their program; Coach manages assigned clients; Client reads own profile.
CREATE POLICY clients_admin_manage ON public.clients
    FOR ALL USING (admin_id = public.current_admin_id());

CREATE POLICY clients_coach_manage ON public.clients
    FOR ALL USING (coach_id = public.current_coach_id());

CREATE POLICY clients_self_read ON public.clients
    FOR SELECT USING (auth_user_id = auth.uid());

-- TRAINING PLANS: Coach manages plans for their assigned clients; Admin reads all under their org; Client reads own plans.
CREATE POLICY plans_coach_manage ON public.training_plans
    FOR ALL USING (
        coach_id = public.current_coach_id()
        AND EXISTS (
            SELECT 1 FROM public.clients c
            WHERE c.id = training_plans.client_id AND c.coach_id = public.current_coach_id()
        )
    );

CREATE POLICY plans_admin_read ON public.training_plans
    FOR SELECT USING (
        EXISTS (
            SELECT 1 FROM public.clients c
            WHERE c.id = training_plans.client_id AND c.admin_id = public.current_admin_id()
        )
    );

CREATE POLICY plans_client_read ON public.training_plans
    FOR SELECT USING (client_id = public.current_client_id());

-- PLAN DAYS: Inherits visibility/mutation from parent training_plan.
CREATE POLICY plan_days_coach_manage ON public.plan_days
    FOR ALL USING (
        EXISTS (
            SELECT 1 FROM public.training_plans tp
            WHERE tp.id = plan_days.plan_id AND tp.coach_id = public.current_coach_id()
        )
    );

CREATE POLICY plan_days_client_read ON public.plan_days
    FOR SELECT USING (
        EXISTS (
            SELECT 1 FROM public.training_plans tp
            WHERE tp.id = plan_days.plan_id AND tp.client_id = public.current_client_id()
        )
    );

-- 1-ON-1 SESSIONS: Coach manages sessions for assigned clients; Client reads own sessions; Admin reads org sessions.
CREATE POLICY sessions_coach_manage ON public.one_on_one_sessions
    FOR ALL USING (
        coach_id = public.current_coach_id()
        AND EXISTS (
            SELECT 1 FROM public.clients c
            WHERE c.id = one_on_one_sessions.client_id AND c.coach_id = public.current_coach_id()
        )
    );

CREATE POLICY sessions_client_read ON public.one_on_one_sessions
    FOR SELECT USING (client_id = public.current_client_id());

CREATE POLICY sessions_admin_read ON public.one_on_one_sessions
    FOR SELECT USING (
        EXISTS (
            SELECT 1 FROM public.clients c
            WHERE c.id = one_on_one_sessions.client_id AND c.admin_id = public.current_admin_id()
        )
    );

-- DAILY GYM UPLOADS: Client inserts/reads/updates own uploads; Coach reads & adds feedback for assigned clients.
CREATE POLICY gym_uploads_client_rw ON public.daily_gym_uploads
    FOR ALL USING (client_id = public.current_client_id());

CREATE POLICY gym_uploads_coach_review ON public.daily_gym_uploads
    FOR SELECT USING (
        EXISTS (
            SELECT 1 FROM public.clients c
            WHERE c.id = daily_gym_uploads.client_id AND c.coach_id = public.current_coach_id()
        )
    );

CREATE POLICY gym_uploads_coach_feedback ON public.daily_gym_uploads
    FOR UPDATE USING (
        EXISTS (
            SELECT 1 FROM public.clients c
            WHERE c.id = daily_gym_uploads.client_id AND c.coach_id = public.current_coach_id()
        )
    );

-- DAILY FOOD UPLOADS: Client inserts/reads/updates own uploads; Coach reads & adds feedback for assigned clients.
CREATE POLICY food_uploads_client_rw ON public.daily_food_uploads
    FOR ALL USING (client_id = public.current_client_id());

CREATE POLICY food_uploads_coach_review ON public.daily_food_uploads
    FOR SELECT USING (
        EXISTS (
            SELECT 1 FROM public.clients c
            WHERE c.id = daily_food_uploads.client_id AND c.coach_id = public.current_coach_id()
        )
    );

CREATE POLICY food_uploads_coach_feedback ON public.daily_food_uploads
    FOR UPDATE USING (
        EXISTS (
            SELECT 1 FROM public.clients c
            WHERE c.id = daily_food_uploads.client_id AND c.coach_id = public.current_coach_id()
        )
    );
