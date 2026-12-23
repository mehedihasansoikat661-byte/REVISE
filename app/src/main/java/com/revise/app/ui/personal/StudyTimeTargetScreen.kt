package com.revise.app.ui.personal

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.revise.app.data.local.dao.StudyTargetDao
import com.revise.app.data.local.dao.StudyTimeDao
import com.revise.app.data.local.entity.StudyTargetEntity
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeParseException

@Composable
fun StudyTimeTargetScreen(
    targetDao: StudyTargetDao,
    studyTimeDao: StudyTimeDao,
    onBack: () -> Unit
) {
    var targetDate by remember { mutableStateOf(LocalDate.now().plusDays(1).toString()) }
    var hours by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var deletingDate by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val selectedTarget by targetDao.getTargetByDate(targetDate).collectAsState(initial = null)
    val actualRecord by studyTimeDao.getStudyTimeByDate(targetDate).collectAsState(initial = null)
    val allTargets by targetDao.getAllTargets().collectAsState(initial = emptyList())

    LaunchedEffect(targetDate, selectedTarget) {
        hours = selectedTarget?.hours?.toString() ?: ""
        minutes = selectedTarget?.minutes?.toString() ?: ""
        message = ""
    }

    val validDate = try {
        LocalDate.parse(targetDate)
        true
    } catch (_: DateTimeParseException) {
        false
    }
    val hoursValue = hours.toIntOrNull()
    val minutesValue = minutes.toIntOrNull()
    val validTarget = hoursValue != null && minutesValue != null &&
        hoursValue >= 0 && minutesValue in 0..59 &&
        (hoursValue > 0 || minutesValue > 0)

    val targetTotal = if (selectedTarget != null) {
        selectedTarget!!.hours * 60 + selectedTarget!!.minutes
    } else if (validTarget) {
        hoursValue!! * 60 + minutesValue!!
    } else 0
    val actualTotal = (actualRecord?.hours ?: 0) * 60 + (actualRecord?.minutes ?: 0)
    val progress = if (targetTotal > 0) {
        (actualTotal.toFloat() / targetTotal).coerceIn(0f, 1f)
    } else 0f
    val difference = kotlin.math.abs(targetTotal - actualTotal)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) { Text("← Back") }
        Text(
            "Study Time Target",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text("Set tomorrow's study target in advance, then compare it with your actual study time.")

        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = targetDate,
            onValueChange = { targetDate = it },
            label = { Text("Target date (YYYY-MM-DD)") },
            placeholder = { Text("2026-12-22") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = hours,
                onValueChange = { hours = it.filter(Char::isDigit).take(3) },
                label = { Text("Target hours") },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
            OutlinedTextField(
                value = minutes,
                onValueChange = { minutes = it.filter(Char::isDigit).take(2) },
                label = { Text("Minutes") },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                scope.launch {
                    targetDao.saveTarget(
                        StudyTargetEntity(
                            targetDate = targetDate,
                            hours = hoursValue!!,
                            minutes = minutesValue!!
                        )
                    )
                    message = "Study target saved."
                }
            },
            enabled = validDate && validTarget,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Study Target")
        }
        if (message.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(message, color = MaterialTheme.colorScheme.primary)
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "Target vs Actual",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Date: $targetDate", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Target", style = MaterialTheme.typography.labelMedium)
                        Text(
                            selectedTarget?.let { "${it.hours}h ${it.minutes}m" }
                                ?: if (validTarget) "${hoursValue}h ${minutesValue}m" else "Not set",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column {
                        Text("Actual", style = MaterialTheme.typography.labelMedium)
                        Text("${actualRecord?.hours ?: 0}h ${actualRecord?.minutes ?: 0}m", fontWeight = FontWeight.Bold)
                    }
                }
                if (targetTotal > 0) {
                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    if (actualTotal >= targetTotal) {
                        Text("Target achieved! You reached your study goal.")
                    } else {
                        Text("Remaining: ${difference / 60}h ${difference % 60}m")
                    }
                } else {
                    Spacer(Modifier.height(8.dp))
                    Text("Save a target to see your daily comparison.")
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "Saved Targets",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        if (allTargets.isEmpty()) {
            Text("No study targets saved yet.")
        } else {
            allTargets.forEach { target ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clickable { targetDate = target.targetDate },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    var menuExpanded by remember(target.targetDate) { mutableStateOf(false) }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).clickable { targetDate = target.targetDate }.padding(vertical = 8.dp)) {
                            Text(target.targetDate, fontWeight = FontWeight.Medium)
                            Text("${target.hours}h ${target.minutes}m")
                        }
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Target options")
                            }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                DropdownMenuItem(text = { Text("Edit") }, onClick = {
                                    menuExpanded = false
                                    targetDate = target.targetDate
                                    hours = target.hours.toString()
                                    minutes = target.minutes.toString()
                                    message = "Edit the target above, then tap Save Study Target."
                                })
                                DropdownMenuItem(text = { Text("Delete") }, onClick = {
                                    menuExpanded = false
                                    deletingDate = target.targetDate
                                })
                            }
                        }
                    }
                }
            }
        }
    }

    deletingDate?.let { date ->
        AlertDialog(
            onDismissRequest = { deletingDate = null },
            title = { Text("Delete study target?") },
            text = { Text("Delete the saved study target for $date?") },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        targetDao.deleteTarget(date)
                        if (targetDate == date) {
                            hours = ""
                            minutes = ""
                        }
                        message = "Study target deleted."
                        deletingDate = null
                    }
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingDate = null }) { Text("Cancel") }
            }
        )
    }
}
