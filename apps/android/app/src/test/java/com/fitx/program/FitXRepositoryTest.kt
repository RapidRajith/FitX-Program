package com.fitx.program

import com.fitx.program.data.local.InMemoryFitXRepository
import com.fitx.program.domain.model.MealType
import com.fitx.program.domain.model.PlanDuration
import com.fitx.program.domain.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FitXRepositoryTest {

    @Test
    fun `admin creates coach and client with unique client ID`() {
        val repo = InMemoryFitXRepository()
        repo.signInAsAdmin()
        assertEquals(UserRole.ADMIN, repo.currentSession.value?.role)

        val coach = repo.addCoach(
            fullName = "Coach Elena Vance",
            specialty = "Powerlifting",
            email = "elena@fitxprogram.com"
        )
        val client = repo.addClient(
            coachId = coach.id,
            fullName = "Sam Rivera",
            goal = "Strength Gain",
            requirementsNotes = "3 days/week barbell focus"
        )

        assertTrue(client.clientCode.startsWith("FX-CL-"))
        assertEquals(coach.id, client.coachId)
    }

    @Test
    fun `client signs in using unique client code`() {
        val repo = InMemoryFitXRepository()

        val success = repo.signInAsClientByCode("fx-cl-1001")
        assertTrue(success.isSuccess)
        assertEquals(UserRole.CLIENT, repo.currentSession.value?.role)

        val failure = repo.signInAsClientByCode("FX-CL-9999")
        assertTrue(failure.isFailure)
    }

    @Test
    fun `coach assigns 4 8 12 week plan and schedules 1-on-1 session`() {
        val repo = InMemoryFitXRepository()
        val coachId = repo.coaches.value.first().id
        val clientId = repo.clients.value.first().id

        val plan = repo.assignTrainingPlan(
            coachId = coachId,
            clientId = clientId,
            title = "4-Week Mobility & Core",
            duration = PlanDuration.FOUR_WEEKS,
            goalFocus = "Posture and shoulder health"
        )
        assertEquals(4, plan.duration.weeks)
        assertTrue(repo.plans.value.any { it.id == plan.id })

        val session = repo.scheduleOneOnOneSession(
            coachId = coachId,
            clientId = clientId,
            scheduledDateTime = "2026-12-15 17:00",
            durationMinutes = 45,
            focusTopic = "Squat Depth & Bracing",
            clientRequirements = "Ankle mobility check"
        )
        assertEquals(clientId, session.clientId)
        assertTrue(repo.sessions.value.any { it.id == session.id })
    }

    @Test
    fun `client submits daily gym and food uploads and coach leaves feedback`() {
        val repo = InMemoryFitXRepository()
        val clientId = repo.clients.value.first().id

        val gym = repo.submitDailyGymUpload(
            clientId = clientId,
            workoutTitle = "Lower Body Day",
            exercisesSummary = "Back Squat 4x6 @ 100kg, RDL 3x8 @ 90kg",
            durationMinutes = 55,
            effortRpe = 8,
            mediaUri = "content://fitx/squat.mp4",
            notes = "Felt strong on final set"
        )
        val food = repo.submitDailyFoodUpload(
            clientId = clientId,
            mealType = MealType.DINNER,
            foodItems = "Salmon 200g, sweet potato 250g, asparagus",
            calories = 640,
            proteinGrams = 48,
            carbsGrams = 56,
            fatsGrams = 22,
            waterLiters = 2.5,
            photoUri = null,
            notes = "Hit daily protein target"
        )

        repo.addGymUploadFeedback(gym.id, "Solid depth—keep bracing hard.")
        repo.addFoodUploadFeedback(food.id, "Great macro balance.")

        assertEquals("Solid depth—keep bracing hard.", repo.gymUploads.value.first { it.id == gym.id }.coachFeedback)
        assertEquals("Great macro balance.", repo.foodUploads.value.first { it.id == food.id }.coachFeedback)
    }
}
