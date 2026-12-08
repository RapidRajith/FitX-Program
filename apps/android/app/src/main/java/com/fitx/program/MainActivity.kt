package com.fitx.program

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitx.program.ui.FitXViewModel
import com.fitx.program.ui.navigation.FitXAppRoot
import com.fitx.program.ui.theme.FitXTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FitXTheme {
                val fitXViewModel: FitXViewModel = viewModel()
                FitXAppRoot(viewModel = fitXViewModel)
            }
        }
    }
}
