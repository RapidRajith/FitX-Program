package com.fitx.program.ui

import com.fitx.program.domain.model.MealType
import com.fitx.program.domain.model.PlanDuration

interface CoachingActions {
    fun signOut()
    fun addCoach(fullName: String, specialty: String, email: String)
    fun addClient(coachId: String, fullName: String, goal: String, requirements: String)
    fun assignPlan(coachId: String, clientId: String, title: String, duration: PlanDuration, goalFocus: String)
    fun scheduleSession(
        coachId: String, clientId: String, dateTime: String, durationMinutes: Int,
        focusTopic: String, requirements: String
    )
    suspend fun submitGymUpload(
        clientId: String, workoutTitle: String, exercisesSummary: String, durationMinutes: Int,
        effortRpe: Int, mediaUri: String?, notes: String
    ): Boolean
    suspend fun submitFoodUpload(
        clientId: String, mealType: MealType, foodItems: String, calories: Int,
        proteinGrams: Int, carbsGrams: Int, fatsGrams: Int, waterLiters: Double,
        photoUri: String?, notes: String
    ): Boolean
    suspend fun addGymFeedback(uploadId: String, feedback: String): Boolean
    suspend fun addFoodFeedback(uploadId: String, feedback: String): Boolean
}
