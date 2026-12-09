-- FitX-Program: Phase 3 Storage Buckets, Storage RLS Policies & Macro Summary View

-- 1. Private Storage Buckets for Gym Session Media & Daily Food Photos
INSERT INTO storage.buckets (id, name, public)
VALUES
    ('gym-session-media', 'gym-session-media', FALSE),
    ('daily-food-photos', 'daily-food-photos', FALSE)
ON CONFLICT (id) DO NOTHING;

-- Folder convention: <client_id>/<yyyy-mm-dd>/<filename>
-- Clients upload/read inside their own folder; Coaches & Admins read their clients' folders.

CREATE POLICY storage_client_upload_gym_media ON storage.objects
    FOR INSERT WITH CHECK (
        bucket_id = 'gym-session-media'
        AND (storage.foldername(name))[1] = public.current_client_id()::TEXT
    );

CREATE POLICY storage_client_upload_food_photos ON storage.objects
    FOR INSERT WITH CHECK (
        bucket_id = 'daily-food-photos'
        AND (storage.foldername(name))[1] = public.current_client_id()::TEXT
    );

CREATE POLICY storage_hierarchy_read_media ON storage.objects
    FOR SELECT USING (
        bucket_id IN ('gym-session-media', 'daily-food-photos')
        AND (
            (storage.foldername(name))[1] = public.current_client_id()::TEXT
            OR EXISTS (
                SELECT 1 FROM public.clients c
                WHERE c.id::TEXT = (storage.foldername(name))[1]
                  AND (c.coach_id = public.current_coach_id() OR c.admin_id = public.current_admin_id())
            )
        )
    );

-- 2. Sequential Client Code Helper (e.g., FX-CL-1004, FX-CL-1005)
CREATE SEQUENCE IF NOT EXISTS public.client_code_seq START WITH 1004;

CREATE OR REPLACE FUNCTION public.generate_client_code()
RETURNS TEXT LANGUAGE SQL AS $$
    SELECT 'FX-CL-' || nextval('public.client_code_seq')::TEXT;
$$;

-- 3. Daily Macro Summary View per Client & Date
CREATE OR REPLACE VIEW public.daily_macro_summary AS
SELECT
    client_id,
    log_date,
    COUNT(*) AS meal_count,
    COALESCE(SUM(calories), 0) AS total_calories,
    COALESCE(SUM(protein_g), 0) AS total_protein_g,
    COALESCE(SUM(carbs_g), 0) AS total_carbs_g,
    COALESCE(SUM(fats_g), 0) AS total_fats_g,
    COALESCE(SUM(water_liters), 0) AS total_water_liters
FROM public.daily_food_uploads
GROUP BY client_id, log_date;
