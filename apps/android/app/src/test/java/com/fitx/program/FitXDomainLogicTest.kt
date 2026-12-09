package com.fitx.program

import com.fitx.program.data.local.OfflineUploadQueue
import com.fitx.program.data.local.SyncStatus
import com.fitx.program.data.remote.DailyFoodUploadDto
import com.fitx.program.data.remote.TrainingPlanDto
import com.fitx.program.domain.model.DailyFoodUpload
import com.fitx.program.domain.model.DailyGymUpload
import com.fitx.program.domain.model.MealType
import com.fitx.program.domain.model.PlanDuration
import com.fitx.program.domain.usecase.MacroSummaryCalculator
import com.fitx.program.domain.usecase.RestTimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FitXDomainLogicTest {

    @Test
    fun `macro summary aggregates calories macros and water for a date`() {
        val uploads = listOf(
            DailyFoodUpload(
                id = "f1",
                clientId = "c1",
                date = "2026-12-09",
                mealType = MealType.BREAKFAST,
                foodItems = "Oats + Whey",
                calories = 450,
                proteinGrams = 38,
                carbsGrams = 55,
                fatsGrams = 9,
                waterLiters = 1.0
            ),
            DailyFoodUpload(
                id = "f2",
                clientId = "c1",
                date = "2026-12-09",
                mealType = MealType.LUNCH,
                foodItems = "Chicken + Rice",
                calories = 650,
                proteinGrams = 52,
                carbsGrams = 70,
                fatsGrams = 14,
                waterLiters = 1.5
            ),
            DailyFoodUpload(
                id = "f3",
                clientId = "c2",
                date = "2026-12-09",
                mealType = MealType.DINNER,
                foodItems = "Other client meal",
                calories = 900,
                proteinGrams = 60,
                carbsGrams = 80,
                fatsGrams = 30,
                waterLiters = 2.0
            )
        )

        val summary = MacroSummaryCalculator.summarizeForDate(uploads, clientId = "c1", date = "2026-12-09")
        assertEquals(2, summary.mealCount)
        assertEquals(1100, summary.totalCalories)
        assertEquals(90, summary.totalProteinGrams)
        assertEquals(125, summary.totalCarbsGrams)
        assertEquals(23, summary.totalFatsGrams)
        assertEquals(2.5, summary.totalWaterLiters, 0.001)
    }

    @Test
    fun `rest timer calculates remaining seconds from wall clock timestamps`() {
        val startMillis = 1_000_000L
        var timer = RestTimerState.start(durationSeconds = 90, nowMillis = startMillis)

        assertTrue(timer.isActive)
        assertEquals(90, timer.remainingSeconds(startMillis))
        assertEquals(45, timer.remainingSeconds(startMillis + 45_000L))
        assertFalse(timer.isFinished(startMillis + 45_000L))

        timer = timer.adjust(deltaSeconds = 15, nowMillis = startMillis + 45_000L)
        assertEquals(60, timer.remainingSeconds(startMillis + 45_000L))
        assertTrue(timer.isFinished(startMillis + 105_000L))
    }

    @Test
    fun `offline upload queue tracks pending failed and synced states`() {
        val queue = OfflineUploadQueue()
        val gym = DailyGymUpload(
            id = "g1",
            clientId = "c1",
            date = "2026-12-09",
            workoutTitle = "Pull Day",
            exercisesSummary = "Pull-ups 4x8",
            durationMinutes = 40,
            effortRpe = 8
        )
        val food = DailyFoodUpload(
            id = "f1",
            clientId = "c1",
            date = "2026-12-09",
            mealType = MealType.SNACK,
            foodItems = "Greek yogurt",
            calories = 180,
            proteinGrams = 18,
            carbsGrams = 12,
            fatsGrams = 5
        )

        queue.enqueueGymUpload(gym, nowMillis = 1000L)
        queue.enqueueFoodUpload(food, nowMillis = 2000L)
        assertEquals(2, queue.pendingItems().size)

        val firstPass = queue.flush { item ->
            if (item.queueId.contains("gym")) Result.success(Unit)
            else Result.failure(IllegalStateException("Network timeout"))
        }
        assertEquals(1, firstPass.syncedCount)
        assertEquals(1, firstPass.failedCount)
        assertEquals(1, queue.pendingItems().size)
        assertEquals(SyncStatus.FAILED, queue.pendingItems().first().syncStatus)

        val secondPass = queue.flush { Result.success(Unit) }
        assertEquals(1, secondPass.syncedCount)
        assertEquals(0, secondPass.failedCount)
        assertTrue(queue.pendingItems().isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `training plan dto rejects durations outside 4 8 or 12 weeks`() {
        TrainingPlanDto(
            id = "p1",
            coachId = "coach-1",
            clientId = "c1",
            title = "Invalid 6-week plan",
            durationWeeks = 6,
            goalFocus = "Test",
            startDate = "2026-12-09"
        ).toDomain()
    }

    @Test
    fun `training plan and food upload dtos map cleanly to domain models`() {
        val plan = TrainingPlanDto(
            id = "p1",
            coachId = "coach-1",
            clientId = "c1",
            title = "12-Week Lean Mass",
            durationWeeks = 12,
            goalFocus = "Hypertrophy",
            startDate = "2026-12-09"
        ).toDomain()
        assertEquals(PlanDuration.TWELVE_WEEKS, plan.duration)

        val food = DailyFoodUploadDto(
            id = "f1",
            clientId = "c1",
            logDate = "2026-12-09",
            mealType = "breakfast",
            foodItems = "Eggs & toast",
            calories = 420,
            proteinG = 28,
            carbsG = 35,
            fatsG = 18,
            waterLiters = 0.5,
            photoUrl = null,
            notes = "",
            coachFeedback = ""
        ).toDomain()
        assertEquals(MealType.BREAKFAST, food.mealType)
    }
}
