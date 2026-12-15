package com.fitx.program.data.remote

import com.fitx.program.domain.model.ClientProfile
import com.fitx.program.domain.model.DailyFoodUpload
import com.fitx.program.domain.model.DailyGymUpload
import com.fitx.program.domain.model.MealType
import com.fitx.program.domain.model.OneOnOneSession
import com.fitx.program.domain.model.PlanDuration
import com.fitx.program.domain.model.SessionStatus
import com.fitx.program.domain.model.TrainingPlan
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ClientDto(
    val id: String,
    @SerialName("admin_id") val adminId: String,
    @SerialName("coach_id") val coachId: String,
    @SerialName("client_code") val clientCode: String,
    @SerialName("full_name") val fullName: String,
    val goal: String,
    @SerialName("requirements_notes") val requirementsNotes: String
) {
    fun toDomain() = ClientProfile(
        id = id,
        adminId = adminId,
        coachId = coachId,
        clientCode = clientCode,
        fullName = fullName,
        goal = goal,
        requirementsNotes = requirementsNotes
    )
}

@Serializable
data class TrainingPlanDto(
    val id: String,
    @SerialName("coach_id") val coachId: String,
    @SerialName("client_id") val clientId: String,
    val title: String,
    @SerialName("duration_weeks") val durationWeeks: Int,
    @SerialName("goal_focus") val goalFocus: String,
    @SerialName("start_date") val startDate: String
) {
    fun toDomain(): TrainingPlan {
        val duration = PlanDuration.entries.firstOrNull { it.weeks == durationWeeks }
            ?: throw IllegalArgumentException("Unsupported plan duration: $durationWeeks weeks (expected 4, 8, or 12)")
        return TrainingPlan(
            id = id,
            coachId = coachId,
            clientId = clientId,
            title = title,
            duration = duration,
            goalFocus = goalFocus,
            startDate = startDate
        )
    }
}

@Serializable
data class OneOnOneSessionDto(
    val id: String,
    @SerialName("coach_id") val coachId: String,
    @SerialName("client_id") val clientId: String,
    @SerialName("scheduled_at") val scheduledAt: String,
    @SerialName("duration_minutes") val durationMinutes: Int,
    @SerialName("focus_topic") val focusTopic: String,
    @SerialName("client_requirements") val clientRequirements: String,
    @SerialName("meeting_location") val meetingLocation: String,
    val status: String
) {
    fun toDomain(): OneOnOneSession {
        val parsedStatus = SessionStatus.entries.firstOrNull {
            it.name.equals(status, ignoreCase = true)
        } ?: SessionStatus.SCHEDULED
        return OneOnOneSession(
            id = id,
            coachId = coachId,
            clientId = clientId,
            scheduledDateTime = scheduledAt,
            durationMinutes = durationMinutes,
            focusTopic = focusTopic,
            clientRequirements = clientRequirements,
            location = meetingLocation,
            status = parsedStatus
        )
    }
}

@Serializable
data class DailyGymUploadDto(
    val id: String,
    @SerialName("client_id") val clientId: String,
    @SerialName("session_date") val sessionDate: String,
    @SerialName("workout_title") val workoutTitle: String,
    @SerialName("exercises_summary") val exercisesSummary: String,
    @SerialName("duration_minutes") val durationMinutes: Int,
    @SerialName("effort_rpe") val effortRpe: Int?,
    @SerialName("media_url") val mediaUrl: String?,
    val notes: String,
    @SerialName("coach_feedback") val coachFeedback: String
) {
    fun toDomain() = DailyGymUpload(
        id = id,
        clientId = clientId,
        date = sessionDate,
        workoutTitle = workoutTitle,
        exercisesSummary = exercisesSummary,
        durationMinutes = durationMinutes,
        effortRpe = effortRpe ?: 0,
        mediaUri = mediaUrl,
        notes = notes,
        coachFeedback = coachFeedback
    )
}

@Serializable
data class DailyFoodUploadDto(
    val id: String,
    @SerialName("client_id") val clientId: String,
    @SerialName("log_date") val logDate: String,
    @SerialName("meal_type") val mealType: String,
    @SerialName("food_items") val foodItems: String,
    val calories: Int,
    @SerialName("protein_g") val proteinG: Int,
    @SerialName("carbs_g") val carbsG: Int,
    @SerialName("fats_g") val fatsG: Int,
    @SerialName("water_liters") val waterLiters: Double,
    @SerialName("photo_url") val photoUrl: String?,
    val notes: String,
    @SerialName("coach_feedback") val coachFeedback: String
) {
    fun toDomain(): DailyFoodUpload {
        val parsedMeal = MealType.entries.firstOrNull {
            it.name.equals(mealType, ignoreCase = true)
        } ?: MealType.SNACK
        return DailyFoodUpload(
            id = id,
            clientId = clientId,
            date = logDate,
            mealType = parsedMeal,
            foodItems = foodItems,
            calories = calories,
            proteinGrams = proteinG,
            carbsGrams = carbsG,
            fatsGrams = fatsG,
            waterLiters = waterLiters,
            photoUri = photoUrl,
            notes = notes,
            coachFeedback = coachFeedback
        )
    }
}
