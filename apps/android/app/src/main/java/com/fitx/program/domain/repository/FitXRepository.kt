package com.fitx.program.domain.repository

import com.fitx.program.domain.model.AdminProfile
import com.fitx.program.domain.model.AppSession
import com.fitx.program.domain.model.ClientProfile
import com.fitx.program.domain.model.CoachProfile
import com.fitx.program.domain.model.DailyFoodUpload
import com.fitx.program.domain.model.DailyGymUpload
import com.fitx.program.domain.model.MealType
import com.fitx.program.domain.model.OneOnOneSession
import com.fitx.program.domain.model.PlanDuration
import com.fitx.program.domain.model.TrainingPlan
import kotlinx.coroutines.flow.StateFlow

interface FitXRepository {
    val admin: StateFlow<AdminProfile>
    val coaches: StateFlow<List<CoachProfile>>
    val clients: StateFlow<List<ClientProfile>>
    val plans: StateFlow<List<TrainingPlan>>
    val sessions: StateFlow<List<OneOnOneSession>>
    val gymUploads: StateFlow<List<DailyGymUpload>>
    val foodUploads: StateFlow<List<DailyFoodUpload>>
    val currentSession: StateFlow<AppSession?>

    fun signInAsAdmin()
    fun signInAsCoach(coachId: String)
    fun signInAsClientByCode(clientCode: String): Result<ClientProfile>
    fun signOut()

    fun addCoach(fullName: String, specialty: String, email: String): CoachProfile
    fun addClient(
        coachId: String,
        fullName: String,
        goal: String,
        requirementsNotes: String
    ): ClientProfile
    fun reassignClient(clientId: String, newCoachId: String)

    fun assignTrainingPlan(
        coachId: String,
        clientId: String,
        title: String,
        duration: PlanDuration,
        goalFocus: String
    ): TrainingPlan

    fun scheduleOneOnOneSession(
        coachId: String,
        clientId: String,
        scheduledDateTime: String,
        durationMinutes: Int,
        focusTopic: String,
        clientRequirements: String
    ): OneOnOneSession

    fun submitDailyGymUpload(
        clientId: String,
        workoutTitle: String,
        exercisesSummary: String,
        durationMinutes: Int,
        effortRpe: Int,
        mediaUri: String?,
        notes: String
    ): DailyGymUpload

    fun submitDailyFoodUpload(
        clientId: String,
        mealType: MealType,
        foodItems: String,
        calories: Int,
        proteinGrams: Int,
        carbsGrams: Int,
        fatsGrams: Int,
        waterLiters: Double,
        photoUri: String?,
        notes: String
    ): DailyFoodUpload

    fun addGymUploadFeedback(uploadId: String, feedback: String)
    fun addFoodUploadFeedback(uploadId: String, feedback: String)
}
