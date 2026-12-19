package com.fitx.program.ui.screens.coach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitx.program.domain.model.ClientProfile
import com.fitx.program.domain.model.CoachProfile
import com.fitx.program.domain.model.DailyFoodUpload
import com.fitx.program.domain.model.DailyGymUpload
import com.fitx.program.domain.model.OneOnOneSession
import com.fitx.program.domain.model.PlanDuration
import com.fitx.program.domain.model.TrainingPlan
import com.fitx.program.data.remote.LogAttachment
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachDashboardScreen(
    coach: CoachProfile,
    assignedClients: List<ClientProfile>,
    plans: List<TrainingPlan>,
    sessions: List<OneOnOneSession>,
    gymUploads: List<DailyGymUpload>,
    foodUploads: List<DailyFoodUpload>,
    onAssignPlan: (clientId: String, title: String, duration: PlanDuration, goalFocus: String) -> Unit,
    onScheduleSession: (
        clientId: String,
        dateTime: String,
        durationMinutes: Int,
        focusTopic: String,
        requirements: String
    ) -> Unit,
    onAddGymFeedback: suspend (uploadId: String, feedback: String) -> Boolean,
    onAddFoodFeedback: suspend (uploadId: String, feedback: String) -> Boolean,
    onOpenAttachment: ((LogAttachment, String) -> Unit)? = null,
    onSignOut: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var planTargetClient by remember { mutableStateOf<ClientProfile?>(null) }
    var sessionTargetClient by remember { mutableStateOf<ClientProfile?>(null) }

    val assignedClientIds = assignedClients.map { it.id }.toSet()
    val coachSessions = sessions.filter { it.coachId == coach.id }
    val clientGymUploads = gymUploads.filter { it.clientId in assignedClientIds }
    val clientFoodUploads = foodUploads.filter { it.clientId in assignedClientIds }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(coach.fullName, fontWeight = FontWeight.Bold)
                        Text(coach.specialty, style = MaterialTheme.typography.labelMedium)
                    }
                },
                actions = {
                    IconButton(onClick = onSignOut) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Switch Role")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Clients") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("1-on-1s") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Daily Logs") })
            }

            when (selectedTab) {
                0 -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(assignedClients, key = { it.id }) { client ->
                        val activePlan = plans.firstOrNull { it.clientId == client.id }
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(client.fullName, fontWeight = FontWeight.SemiBold)
                                    Badge { Text(client.clientCode) }
                                }
                                Text("Goal: ${client.goal}", style = MaterialTheme.typography.bodySmall)
                                if (client.requirementsNotes.isNotBlank()) {
                                    Text(
                                        "Requirements: ${client.requirementsNotes}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    activePlan?.let {
                                        "Active Plan: ${it.title} (${it.duration.label} · Week ${it.currentWeek})"
                                    } ?: "No 4/8/12-week plan assigned",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { planTargetClient = client },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Assign Plan") }
                                    OutlinedButton(
                                        onClick = { sessionTargetClient = client },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Book 1-on-1") }
                                }
                            }
                        }
                    }
                }

                1 -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(coachSessions, key = { it.id }) { session ->
                        val client = assignedClients.firstOrNull { it.id == session.clientId }
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(session.focusTopic, fontWeight = FontWeight.SemiBold)
                                    Badge { Text("${session.durationMinutes}m") }
                                }
                                Text(
                                    "Client: ${client?.fullName ?: "Client"} (${client?.clientCode ?: ""})",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text("When: ${session.scheduledDateTime}", style = MaterialTheme.typography.bodySmall)
                                if (session.clientRequirements.isNotBlank()) {
                                    Text(
                                        "Notes: ${session.clientRequirements}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Gym Session Uploads", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    items(clientGymUploads, key = { it.id }) { upload ->
                        val client = assignedClients.firstOrNull { it.id == upload.clientId }
                        ReviewUploadCard(
                            title = "${client?.clientCode ?: ""} · ${upload.workoutTitle}",
                            subtitle = "${upload.date} · ${upload.durationMinutes}m · RPE ${upload.effortRpe}/10",
                            body = upload.exercisesSummary,
                            existingFeedback = upload.coachFeedback,
                            saveLabel = "Save workout feedback",
                            onOpenMedia = onOpenAttachment?.let { open ->
                                upload.mediaUri?.let { path -> { open(LogAttachment.Workout, path) } }
                            },
                            onSaveFeedback = { onAddGymFeedback(upload.id, it) }
                        )
                    }
                    item {
                        Text("Daily Food Intake Uploads", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    items(clientFoodUploads, key = { it.id }) { food ->
                        val client = assignedClients.firstOrNull { it.id == food.clientId }
                        ReviewUploadCard(
                            title = "${client?.clientCode ?: ""} · ${food.mealType.label}",
                            subtitle = "${food.date} · ${food.calories} kcal (P ${food.proteinGrams}g / C ${food.carbsGrams}g / F ${food.fatsGrams}g)",
                            body = food.foodItems,
                            existingFeedback = food.coachFeedback,
                            saveLabel = "Save food feedback",
                            onOpenMedia = onOpenAttachment?.let { open ->
                                food.photoUri?.let { path -> { open(LogAttachment.Meal, path) } }
                            },
                            onSaveFeedback = { onAddFoodFeedback(food.id, it) }
                        )
                    }
                }
            }
        }
    }

    planTargetClient?.let { client ->
        AssignPlanDialog(
            client = client,
            onDismiss = { planTargetClient = null },
            onConfirm = { title, duration, focus ->
                onAssignPlan(client.id, title, duration, focus)
                planTargetClient = null
            }
        )
    }

    sessionTargetClient?.let { client ->
        ScheduleSessionDialog(
            client = client,
            onDismiss = { sessionTargetClient = null },
            onConfirm = { dateTime, mins, topic, req ->
                onScheduleSession(client.id, dateTime, mins, topic, req)
                sessionTargetClient = null
            }
        )
    }
}

@Composable
private fun ReviewUploadCard(
    title: String,
    subtitle: String,
    body: String,
    existingFeedback: String,
    saveLabel: String,
    onOpenMedia: (() -> Unit)?,
    onSaveFeedback: suspend (String) -> Boolean
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    var feedbackInput by rememberSaveable(existingFeedback) { mutableStateOf(existingFeedback) }
    var confirmedFeedback by rememberSaveable(existingFeedback) { mutableStateOf(existingFeedback) }
    var saving by remember { mutableStateOf(false) }
    var saveUnconfirmed by rememberSaveable(existingFeedback) { mutableStateOf(false) }
    val draft = feedbackInput.trim()
    val hasChanges = draft != confirmedFeedback

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(body, style = MaterialTheme.typography.bodySmall)
            if (onOpenMedia != null) TextButton(onClick = onOpenMedia) { Text("Open attachment") }
            OutlinedTextField(
                value = feedbackInput,
                onValueChange = {
                    feedbackInput = it
                    saveUnconfirmed = false
                },
                label = { Text("Coach Feedback") },
                enabled = !saving,
                supportingText = {
                    when {
                        saving -> Text("Saving feedback…")
                        saveUnconfirmed -> Text("Save could not be confirmed. Refresh before retrying.")
                        hasChanges -> Text("Unsaved feedback")
                        confirmedFeedback.isNotBlank() -> Text("Feedback saved")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = {
                    saving = true
                    saveUnconfirmed = false
                    focusManager.clearFocus()
                    scope.launch {
                        try {
                            if (onSaveFeedback(draft)) {
                                confirmedFeedback = draft
                            } else {
                                saveUnconfirmed = true
                            }
                        } finally {
                            saving = false
                        }
                    }
                },
                enabled = !saving && hasChanges && draft.isNotEmpty()
            ) {
                Text(saveLabel)
            }
        }
    }
}

@Composable
private fun AssignPlanDialog(
    client: ClientProfile,
    onDismiss: () -> Unit,
    onConfirm: (String, PlanDuration, String) -> Unit
) {
    var title by remember { mutableStateOf("${client.goal} Block") }
    var selectedDuration by remember { mutableStateOf(PlanDuration.EIGHT_WEEKS) }
    var focus by remember { mutableStateOf(client.requirementsNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign Plan · ${client.clientCode}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Plan Title") })
                Text("Duration (4 / 8 / 12 Weeks):", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlanDuration.entries.forEach { duration ->
                        FilterChip(
                            selected = selectedDuration == duration,
                            onClick = { selectedDuration = duration },
                            label = { Text(duration.label) }
                        )
                    }
                }
                OutlinedTextField(value = focus, onValueChange = { focus = it }, label = { Text("Goal Focus") })
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, selectedDuration, focus) },
                enabled = title.isNotBlank()
            ) { Text("Assign Plan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ScheduleSessionDialog(
    client: ClientProfile,
    onDismiss: () -> Unit,
    onConfirm: (String, Int, String, String) -> Unit
) {
    var dateTime by remember { mutableStateOf("${java.time.LocalDate.now().plusDays(1)} 18:00") }
    var duration by remember { mutableStateOf("45") }
    var topic by remember { mutableStateOf("1-on-1 Form & Plan Check-In") }
    var req by remember { mutableStateOf(client.requirementsNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Book 1-on-1 · ${client.fullName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = dateTime, onValueChange = { dateTime = it }, label = { Text("Date & Time") },
                    supportingText = { Text("YYYY-MM-DD HH:MM, local time") }
                )
                OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Minutes") })
                OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Focus Topic") })
                OutlinedTextField(value = req, onValueChange = { req = it }, label = { Text("Client Requirements") })
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(dateTime, duration.toIntOrNull() ?: 45, topic, req) },
                enabled = dateTime.isNotBlank() && topic.isNotBlank()
            ) { Text("Schedule") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
