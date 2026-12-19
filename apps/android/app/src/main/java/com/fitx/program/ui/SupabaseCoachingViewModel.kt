package com.fitx.program.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fitx.program.data.remote.SupabaseCoachingAccess
import com.fitx.program.data.remote.LogAttachment
import com.fitx.program.domain.model.CoachingWorkspace
import com.fitx.program.domain.model.MealType
import com.fitx.program.domain.model.PlanDuration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.format.DateTimeParseException

class SupabaseCoachingViewModel(application: Application) : AndroidViewModel(application), CoachingActions {
    private val access = SupabaseCoachingAccess(application)
    private val operations = Mutex()
    private val _state = MutableStateFlow(SupabaseWorkspaceState())
    val state = _state.asStateFlow()

    fun signIn(email: String, password: String) {
        if (_state.value.busy) return
        _state.value = SupabaseWorkspaceState(busy = true)
        viewModelScope.launch {
            operations.withLock {
                _state.value = try {
                    SupabaseWorkspaceState(workspace = access.signIn(email.trim(), password))
                } catch (error: SupabaseCoachingAccess.SignInProblem) {
                    SupabaseWorkspaceState(error = error.message)
                }
            }
        }
    }

    override fun signOut() {
        viewModelScope.launch {
            operations.withLock {
                _state.value = SupabaseWorkspaceState(busy = true)
                _state.value = try {
                    access.signOut()
                    SupabaseWorkspaceState()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    SupabaseWorkspaceState(error = "Signed out on this device. Supabase couldn't be reached.")
                }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            operations.withLock {
                val workspace = _state.value.workspace ?: return@withLock
                _state.value = SupabaseWorkspaceState(workspace, busy = true)
                reload(workspace, "Couldn't refresh from Supabase. Check your connection and try again.")
            }
        }
    }

    override fun addCoach(fullName: String, specialty: String, email: String) = save { workspace ->
        access.addCoach(requireNotNull(workspace.session.adminId), fullName, specialty, email)
    }

    override fun addClient(coachId: String, fullName: String, goal: String, requirements: String) = save { workspace ->
        access.addClient(requireNotNull(workspace.session.adminId), coachId, fullName, goal, requirements)
    }

    override fun assignPlan(coachId: String, clientId: String, title: String, duration: PlanDuration, goalFocus: String) =
        save { access.assignPlan(coachId, clientId, title, duration, goalFocus) }

    override fun scheduleSession(
        coachId: String, clientId: String, dateTime: String, durationMinutes: Int, focusTopic: String, requirements: String
    ) = save {
        access.scheduleSession(coachId, clientId, dateTime, durationMinutes, focusTopic, requirements)
    }

    override suspend fun submitGymUpload(
        clientId: String, workoutTitle: String, exercisesSummary: String, durationMinutes: Int,
        effortRpe: Int, mediaUri: String?, notes: String
    ): Boolean = viewModelScope.async {
        write { access.submitGymUpload(clientId, workoutTitle, exercisesSummary, durationMinutes, effortRpe, mediaUri, notes) }
    }.await()

    override suspend fun submitFoodUpload(
        clientId: String, mealType: MealType, foodItems: String, calories: Int,
        proteinGrams: Int, carbsGrams: Int, fatsGrams: Int, waterLiters: Double, photoUri: String?, notes: String
    ): Boolean = viewModelScope.async {
        write {
            access.submitFoodUpload(
                clientId, mealType, foodItems, calories, proteinGrams, carbsGrams, fatsGrams, waterLiters, photoUri, notes
            )
        }
    }.await()

    suspend fun attachmentUrl(kind: LogAttachment, path: String): String? = operations.withLock {
        if (_state.value.workspace == null) return@withLock null
        try {
            access.attachmentUrl(kind, path)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            _state.value = _state.value.copy(error = "Couldn't open this attachment. Refresh and try again.")
            null
        }
    }

    override suspend fun addGymFeedback(uploadId: String, feedback: String): Boolean =
        viewModelScope.async {
            write { access.saveFeedback("save_gym_feedback", uploadId, feedback) }
        }.await()

    override suspend fun addFoodFeedback(uploadId: String, feedback: String): Boolean =
        viewModelScope.async {
            write { access.saveFeedback("save_food_feedback", uploadId, feedback) }
        }.await()

    private fun save(operation: suspend (CoachingWorkspace) -> Unit) {
        viewModelScope.launch { write(operation) }
    }

    private suspend fun write(operation: suspend (CoachingWorkspace) -> Unit): Boolean = operations.withLock {
        val workspace = _state.value.workspace ?: return@withLock false
        _state.value = SupabaseWorkspaceState(workspace, busy = true)
        try {
            operation(workspace)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            val message = when (error) {
                is DateTimeParseException -> "Enter the session date and time as YYYY-MM-DD HH:MM."
                is SupabaseCoachingAccess.AttachmentProblem -> error.message
                else -> "Couldn't confirm the save. Refresh to check whether the record was saved before retrying."
            }
            _state.value = SupabaseWorkspaceState(workspace, error = message)
            return@withLock false
        }
        reload(workspace, "Saved to Supabase. Refresh to see the latest records.")
        true
    }

    private suspend fun reload(workspace: CoachingWorkspace, failureMessage: String) {
        _state.value = try {
            SupabaseWorkspaceState(access.loadWorkspace(workspace.session, workspace.admin))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: SupabaseCoachingAccess.SignInProblem) {
            access.clearSession()
            SupabaseWorkspaceState(error = error.message)
        } catch (_: Exception) {
            SupabaseWorkspaceState(workspace, error = failureMessage)
        }
    }
}

data class SupabaseWorkspaceState(
    val workspace: CoachingWorkspace? = null,
    val busy: Boolean = false,
    val error: String? = null
)
