package com.fitx.program

import android.database.SQLException
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitx.program.data.remote.SupabaseConfig
import com.fitx.program.domain.repository.FitXRepository
import com.fitx.program.ui.FitXViewModel
import com.fitx.program.ui.SupabaseCoachingViewModel
import com.fitx.program.ui.navigation.FitXAppRoot
import com.fitx.program.ui.screens.auth.SupabaseSignInScreen
import com.fitx.program.ui.theme.FitXTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FitXTheme {
                var showDemo by rememberSaveable { mutableStateOf(false) }
                if (SupabaseConfig.isConfigured && !showDemo) {
                    val cloudViewModel: SupabaseCoachingViewModel = viewModel()
                    SupabaseSignInScreen(cloudViewModel, onOpenDemo = { showDemo = true })
                    return@FitXTheme
                }

                val database by produceState<Result<FitXRepository>?>(initialValue = null) {
                    value = try {
                        Result.success(withContext(Dispatchers.IO) {
                            (application as FitXApplication).repository
                        })
                    } catch (error: SQLException) {
                        Log.e("FitXDatabase", "Could not open the coaching database", error)
                        Result.failure(error)
                    }
                }

                val loaded = database
                val repository = loaded?.getOrNull()
                if (repository != null) {
                    val fitXViewModel: FitXViewModel = viewModel { FitXViewModel(repository) }
                    LaunchedEffect(fitXViewModel) {
                        fitXViewModel.saveErrors.collect { message ->
                            Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
                        }
                    }
                    FitXAppRoot(
                        viewModel = fitXViewModel,
                        onOpenCloud = if (SupabaseConfig.isConfigured) ({ showDemo = false }) else null
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (loaded == null) {
                            CircularProgressIndicator()
                        } else {
                            Text("FitX couldn't open its local database. Reopen the app to try again.")
                        }
                    }
                }
            }
        }
    }
}
