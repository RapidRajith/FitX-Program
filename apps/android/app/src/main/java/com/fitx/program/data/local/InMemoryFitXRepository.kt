package com.fitx.program.data.local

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
import com.fitx.program.domain.model.UserRole
import com.fitx.program.domain.repository.FitXRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.util.UUID

/**
 * Runs the local coaching flows. Android supplies a SQLite store, while unit tests can use
 * the same behavior without a database.
 */
class InMemoryFitXRepository internal constructor(private val store: FitXLocalStore?) : FitXRepository {
    constructor() : this(null)

    private val defaultAdmin = AdminProfile(
        id = "admin-1",
        fullName = "Alex Mercer",
        brandName = "FitX Elite Coaching",
        email = "alex@fitxprogram.com"
    )

    private val _admin = MutableStateFlow(defaultAdmin)
    override val admin: StateFlow<AdminProfile> = _admin.asStateFlow()

    private val _coaches = MutableStateFlow(
        listOf(
            CoachProfile(
                id = "coach-1",
                adminId = defaultAdmin.id,
                fullName = "Coach Maya Lin",
                specialty = "Hypertrophy & Strength",
                email = "maya@fitxprogram.com"
            ),
            CoachProfile(
                id = "coach-2",
                adminId = defaultAdmin.id,
                fullName = "Coach Marcus Reed",
                specialty = "Fat Loss & Conditioning",
                email = "marcus@fitxprogram.com"
            )
        )
    )
    override val coaches: StateFlow<List<CoachProfile>> = _coaches.asStateFlow()

    private var nextClientSeq = 1004

    private val _clients = MutableStateFlow(
        listOf(
            ClientProfile(
                id = "client-1",
                adminId = defaultAdmin.id,
                coachId = "coach-1",
                clientCode = "FX-CL-1001",
                fullName = "Jordan Blake",
                goal = "Lean Muscle Gain",
                requirementsNotes = "4 days/week gym access, mild left shoulder impingement"
            ),
            ClientProfile(
                id = "client-2",
                adminId = defaultAdmin.id,
                coachId = "coach-1",
                clientCode = "FX-CL-1002",
                fullName = "Priya Nair",
                goal = "Strength & Mobility",
                requirementsNotes = "5 days/week, prefers morning 1-on-1 check-ins"
            ),
            ClientProfile(
                id = "client-3",
                adminId = defaultAdmin.id,
                coachId = "coach-2",
                clientCode = "FX-CL-1003",
                fullName = "Daniel Ortiz",
                goal = "12-Week Body Recomp",
                requirementsNotes = "Home dumbbells + weekend gym, vegetarian macros"
            )
        )
    )
    override val clients: StateFlow<List<ClientProfile>> = _clients.asStateFlow()

    private val _plans = MutableStateFlow(
        listOf(
            TrainingPlan(
                id = "plan-1",
                coachId = "coach-1",
                clientId = "client-1",
                title = "Upper/Lower Hypertrophy Block",
                duration = PlanDuration.EIGHT_WEEKS,
                goalFocus = "Shoulder-safe progressive overload",
                startDate = LocalDate.now().minusWeeks(2).toString(),
                currentWeek = 3
            ),
            TrainingPlan(
                id = "plan-2",
                coachId = "coach-2",
                clientId = "client-3",
                title = "12-Week Recomp Accelerator",
                duration = PlanDuration.TWELVE_WEEKS,
                goalFocus = "Calorie deficit + 4-day compound split",
                startDate = LocalDate.now().minusWeeks(1).toString(),
                currentWeek = 2
            )
        )
    )
    override val plans: StateFlow<List<TrainingPlan>> = _plans.asStateFlow()

    private val _sessions = MutableStateFlow(
        listOf(
            OneOnOneSession(
                id = "session-1",
                coachId = "coach-1",
                clientId = "client-1",
                scheduledDateTime = "${LocalDate.now().plusDays(1)} 18:00",
                durationMinutes = 45,
                focusTopic = "Incline Press Form & Scapular Control",
                clientRequirements = "Check left shoulder comfort at 70% working weight"
            ),
            OneOnOneSession(
                id = "session-2",
                coachId = "coach-2",
                clientId = "client-3",
                scheduledDateTime = "${LocalDate.now().plusDays(2)} 08:30",
                durationMinutes = 30,
                focusTopic = "Macro & Step Count Calibration",
                clientRequirements = "Adjust vegetarian protein targets"
            )
        )
    )
    override val sessions: StateFlow<List<OneOnOneSession>> = _sessions.asStateFlow()

    private val _gymUploads = MutableStateFlow(
        listOf(
            DailyGymUpload(
                id = "gym-1",
                clientId = "client-1",
                date = LocalDate.now().toString(),
                workoutTitle = "Upper Body Push/Pull",
                exercisesSummary = "DB Incline Press 4x10 @ 22.5kg, Chest-Supported Row 4x12 @ 45kg, Lateral Raises 3x15 @ 8kg",
                durationMinutes = 52,
                effortRpe = 8,
                mediaUri = "content://fitx/demo/incline_press_clip.mp4",
                notes = "Left shoulder felt stable with neutral grip.",
                coachFeedback = "Great scapular retraction—bump DBs to 25kg next week."
            )
        )
    )
    override val gymUploads: StateFlow<List<DailyGymUpload>> = _gymUploads.asStateFlow()

    private val _foodUploads = MutableStateFlow(
        listOf(
            DailyFoodUpload(
                id = "food-1",
                clientId = "client-1",
                date = LocalDate.now().toString(),
                mealType = MealType.LUNCH,
                foodItems = "Grilled chicken breast (180g), jasmine rice (200g), steamed broccoli",
                calories = 620,
                proteinGrams = 54,
                carbsGrams = 68,
                fatsGrams = 12,
                waterLiters = 1.5,
                photoUri = "content://fitx/demo/lunch_bowl.jpg",
                notes = "Post-workout meal"
            )
        )
    )
    override val foodUploads: StateFlow<List<DailyFoodUpload>> = _foodUploads.asStateFlow()

    private val _currentSession = MutableStateFlow<AppSession?>(null)
    override val currentSession: StateFlow<AppSession?> = _currentSession.asStateFlow()

    init {
        store?.loadOrSeed(
            FitXLocalData(
                _admin.value, _coaches.value, _clients.value, _plans.value,
                _sessions.value, _gymUploads.value, _foodUploads.value
            )
        )?.let { data ->
            _admin.value = data.admin
            _coaches.value = data.coaches
            _clients.value = data.clients
            _plans.value = data.plans
            _sessions.value = data.sessions
            _gymUploads.value = data.gymUploads
            _foodUploads.value = data.foodUploads
            nextClientSeq = (_clients.value.maxOfOrNull {
                it.clientCode.removePrefix("FX-CL-").toIntOrNull() ?: 0
            } ?: 0).coerceAtLeast(1003) + 1
        }
    }

    override fun signInAsAdmin() {
        _currentSession.value = AppSession(
            role = UserRole.ADMIN,
            adminId = _admin.value.id
        )
    }

    override fun signInAsCoach(coachId: String) {
        val coach = _coaches.value.firstOrNull { it.id == coachId } ?: return
        _currentSession.value = AppSession(
            role = UserRole.COACH,
            adminId = coach.adminId,
            coachId = coach.id
        )
    }

    override fun signInAsClientByCode(clientCode: String): Result<ClientProfile> {
        val normalized = clientCode.trim().uppercase()
        val client = _clients.value.firstOrNull { it.clientCode.uppercase() == normalized }
            ?: return Result.failure(IllegalArgumentException("No client found with ID \"$clientCode\""))
        _currentSession.value = AppSession(
            role = UserRole.CLIENT,
            adminId = client.adminId,
            coachId = client.coachId,
            clientId = client.id
        )
        return Result.success(client)
    }

    override fun signOut() {
        _currentSession.value = null
    }

    @Synchronized
    override fun addCoach(fullName: String, specialty: String, email: String): CoachProfile {
        val created = CoachProfile(
            id = "coach-${UUID.randomUUID()}",
            adminId = _admin.value.id,
            fullName = fullName.trim(),
            specialty = specialty.trim().ifEmpty { "Personal Training" },
            email = email.trim()
        )
        store?.save(created)
        _coaches.value = _coaches.value + created
        return created
    }

    @Synchronized
    override fun addClient(
        coachId: String,
        fullName: String,
        goal: String,
        requirementsNotes: String
    ): ClientProfile {
        val code = "FX-CL-$nextClientSeq"
        val created = ClientProfile(
            id = "client-${UUID.randomUUID()}",
            adminId = _admin.value.id,
            coachId = coachId,
            clientCode = code,
            fullName = fullName.trim(),
            goal = goal.trim(),
            requirementsNotes = requirementsNotes.trim()
        )
        store?.save(created)
        nextClientSeq++
        _clients.value = _clients.value + created
        return created
    }

    @Synchronized
    override fun reassignClient(clientId: String, newCoachId: String) {
        val updated = _clients.value.firstOrNull { it.id == clientId }?.copy(coachId = newCoachId) ?: return
        store?.save(updated)
        _clients.value = _clients.value.map { if (it.id == clientId) updated else it }
    }

    @Synchronized
    override fun assignTrainingPlan(
        coachId: String,
        clientId: String,
        title: String,
        duration: PlanDuration,
        goalFocus: String
    ): TrainingPlan {
        val created = TrainingPlan(
            id = "plan-${UUID.randomUUID()}",
            coachId = coachId,
            clientId = clientId,
            title = title.trim(),
            duration = duration,
            goalFocus = goalFocus.trim(),
            startDate = LocalDate.now().toString(),
            currentWeek = 1
        )
        store?.save(created)
        _plans.value = listOf(created) + _plans.value
        return created
    }

    @Synchronized
    override fun scheduleOneOnOneSession(
        coachId: String,
        clientId: String,
        scheduledDateTime: String,
        durationMinutes: Int,
        focusTopic: String,
        clientRequirements: String
    ): OneOnOneSession {
        val created = OneOnOneSession(
            id = "session-${UUID.randomUUID()}",
            coachId = coachId,
            clientId = clientId,
            scheduledDateTime = scheduledDateTime.trim(),
            durationMinutes = durationMinutes,
            focusTopic = focusTopic.trim(),
            clientRequirements = clientRequirements.trim()
        )
        store?.save(created)
        _sessions.value = listOf(created) + _sessions.value
        return created
    }

    @Synchronized
    override fun submitDailyGymUpload(
        clientId: String,
        workoutTitle: String,
        exercisesSummary: String,
        durationMinutes: Int,
        effortRpe: Int,
        mediaUri: String?,
        notes: String
    ): DailyGymUpload {
        val created = DailyGymUpload(
            id = "gym-${UUID.randomUUID()}",
            clientId = clientId,
            date = LocalDate.now().toString(),
            workoutTitle = workoutTitle.trim(),
            exercisesSummary = exercisesSummary.trim(),
            durationMinutes = durationMinutes,
            effortRpe = effortRpe.coerceIn(1, 10),
            mediaUri = mediaUri?.takeIf { it.isNotBlank() },
            notes = notes.trim()
        )
        store?.save(created)
        _gymUploads.value = listOf(created) + _gymUploads.value
        return created
    }

    @Synchronized
    override fun submitDailyFoodUpload(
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
    ): DailyFoodUpload {
        val created = DailyFoodUpload(
            id = "food-${UUID.randomUUID()}",
            clientId = clientId,
            date = LocalDate.now().toString(),
            mealType = mealType,
            foodItems = foodItems.trim(),
            calories = calories.coerceAtLeast(0),
            proteinGrams = proteinGrams.coerceAtLeast(0),
            carbsGrams = carbsGrams.coerceAtLeast(0),
            fatsGrams = fatsGrams.coerceAtLeast(0),
            waterLiters = waterLiters.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
            photoUri = photoUri?.takeIf { it.isNotBlank() },
            notes = notes.trim()
        )
        store?.save(created)
        _foodUploads.value = listOf(created) + _foodUploads.value
        return created
    }

    @Synchronized
    override fun addGymUploadFeedback(uploadId: String, feedback: String) {
        val updated = _gymUploads.value.firstOrNull { it.id == uploadId }
            ?.copy(coachFeedback = feedback.trim()) ?: return
        store?.save(updated)
        _gymUploads.value = _gymUploads.value.map { if (it.id == uploadId) updated else it }
    }

    @Synchronized
    override fun addFoodUploadFeedback(uploadId: String, feedback: String) {
        val updated = _foodUploads.value.firstOrNull { it.id == uploadId }
            ?.copy(coachFeedback = feedback.trim()) ?: return
        store?.save(updated)
        _foodUploads.value = _foodUploads.value.map { if (it.id == uploadId) updated else it }
    }
}
