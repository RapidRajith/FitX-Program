package com.fitx.program.domain.usecase

import com.fitx.program.domain.model.DailyFoodUpload

data class DailyMacroSummary(
    val date: String,
    val mealCount: Int,
    val totalCalories: Int,
    val totalProteinGrams: Int,
    val totalCarbsGrams: Int,
    val totalFatsGrams: Int,
    val totalWaterLiters: Double
)

object MacroSummaryCalculator {

    fun summarizeForDate(
        uploads: List<DailyFoodUpload>,
        clientId: String,
        date: String
    ): DailyMacroSummary {
        val matching = uploads.filter { it.clientId == clientId && it.date == date }
        return aggregate(date = date, uploads = matching)
    }

    fun summarizeByDate(
        uploads: List<DailyFoodUpload>,
        clientId: String
    ): List<DailyMacroSummary> {
        return uploads
            .filter { it.clientId == clientId }
            .groupBy { it.date }
            .entries
            .sortedByDescending { it.key }
            .map { (date, items) -> aggregate(date = date, uploads = items) }
    }

    private fun aggregate(date: String, uploads: List<DailyFoodUpload>): DailyMacroSummary {
        return DailyMacroSummary(
            date = date,
            mealCount = uploads.size,
            totalCalories = uploads.sumOf { it.calories },
            totalProteinGrams = uploads.sumOf { it.proteinGrams },
            totalCarbsGrams = uploads.sumOf { it.carbsGrams },
            totalFatsGrams = uploads.sumOf { it.fatsGrams },
            totalWaterLiters = uploads.sumOf { it.waterLiters }
        )
    }
}
