package com.fitx.program.data.remote

import com.fitx.program.domain.model.ClientProfile
import com.fitx.program.domain.model.DailyFoodUpload
import com.fitx.program.domain.model.DailyGymUpload
import com.fitx.program.domain.model.MealType
import com.fitx.program.domain.model.OneOnOneSession
import com.fitx.program.domain.model.PlanDuration
import com.fitx.program.domain.model.SessionStatus
import com.fitx.program.domain.model.TrainingPlan

data class ClientDto(
    val id: String,
    val adminId: String,
    val coachId: String,
    val clientCode: String,
    val fullName: String,
    val goal: String,
    val requirementsNotes: String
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

data class TrainingPlanDto(
    val id: String,
    val coachId: String,
    val clientId: String,
    val title: String,
    val durationWeeks: Int,
    val goalFocus: String,
    val startDate: String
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

data class OneOnOneSessionDto(
    val id: String,
    val coachId: String,
    val clientId: String,
    val scheduledAt: String,
    val durationMinutes: Int,
    val focusTopic: String,
    val clientRequirements: String,
    val meetingLocation: String,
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

data class DailyGymUploadDto(
    val id: String,
    val clientId: String,
    val sessionDate: String,
    val workoutTitle: String,
    val exercisesSummary: String,
    val durationMinutes: Int,
    val effortRpe: Int,
    val mediaUrl: String?,
    val notes: String,
    val coachFeedback: String
) {
    fun toDomain() = DailyGymUpload(
        id = id,
        clientId = clientId,
        date = sessionDate,
        workoutTitle = workoutTitle,
        exercisesSummary = exercisesSummary,
        durationMinutes = durationMinutes,
        effortRpe = effortRpe,
        mediaUri = mediaUrl,
        notes = notes,
        coachFeedback = coachFeedback
    )
}

data class DailyFoodUploadDto(
    val id: String,
    val clientId: String,
    val logDate: String,
    val mealType: String,
    val foodItems: String,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatsG: Int,
    val waterLiters: Double,
    val photoUrl: String?,
    val notes: String,
    val coachFeedback: String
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
