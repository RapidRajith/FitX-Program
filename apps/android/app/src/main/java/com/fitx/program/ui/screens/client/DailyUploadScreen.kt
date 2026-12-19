package com.fitx.program.ui.screens.client

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitx.program.domain.model.ClientProfile
import com.fitx.program.domain.model.MealType
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DailyUploadScreen(
    client: ClientProfile,
    onSubmitGymUpload: suspend (
        workoutTitle: String,
        exercisesSummary: String,
        durationMinutes: Int,
        effortRpe: Int,
        mediaUri: String?,
        notes: String
    ) -> Boolean,
    onSubmitFoodUpload: suspend (
        mealType: MealType,
        foodItems: String,
        calories: Int,
        proteinGrams: Int,
        carbsGrams: Int,
        fatsGrams: Int,
        waterLiters: Double,
        photoUri: String?,
        notes: String
    ) -> Boolean,
    onBack: () -> Unit,
    cloudMode: Boolean = false
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Gym session form state
    var workoutTitle by remember { mutableStateOf("") }
    var exercisesSummary by remember { mutableStateOf("") }
    var durationMinutes by remember { mutableStateOf("45") }
    var effortRpe by remember { mutableStateOf("8") }
    var gymMediaUri by rememberSaveable { mutableStateOf("") }
    var gymNotes by remember { mutableStateOf("") }

    // Daily food intake form state
    var selectedMealType by remember { mutableStateOf(MealType.BREAKFAST) }
    var foodItems by remember { mutableStateOf("") }
    var calories by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }
    var fats by remember { mutableStateOf("") }
    var waterLiters by remember { mutableStateOf("1.0") }
    var foodPhotoUri by rememberSaveable { mutableStateOf("") }
    var foodNotes by remember { mutableStateOf("") }
    val workoutPicker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) gymMediaUri = uri.toString()
    }
    val mealPicker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) foodPhotoUri = uri.toString()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Daily Upload · ${client.clientCode}", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Gym Session") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Food Intake") })
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab == 0) {
                    OutlinedTextField(
                        value = workoutTitle,
                        onValueChange = { workoutTitle = it },
                        label = { Text("Workout Title (e.g. Lower Body Strength)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = exercisesSummary,
                        onValueChange = { exercisesSummary = it },
                        label = { Text("Exercises, Sets, Reps & Weights") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = durationMinutes,
                            onValueChange = { durationMinutes = it },
                            label = { Text("Duration (min)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = effortRpe,
                            onValueChange = { effortRpe = it },
                            label = { Text("RPE (1-10)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (cloudMode) {
                        AttachmentPicker(
                            attached = gymMediaUri.isNotBlank(), saving = saving,
                            label = "Add workout photo or video",
                            pick = { workoutPicker.launch(PickVisualMediaRequest(PickVisualMedia.ImageAndVideo)) },
                            remove = { gymMediaUri = "" }
                        )
                    } else OutlinedTextField(
                        value = gymMediaUri,
                        onValueChange = { gymMediaUri = it },
                        label = { Text("Workout Video / Photo URI (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = gymNotes,
                        onValueChange = { gymNotes = it },
                        label = { Text("Session Notes / Form Check Request") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            saving = true
                            scope.launch {
                                val saved = onSubmitGymUpload(
                                    workoutTitle, exercisesSummary, durationMinutes.toIntOrNull() ?: 45,
                                    effortRpe.toIntOrNull() ?: 8, gymMediaUri.ifBlank { null }, gymNotes
                                )
                                saving = false
                                if (saved) {
                                    workoutTitle = ""
                                    exercisesSummary = ""
                                    gymMediaUri = ""
                                    gymNotes = ""
                                    snackbarHostState.showSnackbar(
                                        if (cloudMode) "Gym session shared with your coach" else "Gym session saved on this device"
                                    )
                                }
                            }
                        },
                        enabled = !saving && workoutTitle.isNotBlank() && exercisesSummary.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Submit Gym Session Upload")
                    }
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MealType.entries.forEach { meal ->
                            FilterChip(
                                selected = selectedMealType == meal,
                                onClick = { selectedMealType = meal },
                                label = { Text(meal.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = foodItems,
                        onValueChange = { foodItems = it },
                        label = { Text("Food Items & Portions") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = calories,
                            onValueChange = { calories = it },
                            label = { Text("Calories") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = waterLiters,
                            onValueChange = { waterLiters = it },
                            label = { Text("Water (L)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = protein,
                            onValueChange = { protein = it },
                            label = { Text("Protein (g)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = carbs,
                            onValueChange = { carbs = it },
                            label = { Text("Carbs (g)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = fats,
                            onValueChange = { fats = it },
                            label = { Text("Fats (g)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (cloudMode) {
                        AttachmentPicker(
                            attached = foodPhotoUri.isNotBlank(), saving = saving,
                            label = "Add meal photo",
                            pick = { mealPicker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                            remove = { foodPhotoUri = "" }
                        )
                    } else OutlinedTextField(
                        value = foodPhotoUri,
                        onValueChange = { foodPhotoUri = it },
                        label = { Text("Meal Photo URI (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = foodNotes,
                        onValueChange = { foodNotes = it },
                        label = { Text("Meal Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            saving = true
                            scope.launch {
                                val saved = onSubmitFoodUpload(
                                    selectedMealType, foodItems, calories.toIntOrNull() ?: 0,
                                    protein.toIntOrNull() ?: 0, carbs.toIntOrNull() ?: 0, fats.toIntOrNull() ?: 0,
                                    waterLiters.toDoubleOrNull() ?: 0.0, foodPhotoUri.ifBlank { null }, foodNotes
                                )
                                saving = false
                                if (saved) {
                                    foodItems = ""
                                    calories = ""
                                    protein = ""
                                    carbs = ""
                                    fats = ""
                                    foodPhotoUri = ""
                                    foodNotes = ""
                                    snackbarHostState.showSnackbar(
                                        if (cloudMode) "Food log shared with your coach" else "Food log saved on this device"
                                    )
                                }
                            }
                        },
                        enabled = !saving && foodItems.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Submit Daily Food Upload")
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentPicker(
    attached: Boolean,
    saving: Boolean,
    label: String,
    pick: () -> Unit,
    remove: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = pick, enabled = !saving) {
            Text(if (attached) "Change attachment" else label)
        }
        if (attached) TextButton(onClick = remove, enabled = !saving) { Text("Remove") }
    }
}
