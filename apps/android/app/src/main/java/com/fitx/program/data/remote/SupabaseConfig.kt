package com.fitx.program.data.remote

/**
 * Phase 3 Supabase configuration stub.
 * Populate from BuildConfig / local.properties when connecting the live Supabase backend.
 */
object SupabaseConfig {
    const val SUPABASE_URL = "https://YOUR_PROJECT_ID.supabase.co"
    const val SUPABASE_ANON_KEY = "YOUR_SUPABASE_ANON_KEY"

    object Tables {
        const val ADMINS = "admins"
        const val COACHES = "coaches"
        const val CLIENTS = "clients"
        const val TRAINING_PLANS = "training_plans"
        const val PLAN_DAYS = "plan_days"
        const val ONE_ON_ONE_SESSIONS = "one_on_one_sessions"
        const val DAILY_GYM_UPLOADS = "daily_gym_uploads"
        const val DAILY_FOOD_UPLOADS = "daily_food_uploads"
    }

    object Buckets {
        const val GYM_MEDIA = "gym-session-media"
        const val FOOD_PHOTOS = "daily-food-photos"
    }
}
