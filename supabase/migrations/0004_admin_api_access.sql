-- Let signed-in users query admins. The existing policy limits each account to its own profile.
GRANT SELECT ON TABLE public.admins TO authenticated;

-- Apply the food-log policies when clients query the summary view.
ALTER VIEW public.daily_macro_summary SET (security_invoker = true);
