package com.fitx.program.ui

import androidx.lifecycle.ViewModel
import com.fitx.program.data.local.InMemoryFitXRepository
import com.fitx.program.domain.model.MealType
import com.fitx.program.domain.model.PlanDuration
import com.fitx.program.domain.repository.FitXRepository

class FitXViewModel(
    private val repository: FitXRepository = InMemoryFitXRepository()
) : ViewModel() {

    val admin = repository.admin
    val coaches = repository.coaches
    val clients = repository.clients
    val plans = repository.plans
    val sessions = repository.sessions
    val gymUploads = repository.gymUploads
    val foodUploads = repository.foodUploads
    val currentSession = repository.currentSession

    fun signInAsAdmin() = repository.signInAsAdmin()
    fun signInAsCoach(coachId: String) = repository.signInAsCoach(coachId)
    fun signInAsClientByCode(code: String) = repository.signInAsClientByCode(code)
    fun signOut() = repository.signOut()

    fun addCoach(fullName: String, specialty: String, email: String) =
        repository.addCoach(fullName, specialty, email)

    fun addClient(coachId: String, fullName: String, goal: String, requirements: String) =
        repository.addClient(coachId, fullName, goal, requirements)

    fun reassignClient(clientId: String, newCoachId: String) =
        repository.reassignClient(clientId, newCoachId)

    fun assignPlan(
        coachId: String,
        clientId: String,
        title: String,
        duration: PlanDuration,
        goalFocus: String
    ) = repository.assignTrainingPlan(coachId, clientId, title, duration, goalFocus)

    fun scheduleSession(
        coachId: String,
        clientId: String,
        dateTime: String,
        durationMinutes: Int,
        focusTopic: String,
        requirements: String
    ) = repository.scheduleOneOnOneSession(
        coachId = coachId,
        clientId = clientId,
        scheduledDateTime = dateTime,
        durationMinutes = durationMinutes,
        focusTopic = focusTopic,
        clientRequirements = requirements
    )

    fun submitGymUpload(
        clientId: String,
        workoutTitle: String,
        exercisesSummary: String,
        durationMinutes: Int,
        effortRpe: Int,
        mediaUri: String?,
        notes: String
    ) = repository.submitDailyGymUpload(
        clientId = clientId,
        workoutTitle = workoutTitle,
        exercisesSummary = exercisesSummary,
        durationMinutes = durationMinutes,
        effortRpe = effortRpe,
        mediaUri = mediaUri,
        notes = notes
    )

    fun submitFoodUpload(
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
    ) = repository.submitDailyFoodUpload(
        clientId = clientId,
        mealType = mealType,
        foodItems = foodItems,
        calories = calories,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        fatsGrams = fatsGrams,
        waterLiters = waterLiters,
        photoUri = photoUri,
        notes = notes
    )

    fun addGymFeedback(uploadId: String, feedback: String) =
        repository.addGymUploadFeedback(uploadId, feedback)

    fun addFoodFeedback(uploadId: String, feedback: String) =
        repository.addFoodUploadFeedback(uploadId, feedback)
}
