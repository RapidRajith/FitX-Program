GRANT INSERT (media_url) ON public.daily_gym_uploads TO authenticated;
GRANT INSERT (photo_url) ON public.daily_food_uploads TO authenticated;

CREATE POLICY gym_uploads_own_attachment ON public.daily_gym_uploads
    AS RESTRICTIVE FOR INSERT TO authenticated
    WITH CHECK (
        media_url IS NULL OR (
            split_part(media_url, '/', 1) = client_id::text
            AND EXISTS (
                SELECT 1 FROM storage.objects
                WHERE bucket_id = 'gym-session-media' AND name = media_url
            )
        )
    );

CREATE POLICY food_uploads_own_attachment ON public.daily_food_uploads
    AS RESTRICTIVE FOR INSERT TO authenticated
    WITH CHECK (
        photo_url IS NULL OR (
            split_part(photo_url, '/', 1) = client_id::text
            AND EXISTS (
                SELECT 1 FROM storage.objects
                WHERE bucket_id = 'daily-food-photos' AND name = photo_url
            )
        )
    );

-- A failed log submission can remove its upload. An attachment on a saved log stays protected.
CREATE POLICY storage_client_delete_unattached_log_media ON storage.objects
    FOR DELETE TO authenticated
    USING (
        (storage.foldername(name))[1] = public.current_client_id()::text
        AND (
            (bucket_id = 'gym-session-media' AND NOT EXISTS (
                SELECT 1 FROM public.daily_gym_uploads WHERE media_url = objects.name
            ))
            OR (bucket_id = 'daily-food-photos' AND NOT EXISTS (
                SELECT 1 FROM public.daily_food_uploads WHERE photo_url = objects.name
            ))
        )
    );
