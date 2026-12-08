package com.fitx.program.ui.screens.admin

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitx.program.domain.model.AdminProfile
import com.fitx.program.domain.model.ClientProfile
import com.fitx.program.domain.model.CoachProfile
import com.fitx.program.domain.model.TrainingPlan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    admin: AdminProfile,
    coaches: List<CoachProfile>,
    clients: List<ClientProfile>,
    plans: List<TrainingPlan>,
    onAddCoach: (fullName: String, specialty: String, email: String) -> Unit,
    onAddClient: (coachId: String, fullName: String, goal: String, requirements: String) -> Unit,
    onSignOut: () -> Unit
) {
    var showAddCoachDialog by remember { mutableStateOf(false) }
    var showAddClientDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(admin.brandName, fontWeight = FontWeight.Bold)
                        Text(
                            "Influencer Admin: ${admin.fullName}",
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryStatCard("Coaches", coaches.size.toString(), Modifier.weight(1f))
                    SummaryStatCard("Clients", clients.size.toString(), Modifier.weight(1f))
                    SummaryStatCard("Active Plans", plans.size.toString(), Modifier.weight(1f))
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showAddCoachDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text(" Add Coach")
                    }
                    OutlinedButton(
                        onClick = { showAddClientDialog = true },
                        enabled = coaches.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text(" Add Client")
                    }
                }
            }

            item {
                Text(
                    "Coaches Under Program",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            items(coaches, key = { it.id }) { coach ->
                val assignedCount = clients.count { it.coachId == coach.id }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(coach.fullName, fontWeight = FontWeight.SemiBold)
                            Badge { Text("$assignedCount clients") }
                        }
                        Text(coach.specialty, style = MaterialTheme.typography.bodySmall)
                        Text(
                            coach.email,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Text(
                    "Client Roster & Unique IDs",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            items(clients, key = { it.id }) { client ->
                val coachName = coaches.firstOrNull { it.id == client.coachId }?.fullName ?: "Unassigned"
                val activePlan = plans.firstOrNull { it.clientId == client.id }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(client.fullName, fontWeight = FontWeight.SemiBold)
                            Badge { Text(client.clientCode) }
                        }
                        Text("Coach: $coachName", style = MaterialTheme.typography.bodySmall)
                        Text("Goal: ${client.goal}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = activePlan?.let { "Plan: ${it.title} (${it.duration.label})" }
                                ?: "No training plan assigned yet",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    if (showAddCoachDialog) {
        AddCoachDialog(
            onDismiss = { showAddCoachDialog = false },
            onConfirm = { name, specialty, email ->
                onAddCoach(name, specialty, email)
                showAddCoachDialog = false
            }
        )
    }

    if (showAddClientDialog && coaches.isNotEmpty()) {
        AddClientDialog(
            coaches = coaches,
            onDismiss = { showAddClientDialog = false },
            onConfirm = { coachId, name, goal, req ->
                onAddClient(coachId, name, goal, req)
                showAddClientDialog = false
            }
        )
    }
}

@Composable
private fun SummaryStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun AddCoachDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var specialty by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Coach") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") })
                OutlinedTextField(value = specialty, onValueChange = { specialty = it }, label = { Text("Specialty") })
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") })
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, specialty, email) },
                enabled = name.isNotBlank() && email.isNotBlank()
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddClientDialog(
    coaches: List<CoachProfile>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String) -> Unit
) {
    var selectedCoachId by remember { mutableStateOf(coaches.first().id) }
    var name by remember { mutableStateOf("") }
    var goal by remember { mutableStateOf("") }
    var requirements by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign New Client") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Assign to Coach:", style = MaterialTheme.typography.labelMedium)
                coaches.forEach { coach ->
                    OutlinedButton(
                        onClick = { selectedCoachId = coach.id },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val prefix = if (coach.id == selectedCoachId) "✓ " else ""
                        Text("$prefix${coach.fullName}")
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Client Name") })
                OutlinedTextField(value = goal, onValueChange = { goal = it }, label = { Text("Primary Goal") })
                OutlinedTextField(
                    value = requirements,
                    onValueChange = { requirements = it },
                    label = { Text("Requirements / Notes") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedCoachId, name, goal, requirements) },
                enabled = name.isNotBlank() && goal.isNotBlank()
            ) { Text("Create & Assign ID") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
