-- FitX-Program Sample Seed Data (Development / Demo)
-- 1 Admin (Fitness Influencer) -> 2 Coaches -> 3 Clients (with Client IDs)

INSERT INTO public.admins (id, auth_user_id, full_name, brand_name, email)
VALUES (
    '11111111-1111-1111-1111-111111111111',
    'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa1',
    'Alex Mercer',
    'FitX Elite Coaching',
    'alex@fitxprogram.com'
) ON CONFLICT DO NOTHING;

INSERT INTO public.coaches (id, admin_id, auth_user_id, full_name, specialty, email)
VALUES
    ('22222222-2222-2222-2222-222222222221', '11111111-1111-1111-1111-111111111111', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb1', 'Coach Maya Lin', 'Hypertrophy & Strength', 'maya@fitxprogram.com'),
    ('22222222-2222-2222-2222-222222222222', '11111111-1111-1111-1111-111111111111', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', 'Coach Marcus Reed', 'Fat Loss & Conditioning', 'marcus@fitxprogram.com')
ON CONFLICT DO NOTHING;

INSERT INTO public.clients (id, admin_id, coach_id, auth_user_id, client_code, full_name, goal, requirements_notes)
VALUES
    ('33333333-3333-3333-3333-333333333331', '11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222221', 'cccccccc-cccc-cccc-cccc-ccccccccccc1', 'FX-CL-1001', 'Jordan Blake', 'Lean Muscle Gain', '4 days/week gym access, mild left shoulder impingement'),
    ('33333333-3333-3333-3333-333333333332', '11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222221', 'cccccccc-cccc-cccc-cccc-ccccccccccc2', 'FX-CL-1002', 'Priya Nair', 'Strength & Mobility', '5 days/week, prefers morning 1-on-1 check-ins'),
    ('33333333-3333-3333-3333-333333333333', '11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222222', 'cccccccc-cccc-cccc-cccc-ccccccccccc3', 'FX-CL-1003', 'Daniel Ortiz', '12-Week Body Recomp', 'Home dumbbells + commercial gym weekends, vegetarian macros')
ON CONFLICT DO NOTHING;

INSERT INTO public.training_plans (id, coach_id, client_id, title, duration_weeks, goal_focus)
VALUES
    ('44444444-4444-4444-4444-444444444441', '22222222-2222-2222-2222-222222222221', '33333333-3333-3333-3333-333333333331', 'Upper/Lower Hypertrophy Block', 8, 'Shoulder-safe progressive overload'),
    ('44444444-4444-4444-4444-444444444442', '22222222-2222-2222-2222-222222222222', '33333333-3333-3333-3333-333333333333', '12-Week Recomp Accelerator', 12, 'Calorie deficit + 4-day compound split')
ON CONFLICT DO NOTHING;

INSERT INTO public.one_on_one_sessions (coach_id, client_id, scheduled_at, duration_minutes, focus_topic, client_requirements)
VALUES
    ('22222222-2222-2222-2222-222222222221', '33333333-3333-3333-3333-333333333331', NOW() + INTERVAL '1 day', 45, 'Incline Press Form & Scapular Control', 'Check left shoulder comfort under 70% load'),
    ('22222222-2222-2222-2222-222222222222', '33333333-3333-3333-3333-333333333333', NOW() + INTERVAL '2 days', 30, 'Weekly Macro & Step Count Calibration', 'Adjust vegetarian protein targets')
ON CONFLICT DO NOTHING;
