package com.fitx.program.ui

import android.database.SQLException
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitx.program.domain.model.MealType
import com.fitx.program.domain.model.PlanDuration
import com.fitx.program.domain.repository.FitXRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FitXViewModel(
    private val repository: FitXRepository
) : ViewModel(), CoachingActions {

    private val databaseWrites = Dispatchers.IO.limitedParallelism(1)
    private val saveErrorEvents = Channel<String>(Channel.BUFFERED)
    val saveErrors = saveErrorEvents.receiveAsFlow()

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
    override fun signOut() = repository.signOut()

    override fun addCoach(fullName: String, specialty: String, email: String) =
        save { repository.addCoach(fullName, specialty, email) }

    override fun addClient(coachId: String, fullName: String, goal: String, requirements: String) =
        save { repository.addClient(coachId, fullName, goal, requirements) }

    fun reassignClient(clientId: String, newCoachId: String) =
        save { repository.reassignClient(clientId, newCoachId) }

    override fun assignPlan(
        coachId: String,
        clientId: String,
        title: String,
        duration: PlanDuration,
        goalFocus: String
    ) = save { repository.assignTrainingPlan(coachId, clientId, title, duration, goalFocus) }

    override fun scheduleSession(
        coachId: String,
        clientId: String,
        dateTime: String,
        durationMinutes: Int,
        focusTopic: String,
        requirements: String
    ) = save {
        repository.scheduleOneOnOneSession(coachId, clientId, dateTime, durationMinutes, focusTopic, requirements)
    }

    override suspend fun submitGymUpload(
        clientId: String,
        workoutTitle: String,
        exercisesSummary: String,
        durationMinutes: Int,
        effortRpe: Int,
        mediaUri: String?,
        notes: String
    ): Boolean = viewModelScope.async {
        persist {
            repository.submitDailyGymUpload(
                clientId, workoutTitle, exercisesSummary, durationMinutes, effortRpe, mediaUri, notes
            )
        }
    }.await()

    override suspend fun submitFoodUpload(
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
    ): Boolean = viewModelScope.async {
        persist {
            repository.submitDailyFoodUpload(
                clientId, mealType, foodItems, calories, proteinGrams, carbsGrams,
                fatsGrams, waterLiters, photoUri, notes
            )
        }
    }.await()

    override suspend fun addGymFeedback(uploadId: String, feedback: String): Boolean =
        viewModelScope.async { persist { repository.addGymUploadFeedback(uploadId, feedback) } }.await()

    override suspend fun addFoodFeedback(uploadId: String, feedback: String): Boolean =
        viewModelScope.async { persist { repository.addFoodUploadFeedback(uploadId, feedback) } }.await()

    private fun save(operation: () -> Unit) {
        viewModelScope.launch { persist(operation) }
    }

    private suspend fun persist(operation: () -> Unit): Boolean =
        withContext(databaseWrites) {
            try {
                operation()
                true
            } catch (error: SQLException) {
                Log.e("FitXDatabase", "Could not save a coaching record", error)
                saveErrorEvents.send("FitX couldn't save your changes. Try again.")
                false
            }
        }
}
