package com.fitx.program.ui.screens.client

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitx.program.domain.model.ClientProfile
import com.fitx.program.domain.model.CoachProfile
import com.fitx.program.domain.model.DailyFoodUpload
import com.fitx.program.domain.model.DailyGymUpload
import com.fitx.program.domain.model.OneOnOneSession
import com.fitx.program.domain.model.TrainingPlan
import com.fitx.program.data.remote.LogAttachment
import com.fitx.program.domain.usecase.MacroSummaryCalculator
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientHomeScreen(
    client: ClientProfile,
    coach: CoachProfile?,
    plans: List<TrainingPlan>,
    sessions: List<OneOnOneSession>,
    gymUploads: List<DailyGymUpload>,
    foodUploads: List<DailyFoodUpload>,
    onOpenAttachment: ((LogAttachment, String) -> Unit)? = null,
    onOpenDailyUpload: () -> Unit,
    onSignOut: () -> Unit
) {
    val activePlan = plans.firstOrNull { it.clientId == client.id }
    val mySessions = sessions.filter { it.clientId == client.id }
    val myGymUploads = gymUploads.filter { it.clientId == client.id }
    val myFoodUploads = foodUploads.filter { it.clientId == client.id }
    val todaySummary = MacroSummaryCalculator.summarizeForDate(
        uploads = myFoodUploads,
        clientId = client.id,
        date = LocalDate.now().toString()
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(client.fullName, fontWeight = FontWeight.Bold)
                        Text(
                            "Client ID: ${client.clientCode} · Coach: ${coach?.fullName ?: "Assigned"}",
                            style = MaterialTheme.typography.labelMedium
                        )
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Button(
                    onClick = onOpenDailyUpload,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null)
                    Text(" Upload Daily Gym Session & Food Intake")
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("My Training Plan", fontWeight = FontWeight.SemiBold)
                            activePlan?.let { Badge { Text(it.duration.label) } }
                        }
                        if (activePlan != null) {
                            Text(activePlan.title, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Week ${activePlan.currentWeek} of ${activePlan.duration.weeks} · ${activePlan.goalFocus}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Text("Your coach has not assigned a 4/8/12-week plan yet.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Today's Food & Macro Summary", fontWeight = FontWeight.SemiBold)
                        Text(
                            "${todaySummary.totalCalories} kcal · ${todaySummary.mealCount} meal(s) · Water ${"%.1f".format(todaySummary.totalWaterLiters)}L",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "P ${todaySummary.totalProteinGrams}g / C ${todaySummary.totalCarbsGrams}g / F ${todaySummary.totalFatsGrams}g",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                Text("Upcoming 1-on-1 Sessions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            items(mySessions, key = { it.id }) { session ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(session.focusTopic, fontWeight = FontWeight.SemiBold)
                        Text("${session.scheduledDateTime} · ${session.durationMinutes} min", style = MaterialTheme.typography.bodySmall)
                        if (session.clientRequirements.isNotBlank()) {
                            Text("Focus: ${session.clientRequirements}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            item {
                Text("Recent Gym Uploads", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            items(myGymUploads, key = { it.id }) { upload ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${upload.date} · ${upload.workoutTitle}", fontWeight = FontWeight.SemiBold)
                        Text(upload.exercisesSummary, style = MaterialTheme.typography.bodySmall)
                        Text("${upload.durationMinutes} min · RPE ${upload.effortRpe}/10", style = MaterialTheme.typography.labelSmall)
                        val media = upload.mediaUri
                        if (media != null && onOpenAttachment != null) {
                            TextButton(onClick = { onOpenAttachment(LogAttachment.Workout, media) }) {
                                Text("Open workout attachment")
                            }
                        }
                        if (upload.coachFeedback.isNotBlank()) {
                            Text(
                                "Coach Feedback: ${upload.coachFeedback}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item {
                Text("Recent Food Intake Logs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            items(myFoodUploads, key = { it.id }) { food ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${food.date} · ${food.mealType.label}", fontWeight = FontWeight.SemiBold)
                        Text(food.foodItems, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "${food.calories} kcal · P ${food.proteinGrams}g / C ${food.carbsGrams}g / F ${food.fatsGrams}g · Water ${food.waterLiters}L",
                            style = MaterialTheme.typography.labelSmall
                        )
                        val photo = food.photoUri
                        if (photo != null && onOpenAttachment != null) {
                            TextButton(onClick = { onOpenAttachment(LogAttachment.Meal, photo) }) {
                                Text("Open meal photo")
                            }
                        }
                        if (food.coachFeedback.isNotBlank()) {
                            Text(
                                "Coach Feedback: ${food.coachFeedback}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
