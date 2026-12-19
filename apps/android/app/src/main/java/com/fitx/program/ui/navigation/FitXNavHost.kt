package com.fitx.program.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.fitx.program.domain.model.CoachingWorkspace
import com.fitx.program.data.remote.LogAttachment
import com.fitx.program.domain.model.UserRole
import com.fitx.program.ui.CoachingActions
import com.fitx.program.ui.FitXViewModel
import com.fitx.program.ui.screens.admin.AdminDashboardScreen
import com.fitx.program.ui.screens.auth.RoleLoginScreen
import com.fitx.program.ui.screens.client.ClientHomeScreen
import com.fitx.program.ui.screens.client.DailyUploadScreen
import com.fitx.program.ui.screens.coach.CoachDashboardScreen

@Composable
fun FitXAppRoot(viewModel: FitXViewModel, onOpenCloud: (() -> Unit)? = null) {
    val admin by viewModel.admin.collectAsState()
    val coaches by viewModel.coaches.collectAsState()
    val clients by viewModel.clients.collectAsState()
    val plans by viewModel.plans.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val gymUploads by viewModel.gymUploads.collectAsState()
    val foodUploads by viewModel.foodUploads.collectAsState()
    val currentSession by viewModel.currentSession.collectAsState()

    val session = currentSession
    if (session == null) {
        RoleLoginScreen(
            admin = admin,
            coaches = coaches,
            clients = clients,
            onSignInAdmin = viewModel::signInAsAdmin,
            onSignInCoach = viewModel::signInAsCoach,
            onSignInClientByCode = viewModel::signInAsClientByCode,
            onOpenCloud = onOpenCloud
        )
    } else {
        CoachingScreens(
            workspace = CoachingWorkspace(session, admin, coaches, clients, plans, sessions, gymUploads, foodUploads),
            actions = viewModel
        )
    }
}

@Composable
fun CoachingScreens(
    workspace: CoachingWorkspace,
    actions: CoachingActions,
    cloudMode: Boolean = false,
    onOpenAttachment: ((LogAttachment, String) -> Unit)? = null
) {
    val (session, admin, coaches, clients, plans, sessions, gymUploads, foodUploads) = workspace
    var showDailyUploadPage by remember(session) { mutableStateOf(false) }
    when (session.role) {
        UserRole.ADMIN -> AdminDashboardScreen(
            admin = requireNotNull(admin),
            coaches = coaches,
            clients = clients,
            plans = plans,
            onAddCoach = actions::addCoach,
            onAddClient = actions::addClient,
            onSignOut = actions::signOut
        )

        UserRole.COACH -> {
            val coach = coaches.firstOrNull { it.id == session.coachId }
            if (coach != null) {
                CoachDashboardScreen(
                    coach = coach,
                    assignedClients = clients.filter { it.coachId == coach.id },
                    plans = plans,
                    sessions = sessions,
                    gymUploads = gymUploads,
                    foodUploads = foodUploads,
                    onAssignPlan = { clientId, title, duration, focus ->
                        actions.assignPlan(coach.id, clientId, title, duration, focus)
                    },
                    onScheduleSession = { clientId, dateTime, mins, topic, req ->
                        actions.scheduleSession(coach.id, clientId, dateTime, mins, topic, req)
                    },
                    onAddGymFeedback = actions::addGymFeedback,
                    onAddFoodFeedback = actions::addFoodFeedback,
                    onOpenAttachment = onOpenAttachment,
                    onSignOut = actions::signOut
                )
            }
        }

        UserRole.CLIENT -> {
            val client = clients.firstOrNull { it.id == session.clientId }
            if (client != null) {
                if (showDailyUploadPage) {
                    DailyUploadScreen(
                        client = client,
                        onSubmitGymUpload = { title, summary, mins, rpe, media, notes ->
                            actions.submitGymUpload(client.id, title, summary, mins, rpe, media, notes)
                        },
                        onSubmitFoodUpload = { mealType, items, cals, p, c, f, water, photo, notes ->
                            actions.submitFoodUpload(client.id, mealType, items, cals, p, c, f, water, photo, notes)
                        },
                        onBack = { showDailyUploadPage = false },
                        cloudMode = cloudMode
                    )
                } else {
                    ClientHomeScreen(
                        client = client,
                        coach = coaches.firstOrNull { it.id == client.coachId },
                        plans = plans,
                        sessions = sessions,
                        gymUploads = gymUploads,
                        foodUploads = foodUploads,
                        onOpenAttachment = onOpenAttachment,
                        onOpenDailyUpload = { showDailyUploadPage = true },
                        onSignOut = actions::signOut
                    )
                }
            }
        }
    }
}
