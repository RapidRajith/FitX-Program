package com.fitx.program.domain.model

enum class UserRole(val label: String) {
    ADMIN("Admin (Fitness Influencer)"),
    COACH("Coach"),
    CLIENT("Client")
}

enum class PlanDuration(val weeks: Int, val label: String) {
    FOUR_WEEKS(4, "4 Weeks"),
    EIGHT_WEEKS(8, "8 Weeks"),
    TWELVE_WEEKS(12, "12 Weeks")
}

enum class MealType(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACK("Snack")
}

enum class SessionStatus(val label: String) {
    SCHEDULED("Scheduled"),
    COMPLETED("Completed"),
    CANCELED("Canceled")
}

data class AdminProfile(
    val id: String,
    val fullName: String,
    val brandName: String,
    val email: String
)

data class CoachProfile(
    val id: String,
    val adminId: String,
    val fullName: String,
    val specialty: String,
    val email: String,
    val isActive: Boolean = true
)

data class ClientProfile(
    val id: String,
    val adminId: String,
    val coachId: String,
    val clientCode: String,
    val fullName: String,
    val goal: String,
    val requirementsNotes: String
)

data class TrainingPlan(
    val id: String,
    val coachId: String,
    val clientId: String,
    val title: String,
    val duration: PlanDuration,
    val goalFocus: String,
    val startDate: String,
    val currentWeek: Int = 1
)

data class OneOnOneSession(
    val id: String,
    val coachId: String,
    val clientId: String,
    val scheduledDateTime: String,
    val durationMinutes: Int,
    val focusTopic: String,
    val clientRequirements: String,
    val location: String = "In-App Video / Gym Floor",
    val status: SessionStatus = SessionStatus.SCHEDULED
)

data class DailyGymUpload(
    val id: String,
    val clientId: String,
    val date: String,
    val workoutTitle: String,
    val exercisesSummary: String,
    val durationMinutes: Int,
    val effortRpe: Int,
    val mediaUri: String? = null,
    val notes: String = "",
    val coachFeedback: String = ""
)

data class DailyFoodUpload(
    val id: String,
    val clientId: String,
    val date: String,
    val mealType: MealType,
    val foodItems: String,
    val calories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatsGrams: Int,
    val waterLiters: Double = 0.0,
    val photoUri: String? = null,
    val notes: String = "",
    val coachFeedback: String = ""
)

data class AppSession(
    val role: UserRole,
    val adminId: String? = null,
    val coachId: String? = null,
    val clientId: String? = null
)
