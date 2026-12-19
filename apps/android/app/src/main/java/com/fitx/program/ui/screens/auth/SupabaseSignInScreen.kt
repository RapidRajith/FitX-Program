package com.fitx.program.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.fitx.program.ui.SupabaseCoachingViewModel
import com.fitx.program.ui.navigation.CoachingScreens
import kotlinx.coroutines.launch

@Composable
fun SupabaseSignInScreen(viewModel: SupabaseCoachingViewModel, onOpenDemo: () -> Unit) {
    val state by viewModel.state.collectAsState()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val workspace = state.workspace
    if (workspace != null) {
        val scope = rememberCoroutineScope()
        val uriHandler = LocalUriHandler.current
        var viewerUnavailable by remember { mutableStateOf(false) }
        Scaffold { padding ->
            Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Supabase workspace", style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = viewModel::refresh, enabled = !state.busy) {
                        Text(if (state.busy) "Syncing…" else "Refresh")
                    }
                }
                state.error?.let { Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) }
                if (viewerUnavailable) {
                    Text("No app could open this attachment.", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error)
                }
                CoachingScreens(workspace, viewModel, cloudMode = true, onOpenAttachment = { kind, path ->
                    viewerUnavailable = false
                    scope.launch {
                        viewModel.attachmentUrl(kind, path)?.let { url ->
                            try {
                                uriHandler.openUri(url)
                            } catch (_: IllegalArgumentException) {
                                viewerUnavailable = true
                            }
                        }
                    }
                })
            }
        }
        return
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("FitX sign-in", style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                singleLine = true,
                enabled = !state.busy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                enabled = !state.busy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = {
                    viewModel.signIn(email, password)
                    password = ""
                },
                enabled = !state.busy && email.isNotBlank() && password.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (state.busy) "Connecting…" else "Sign in")
            }
            TextButton(onClick = onOpenDemo, enabled = !state.busy) { Text("Open local demo") }
        }
    }
}
