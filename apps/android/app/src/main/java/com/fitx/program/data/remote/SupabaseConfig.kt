package com.fitx.program.data.remote

import com.fitx.program.BuildConfig

object SupabaseConfig {
    val url: String = BuildConfig.SUPABASE_URL
    val publishableKey: String = BuildConfig.SUPABASE_PUBLISHABLE_KEY
    val isConfigured: Boolean get() = url.startsWith("https://") && publishableKey.startsWith("sb_publishable_")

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
