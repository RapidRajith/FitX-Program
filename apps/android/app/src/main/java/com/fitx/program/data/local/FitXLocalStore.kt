package com.fitx.program.data.local

import com.fitx.program.domain.model.AdminProfile
import com.fitx.program.domain.model.ClientProfile
import com.fitx.program.domain.model.CoachProfile
import com.fitx.program.domain.model.DailyFoodUpload
import com.fitx.program.domain.model.DailyGymUpload
import com.fitx.program.domain.model.OneOnOneSession
import com.fitx.program.domain.model.TrainingPlan

internal data class FitXLocalData(
    val admin: AdminProfile,
    val coaches: List<CoachProfile>,
    val clients: List<ClientProfile>,
    val plans: List<TrainingPlan>,
    val sessions: List<OneOnOneSession>,
    val gymUploads: List<DailyGymUpload>,
    val foodUploads: List<DailyFoodUpload>
)

internal interface FitXLocalStore {
    fun loadOrSeed(seed: FitXLocalData): FitXLocalData
    fun save(coach: CoachProfile)
    fun save(client: ClientProfile)
    fun save(plan: TrainingPlan)
    fun save(session: OneOnOneSession)
    fun save(upload: DailyGymUpload)
    fun save(upload: DailyFoodUpload)
}
