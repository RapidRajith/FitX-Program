package com.fitx.program.data.remote

enum class LogAttachment(val bucket: String) {
    Workout(SupabaseConfig.Buckets.GYM_MEDIA),
    Meal(SupabaseConfig.Buckets.FOOD_PHOTOS);

    fun accepts(mime: String): Boolean =
        mime.startsWith("image/") || (this == Workout && mime.startsWith("video/"))
}
