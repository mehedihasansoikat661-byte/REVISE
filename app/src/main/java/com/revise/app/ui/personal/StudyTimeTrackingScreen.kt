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
import com.revise.app.data.local.dao.StudyTimeDao
import com.revise.app.data.local.entity.StudyTimeEntity
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeParseException

@Composable
fun StudyTimeTrackingScreen(
    dao: StudyTimeDao,
    onBack: () -> Unit
) {
    var selectedDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var hours by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var deletingDate by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val selectedRecord by dao.getStudyTimeByDate(selectedDate).collectAsState(initial = null)
    val allRecords by dao.getAllStudyRecords().collectAsState(initial = emptyList())

    LaunchedEffect(selectedDate, selectedRecord) {
        hours = selectedRecord?.hours?.toString() ?: ""
        minutes = selectedRecord?.minutes?.toString() ?: ""
        message = ""
    }

    val validDate = try {
        LocalDate.parse(selectedDate)
        true
    } catch (_: DateTimeParseException) {
        false
    }
    val hoursValue = hours.toIntOrNull()
    val minutesValue = minutes.toIntOrNull()
    val validTime = hoursValue != null && minutesValue != null &&
        hoursValue >= 0 && minutesValue in 0..59

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) { Text("← Back") }
        Text(
            "Study Time Tracking",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text("Enter your total study time manually. No running timer.")

        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = selectedDate,
            onValueChange = { selectedDate = it },
            label = { Text("Date (YYYY-MM-DD)") },
            placeholder = { Text("2026-12-21") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = hours,
                onValueChange = { hours = it.filter(Char::isDigit).take(3) },
                label = { Text("Hours") },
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

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                scope.launch {
                    dao.saveStudyTime(
                        StudyTimeEntity(
                            date = selectedDate,
                            hours = hoursValue!!,
                            minutes = minutesValue!!
                        )
                    )
                    message = "Study time saved."
                }
            },
            enabled = validDate && validTime,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Study Time")
        }

        if (message.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(message, color = MaterialTheme.colorScheme.primary)
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "Study History",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        if (allRecords.isEmpty()) {
            Text("No study records yet.")
        } else {
            allRecords.forEach { record ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clickable { selectedDate = record.date },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    var menuExpanded by remember(record.date) { mutableStateOf(false) }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).clickable { selectedDate = record.date }.padding(vertical = 8.dp)) {
                            Text(record.date, fontWeight = FontWeight.Medium)
                            Text("${record.hours}h ${record.minutes}m")
                        }
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Study record options")
                            }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                DropdownMenuItem(text = { Text("Edit") }, onClick = {
                                    menuExpanded = false
                                    selectedDate = record.date
                                    hours = record.hours.toString()
                                    minutes = record.minutes.toString()
                                    message = "Edit the time above, then tap Save Study Time."
                                })
                                DropdownMenuItem(text = { Text("Delete") }, onClick = {
                                    menuExpanded = false
                                    deletingDate = record.date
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
            title = { Text("Delete study record?") },
            text = { Text("Delete the saved study time for $date?") },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        dao.deleteStudyTime(date)
                        if (selectedDate == date) {
                            hours = ""
                            minutes = ""
                        }
                        message = "Study record deleted."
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
