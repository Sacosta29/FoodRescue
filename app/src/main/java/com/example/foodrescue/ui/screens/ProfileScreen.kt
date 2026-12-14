package com.example.foodrescue.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.foodrescue.data.Categories
import com.example.foodrescue.data.DietaryTags
import com.example.foodrescue.data.User
import java.text.NumberFormat
import java.util.Locale

/**
 * Profile and Preferences Screen.
 * Displays user account details, money saved, saved dietary & category preferences,
 * and allows editing preferences via an Edit Preferences dialog.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    user: User?,
    moneySaved: Double,
    onLogout: () -> Unit,
    onSavePreferences: (Set<String>, Set<String>, String?, String?) -> Unit
) {
    val currency = NumberFormat.getCurrencyInstance(Locale.US)
    var showEditDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile & Preferences 👤", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        }
    ) { innerPadding ->
        if (user == null) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("Not logged in.")
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // User Info Header
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(text = user.fullName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = user.email, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                // Money Saved Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("💰 Total Money Saved", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(currency.format(moneySaved), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Saved by rescuing surplus food bags and preventing food waste.", style = MaterialTheme.typography.bodySmall)
                    }
                }

                // Saved Preferences Card
                val dietaryList = remember(user.dietaryPrefs) {
                    user.dietaryPrefs.split(",").map { it.trim() }.filter { it.isNotBlank() }
                }
                val categoryList = remember(user.preferredCategories) {
                    user.preferredCategories.split(",").map { it.trim() }.filter { it.isNotBlank() }
                }

                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Saved Preferences ⚙️", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedButton(onClick = { showEditDialog = true }) {
                                Text("Edit Preferences")
                            }
                        }

                        HorizontalDivider()

                        // Dietary Preferences
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Dietary Requirements", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (dietaryList.isEmpty()) {
                                Text("None specified", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    dietaryList.forEach { tag ->
                                        SuggestionChip(onClick = {}, label = { Text(tag) })
                                    }
                                }
                            }
                        }

                        // Preferred Categories
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Preferred Categories", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (categoryList.isEmpty()) {
                                Text("None specified", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    categoryList.forEach { category ->
                                        SuggestionChip(onClick = {}, label = { Text(category) })
                                    }
                                }
                            }
                        }

                        // Preferred Pickup Window
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Preferred Pickup Window", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            val from = user.prefPickupFrom
                            val to = user.prefPickupTo
                            val windowText = if (!from.isNullOrBlank() && !to.isNullOrBlank()) {
                                "$from - $to"
                            } else if (!from.isNullOrBlank()) {
                                "From $from"
                            } else if (!to.isNullOrBlank()) {
                                "Until $to"
                            } else {
                                "None specified"
                            }
                            Text(windowText, style = MaterialTheme.typography.bodyMedium, color = if (windowText == "None specified") MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onLogout,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Log Out")
                }
            }
        }
    }

    // Edit Preferences Dialog
    if (showEditDialog && user != null) {
        EditPreferencesDialog(
            initialUser = user,
            onDismiss = { showEditDialog = false },
            onSave = { selectedDiet, selectedCats, pickupFrom, pickupTo ->
                onSavePreferences(selectedDiet, selectedCats, pickupFrom, pickupTo)
                showEditDialog = false
            }
        )
    }
}

/**
 * Edit Preferences Dialog.
 * Multi-select chips for dietary and preferred categories, and time dropdowns for pickup window.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditPreferencesDialog(
    initialUser: User,
    onDismiss: () -> Unit,
    onSave: (Set<String>, Set<String>, String?, String?) -> Unit
) {
    var selectedDietary by remember {
        mutableStateOf(
            initialUser.dietaryPrefs.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
        )
    }
    var selectedCategories by remember {
        mutableStateOf(
            initialUser.preferredCategories.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
        )
    }
    var pickupFrom by remember { mutableStateOf(initialUser.prefPickupFrom ?: "") }
    var pickupTo by remember { mutableStateOf(initialUser.prefPickupTo ?: "") }

    val timeOptions = listOf("", "08:00", "09:00", "10:00", "11:00", "12:00", "13:00", "14:00", "15:00", "16:00", "17:00", "18:00", "19:00", "20:00", "21:00", "22:00")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Preferences ⚙️", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Dietary Preferences
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Dietary Preferences", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DietaryTags.all.forEach { tag ->
                            val isSelected = selectedDietary.contains(tag)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedDietary = if (isSelected) selectedDietary - tag else selectedDietary + tag
                                },
                                label = { Text(tag) }
                            )
                        }
                    }
                }

                HorizontalDivider()

                // 2. Preferred Categories
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Preferred Categories", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Categories.all.forEach { category ->
                            val isSelected = selectedCategories.contains(category)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedCategories = if (isSelected) selectedCategories - category else selectedCategories + category
                                },
                                label = { Text(category) }
                            )
                        }
                    }
                }

                HorizontalDivider()

                // 3. Preferred Pickup Window (From / To)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Preferred Pickup Window (HH:mm)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TimeDropdownSelector(
                            label = "From",
                            selectedTime = pickupFrom,
                            options = timeOptions,
                            onTimeSelected = { pickupFrom = it },
                            modifier = Modifier.weight(1f)
                        )
                        TimeDropdownSelector(
                            label = "To",
                            selectedTime = pickupTo,
                            options = timeOptions,
                            onTimeSelected = { pickupTo = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(selectedDietary, selectedCategories, pickupFrom, pickupTo)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDropdownSelector(
    label: String,
    selectedTime: String,
    options: List<String>,
    onTimeSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = if (selectedTime.isBlank()) "None" else selectedTime,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(if (option.isBlank()) "None" else option) },
                    onClick = {
                        onTimeSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
