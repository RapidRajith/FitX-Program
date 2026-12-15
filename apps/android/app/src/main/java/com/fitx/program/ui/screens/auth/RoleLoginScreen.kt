package com.fitx.program.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoleLoginScreen(
    admin: AdminProfile,
    coaches: List<CoachProfile>,
    clients: List<ClientProfile>,
    onSignInAdmin: () -> Unit,
    onSignInCoach: (String) -> Unit,
    onSignInClientByCode: (String) -> Result<ClientProfile>,
    onOpenCloud: (() -> Unit)? = null
) {
    var clientCodeInput by remember { mutableStateOf("FX-CL-1001") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            onOpenCloud?.let { open ->
                TextButton(onClick = open) { Text("Back to Supabase sign-in") }
            }
            Text(
                text = admin.brandName,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Select your role to launch the workspace",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 1. Admin (Fitness Influencer)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Admin (Fitness Influencer)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${admin.fullName} · Manages coaches & program oversight",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = onSignInAdmin,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Enter Admin Dashboard")
                    }
                }
            }

            // 2. Coaches under Admin
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Coach Login",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Manage assigned clients, 1-on-1 sessions & 4/8/12-week plans",
                        style = MaterialTheme.typography.bodySmall
                    )
                    coaches.forEach { coach ->
                        OutlinedButton(
                            onClick = { onSignInCoach(coach.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${coach.fullName} (${coach.specialty})")
                        }
                    }
                }
            }

            // 3. Client Login via Unique Client ID
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Client Login (Unique Client ID)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = clientCodeInput,
                        onValueChange = {
                            clientCodeInput = it
                            errorMessage = null
                        },
                        label = { Text("Client ID (e.g. FX-CL-1001)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        clients.take(4).forEach { client ->
                            AssistChip(
                                onClick = {
                                    clientCodeInput = client.clientCode
                                    errorMessage = null
                                },
                                label = { Text("${client.clientCode} · ${client.fullName}") }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Button(
                        onClick = {
                            onSignInClientByCode(clientCodeInput).onFailure { err ->
                                errorMessage = err.message ?: "Invalid Client ID"
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Enter Client Portal")
                    }
                }
            }
        }
    }
}
