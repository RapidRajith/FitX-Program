BEGIN;

-- Roster entries can be created before the account is linked by a project operator.
ALTER TABLE public.coaches ALTER COLUMN auth_user_id DROP NOT NULL;
ALTER TABLE public.clients ALTER COLUMN auth_user_id DROP NOT NULL;
ALTER TABLE public.clients ALTER COLUMN client_code SET DEFAULT public.generate_client_code();
WITH existing_codes AS (
    SELECT max(substring(client_code FROM 7)::bigint) AS last_code
    FROM public.clients
    WHERE client_code ~ '^FX-CL-[0-9]+$'
)
SELECT setval('public.client_code_seq', GREATEST(seq.last_value, codes.last_code),
              seq.is_called OR COALESCE(codes.last_code >= seq.last_value, FALSE))
FROM public.client_code_seq AS seq CROSS JOIN existing_codes AS codes;

-- Signup grants no FitX role. Only a trusted Supabase operator links Auth user IDs.
DROP POLICY IF EXISTS clients_coach_manage ON public.clients;
DROP POLICY IF EXISTS clients_coach_read_assigned ON public.clients;
CREATE POLICY clients_coach_read_assigned ON public.clients
    FOR SELECT TO authenticated USING (coach_id = public.current_coach_id());
DROP POLICY IF EXISTS coaches_client_read_assigned ON public.coaches;
CREATE POLICY coaches_client_read_assigned ON public.coaches
    FOR SELECT TO authenticated USING (
        EXISTS (
            SELECT 1 FROM public.clients c
            WHERE c.id = public.current_client_id() AND c.coach_id = coaches.id
        )
    );
DROP POLICY IF EXISTS gym_uploads_admin_read ON public.daily_gym_uploads;
CREATE POLICY gym_uploads_admin_read ON public.daily_gym_uploads
    FOR SELECT TO authenticated USING (
        EXISTS (
            SELECT 1 FROM public.clients c
            WHERE c.id = daily_gym_uploads.client_id AND c.admin_id = public.current_admin_id()
        )
    );
DROP POLICY IF EXISTS food_uploads_admin_read ON public.daily_food_uploads;
CREATE POLICY food_uploads_admin_read ON public.daily_food_uploads
    FOR SELECT TO authenticated USING (
        EXISTS (
            SELECT 1 FROM public.clients c
            WHERE c.id = daily_food_uploads.client_id AND c.admin_id = public.current_admin_id()
        )
    );

REVOKE ALL ON TABLE public.coaches, public.clients, public.training_plans,
    public.one_on_one_sessions, public.daily_gym_uploads, public.daily_food_uploads
    FROM anon, authenticated;
GRANT SELECT ON TABLE public.coaches, public.clients, public.training_plans,
    public.one_on_one_sessions, public.daily_gym_uploads, public.daily_food_uploads
    TO authenticated;
GRANT INSERT (id, admin_id, full_name, specialty, email) ON public.coaches TO authenticated;
GRANT INSERT (id, admin_id, coach_id, full_name, goal, requirements_notes)
    ON public.clients TO authenticated;
GRANT USAGE ON SEQUENCE public.client_code_seq TO authenticated;
REVOKE EXECUTE ON FUNCTION public.generate_client_code() FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.generate_client_code() TO authenticated;
GRANT INSERT (id, coach_id, client_id, title, duration_weeks, start_date, goal_focus)
    ON public.training_plans TO authenticated;
GRANT INSERT (id, coach_id, client_id, scheduled_at, duration_minutes, focus_topic, client_requirements)
    ON public.one_on_one_sessions TO authenticated;
GRANT INSERT (id, client_id, session_date, workout_title, exercises_summary, duration_minutes, effort_rpe, notes)
    ON public.daily_gym_uploads TO authenticated;
GRANT INSERT (id, client_id, log_date, meal_type, food_items, calories, protein_g, carbs_g, fats_g, water_liters, notes)
    ON public.daily_food_uploads TO authenticated;

-- Coaches may change feedback only. Clients cannot set or overwrite coach feedback.
CREATE OR REPLACE FUNCTION public.save_gym_feedback(upload_id uuid, feedback text)
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path = '' AS $$
BEGIN
    UPDATE public.daily_gym_uploads u SET coach_feedback = btrim(feedback)
    FROM public.clients c
    WHERE u.id = upload_id AND c.id = u.client_id AND c.coach_id = public.current_coach_id();
    IF NOT FOUND THEN RAISE EXCEPTION 'Gym log is not assigned to this coach' USING ERRCODE = '42501'; END IF;
END;
$$;
CREATE OR REPLACE FUNCTION public.save_food_feedback(upload_id uuid, feedback text)
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path = '' AS $$
BEGIN
    UPDATE public.daily_food_uploads u SET coach_feedback = btrim(feedback)
    FROM public.clients c
    WHERE u.id = upload_id AND c.id = u.client_id AND c.coach_id = public.current_coach_id();
    IF NOT FOUND THEN RAISE EXCEPTION 'Food log is not assigned to this coach' USING ERRCODE = '42501'; END IF;
END;
$$;
REVOKE EXECUTE ON FUNCTION public.save_gym_feedback(uuid, text), public.save_food_feedback(uuid, text)
    FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.save_gym_feedback(uuid, text), public.save_food_feedback(uuid, text)
    TO authenticated;

COMMIT;
