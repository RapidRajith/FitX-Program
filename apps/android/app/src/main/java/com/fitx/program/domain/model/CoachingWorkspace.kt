package com.fitx.program.domain.model

data class CoachingWorkspace(
    val session: AppSession,
    val admin: AdminProfile?,
    val coaches: List<CoachProfile>,
    val clients: List<ClientProfile>,
    val plans: List<TrainingPlan>,
    val sessions: List<OneOnOneSession>,
    val gymUploads: List<DailyGymUpload>,
    val foodUploads: List<DailyFoodUpload>
)
