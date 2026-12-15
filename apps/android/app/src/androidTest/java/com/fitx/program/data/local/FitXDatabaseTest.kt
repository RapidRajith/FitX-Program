package com.fitx.program.data.local

import androidx.test.platform.app.InstrumentationRegistry
import com.fitx.program.domain.model.MealType
import com.fitx.program.domain.model.PlanDuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.UUID

class FitXDatabaseTest {
    @Test
    fun coachingRecordsSurviveReopeningTheDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "fitx-test-${UUID.randomUUID()}.db"

        try {
            val saved = FitXDatabase(context, databaseName).use { database ->
                val repository = InMemoryFitXRepository(database)
                val coach = repository.addCoach("Sam Coach", "Strength", "sam@example.test")
                val client = repository.addClient("coach-1", "Test Client", "Strength", "Evenings")
                repository.reassignClient(client.id, coach.id)
                repository.assignTrainingPlan(
                    coach.id, client.id, "Strength plan", PlanDuration.FOUR_WEEKS, "Technique"
                )
                repository.scheduleOneOnOneSession(
                    coach.id, client.id, "2030-01-02 18:00", 30, "Squat review", "Evenings"
                )
                val gym = repository.submitDailyGymUpload(
                    client.id, "Squats", "3 sets of 5", 45, 7, null, "Felt good"
                )
                val food = repository.submitDailyFoodUpload(
                    client.id, MealType.LUNCH, "Rice bowl", 600, 35, 70, 15, 1.25, null, ""
                )
                repository.addGymUploadFeedback(gym.id, "Good depth")
                repository.addFoodUploadFeedback(food.id, "Add a vegetable")
                FitXLocalData(
                    repository.admin.value, repository.coaches.value, repository.clients.value,
                    repository.plans.value, repository.sessions.value,
                    repository.gymUploads.value, repository.foodUploads.value
                )
            }

            FitXDatabase(context, databaseName).use { database ->
                val reopened = InMemoryFitXRepository(database)

                assertEquals(saved.admin, reopened.admin.value)
                assertEquals(saved.coaches, reopened.coaches.value)
                assertEquals(saved.clients, reopened.clients.value)
                assertEquals(saved.plans, reopened.plans.value)
                assertEquals(saved.sessions, reopened.sessions.value)
                assertEquals(saved.gymUploads, reopened.gymUploads.value)
                assertEquals(saved.foodUploads, reopened.foodUploads.value)
                assertEquals("Good depth", reopened.gymUploads.value.first().coachFeedback)
                assertEquals("Add a vegetable", reopened.foodUploads.value.first().coachFeedback)
                assertNull(reopened.currentSession.value)
                val client = reopened.signInAsClientByCode("FX-CL-1004").getOrThrow()
                assertEquals(saved.coaches.last().id, client.coachId)
                val next = reopened.addClient(client.coachId, "Next Client", "Strength", "")
                assertEquals("FX-CL-1005", next.clientCode)
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }
}
