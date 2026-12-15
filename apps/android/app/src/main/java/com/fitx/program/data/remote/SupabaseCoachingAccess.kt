package com.fitx.program.data.remote

import com.fitx.program.domain.model.AdminProfile
import com.fitx.program.domain.model.AppSession
import com.fitx.program.domain.model.CoachProfile
import com.fitx.program.domain.model.CoachingWorkspace
import com.fitx.program.domain.model.MealType
import com.fitx.program.domain.model.PlanDuration
import com.fitx.program.domain.model.UserRole
import com.fitx.program.data.remote.SupabaseConfig.Tables
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.ktor.client.engine.android.Android
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID

internal class SupabaseCoachingAccess {
    private val client = createSupabaseClient(SupabaseConfig.url, SupabaseConfig.publishableKey) {
        httpEngine = Android.create()
        install(Auth) {
            autoLoadFromStorage = false
            autoSaveToStorage = false
        }
        install(Postgrest)
    }

    suspend fun signIn(email: String, password: String): CoachingWorkspace {
        try {
            client.auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            throw SignInProblem("Couldn't sign in. Check your email, password, and internet connection.")
        }

        try {
            val userId = client.auth.currentUserOrNull()?.id
                ?: throw SignInProblem("Supabase didn't return an authenticated account.")
            val admin = client.from(Tables.ADMINS)
                .select(Columns.list("id", "full_name", "brand_name", "email")) {
                    filter { eq("auth_user_id", userId) }
                }
                .decodeList<AdminRow>()
                .singleOrNull()
                ?.let { AdminProfile(it.id, it.fullName, it.brandName, it.email) }
            val session = if (admin != null) AppSession(UserRole.ADMIN, adminId = admin.id) else accountRole(userId)
            return loadWorkspace(session, admin)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            client.auth.clearSession()
            if (error is SignInProblem) throw error
            throw SignInProblem("Couldn't load your FitX workspace. Check that the coaching migration ran and try again.")
        }
    }

    suspend fun signOut() {
        try {
            client.auth.signOut()
        } finally {
            client.auth.clearSession()
        }
    }

    suspend fun clearSession() = client.auth.clearSession()

    private suspend fun accountRole(userId: String): AppSession {
        val coach = client.from(Tables.COACHES).select(Columns.raw(COACH_COLUMNS)) {
            filter {
                eq("auth_user_id", userId)
                eq("is_active", true)
            }
        }.decodeList<CoachRow>().singleOrNull()
        if (coach != null) return AppSession(UserRole.COACH, adminId = coach.adminId, coachId = coach.id)

        val clientProfile = client.from(Tables.CLIENTS).select(Columns.raw(CLIENT_COLUMNS)) {
            filter { eq("auth_user_id", userId) }
        }.decodeList<ClientDto>().singleOrNull()
            ?: throw SignInProblem("This account isn't linked to an active FitX profile.")
        return AppSession(UserRole.CLIENT, clientProfile.adminId, clientProfile.coachId, clientProfile.id)
    }

    suspend fun loadWorkspace(session: AppSession, admin: AdminProfile?): CoachingWorkspace = coroutineScope {
        val coaches = async { rows<CoachRow>(Tables.COACHES, COACH_COLUMNS).map { it.toDomain() } }
        val clients = async { rows<ClientDto>(Tables.CLIENTS, CLIENT_COLUMNS).map { it.toDomain() } }
        val plans = async {
            rows<TrainingPlanDto>(Tables.TRAINING_PLANS, PLAN_COLUMNS, activePlansOnly = true).map {
                val plan = it.toDomain()
                val weeks = ChronoUnit.WEEKS.between(LocalDate.parse(plan.startDate), LocalDate.now())
                plan.copy(currentWeek = (weeks + 1).coerceIn(1, plan.duration.weeks.toLong()).toInt())
            }
        }
        val sessions = async {
            rows<OneOnOneSessionDto>(Tables.ONE_ON_ONE_SESSIONS, SESSION_COLUMNS).map {
                val localDateTime = OffsetDateTime.parse(it.scheduledAt).atZoneSameInstant(ZoneId.systemDefault())
                    .toLocalDateTime().truncatedTo(ChronoUnit.MINUTES).toString().replace('T', ' ')
                it.toDomain().copy(scheduledDateTime = localDateTime)
            }.sortedBy { it.scheduledDateTime }
        }
        val gym = async { rows<DailyGymUploadDto>(Tables.DAILY_GYM_UPLOADS, GYM_COLUMNS).map { it.toDomain() } }
        val food = async { rows<DailyFoodUploadDto>(Tables.DAILY_FOOD_UPLOADS, FOOD_COLUMNS).map { it.toDomain() } }
        val roster = coaches.await()
        val assignedClients = clients.await()
        if (session.role == UserRole.COACH && roster.none { it.id == session.coachId && it.isActive }) {
            throw SignInProblem("This coach account is no longer active.")
        }
        if (session.role == UserRole.CLIENT && assignedClients.none { it.id == session.clientId }) {
            throw SignInProblem("This account isn't linked to a FitX client.")
        }
        CoachingWorkspace(
            session, admin, roster, assignedClients, plans.await(), sessions.await(), gym.await(), food.await()
        )
    }

    private suspend inline fun <reified T : Any> rows(
        table: String,
        fields: String,
        activePlansOnly: Boolean = false
    ): List<T> = buildList {
        var start = 0L
        do {
            val page = client.from(table).select(Columns.raw(fields)) {
                if (activePlansOnly) filter { eq("status", "active") }
                order("created_at", Order.DESCENDING)
                order("id", Order.ASCENDING)
                range(start, start + PAGE_SIZE - 1)
            }.decodeList<T>()
            addAll(page)
            start += page.size
        } while (page.size == PAGE_SIZE)
    }

    private suspend fun insert(table: String, fields: JsonObjectBuilder.() -> Unit) {
        client.from(table).insert(buildJsonObject {
            put("id", UUID.randomUUID().toString())
            fields()
        })
    }

    suspend fun addCoach(adminId: String, fullName: String, specialty: String, email: String) =
        insert(Tables.COACHES) {
            put("admin_id", adminId)
            put("full_name", fullName.trim())
            put("specialty", specialty.trim().ifBlank { "Personal Training" })
            put("email", email.trim().lowercase(Locale.ROOT))
        }

    suspend fun addClient(adminId: String, coachId: String, fullName: String, goal: String, requirements: String) =
        insert(Tables.CLIENTS) {
            put("admin_id", adminId)
            put("coach_id", coachId)
            put("full_name", fullName.trim())
            put("goal", goal.trim())
            put("requirements_notes", requirements.trim())
        }

    suspend fun assignPlan(coachId: String, clientId: String, title: String, duration: PlanDuration, focus: String) =
        insert(Tables.TRAINING_PLANS) {
            put("coach_id", coachId)
            put("client_id", clientId)
            put("title", title.trim())
            put("duration_weeks", duration.weeks)
            put("start_date", LocalDate.now().toString())
            put("goal_focus", focus.trim())
        }

    suspend fun scheduleSession(
        coachId: String, clientId: String, dateTime: String, durationMinutes: Int, topic: String, requirements: String
    ) = insert(Tables.ONE_ON_ONE_SESSIONS) {
        put("coach_id", coachId)
        put("client_id", clientId)
        put("scheduled_at", LocalDateTime.parse(dateTime.trim().replace(' ', 'T'))
            .atZone(ZoneId.systemDefault()).toInstant().toString())
        put("duration_minutes", durationMinutes)
        put("focus_topic", topic.trim())
        put("client_requirements", requirements.trim())
    }

    suspend fun submitGymUpload(
        clientId: String, title: String, exercises: String, durationMinutes: Int, effortRpe: Int, notes: String
    ) = insert(Tables.DAILY_GYM_UPLOADS) {
        put("client_id", clientId)
        put("session_date", LocalDate.now().toString())
        put("workout_title", title.trim())
        put("exercises_summary", exercises.trim())
        put("duration_minutes", durationMinutes)
        put("effort_rpe", effortRpe.coerceIn(1, 10))
        put("notes", notes.trim())
    }

    suspend fun submitFoodUpload(
        clientId: String, mealType: MealType, items: String, calories: Int, protein: Int, carbs: Int,
        fats: Int, waterLiters: Double, notes: String
    ) = insert(Tables.DAILY_FOOD_UPLOADS) {
        put("client_id", clientId)
        put("log_date", LocalDate.now().toString())
        put("meal_type", mealType.name.lowercase(Locale.ROOT))
        put("food_items", items.trim())
        put("calories", calories.coerceAtLeast(0))
        put("protein_g", protein.coerceAtLeast(0))
        put("carbs_g", carbs.coerceAtLeast(0))
        put("fats_g", fats.coerceAtLeast(0))
        put("water_liters", waterLiters.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0)
        put("notes", notes.trim())
    }

    suspend fun saveFeedback(function: String, uploadId: String, feedback: String) {
        val parameters: JsonObject = buildJsonObject {
            put("upload_id", uploadId)
            put("feedback", feedback.trim())
        }
        client.postgrest.rpc(function, parameters)
    }

    internal class SignInProblem(message: String) : Exception(message)

    private companion object {
        const val PAGE_SIZE = 250
        const val COACH_COLUMNS = "id,admin_id,full_name,specialty,email,is_active"
        const val CLIENT_COLUMNS = "id,admin_id,coach_id,client_code,full_name,goal,requirements_notes"
        const val PLAN_COLUMNS = "id,coach_id,client_id,title,duration_weeks,goal_focus,start_date"
        const val SESSION_COLUMNS = "id,coach_id,client_id,scheduled_at,duration_minutes,focus_topic,client_requirements,meeting_location,status"
        const val GYM_COLUMNS = "id,client_id,session_date,workout_title,exercises_summary,duration_minutes,effort_rpe,media_url,notes,coach_feedback"
        const val FOOD_COLUMNS = "id,client_id,log_date,meal_type,food_items,calories,protein_g,carbs_g,fats_g,water_liters,photo_url,notes,coach_feedback"
    }

    @Serializable
    private data class CoachRow(
        val id: String,
        @SerialName("admin_id") val adminId: String,
        @SerialName("full_name") val fullName: String,
        val specialty: String,
        val email: String,
        @SerialName("is_active") val isActive: Boolean
    ) {
        fun toDomain() = CoachProfile(id, adminId, fullName, specialty, email, isActive)
    }

    @Serializable
    private data class AdminRow(
        val id: String,
        @SerialName("full_name") val fullName: String,
        @SerialName("brand_name") val brandName: String,
        val email: String
    )
}
