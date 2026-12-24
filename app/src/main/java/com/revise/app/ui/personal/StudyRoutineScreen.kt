package com.revise.app.ui.personal

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.revise.app.data.local.dao.StudySubjectDao
import com.revise.app.data.local.entity.StudyDailyEntryEntity
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeParseException

@Composable
fun StudyRoutineScreen(dao: StudySubjectDao, onBack: () -> Unit) {
    var selectedDate by remember { mutableStateOf(LocalDate.now().toString()) }
    val entries by dao.getDailyEntries(selectedDate).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf("") }
    var dateError by remember { mutableStateOf("") }
    val done = entries.count { it.completed }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        TextButton(onClick = onBack) { Text("← Back to Personal Growth") }
        Text("Study Routine", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(selectedDate, { value ->
            try { selectedDate = LocalDate.parse(value).toString(); dateError = "" }
            catch (_: DateTimeParseException) { selectedDate = value; dateError = "Use YYYY-MM-DD format." }
        }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), isError = dateError.isNotEmpty(), supportingText = { if (dateError.isNotEmpty()) Text(dateError) })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { selectedDate = LocalDate.now().toString(); dateError = "" }) { Text("Today") }
            TextButton(onClick = { selectedDate = runCatching { LocalDate.parse(selectedDate).minusDays(1).toString() }.getOrDefault(LocalDate.now().toString()) }) { Text("Previous day") }
            TextButton(onClick = { selectedDate = runCatching { LocalDate.parse(selectedDate).plusDays(1).toString() }.getOrDefault(LocalDate.now().toString()) }) { Text("Next day") }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(14.dp)) {
                Text("$done / ${entries.size} completed", fontWeight = FontWeight.SemiBold)
                LinearProgressIndicator(progress = { if (entries.isEmpty()) 0f else done.toFloat() / entries.size }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        if (entries.isEmpty()) Text("No subjects added for this date yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 20.dp))
        else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(entries, key = { it.date + "|" + it.subject }) { item ->
                var expanded by remember(item.subject) { mutableStateOf(false) }
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(item.completed, { checked -> scope.launch { dao.setDailyCompletion(selectedDate, item.subject, checked) } })
                        Text(item.subject, Modifier.weight(1f), fontWeight = FontWeight.Medium)
                        Text(if (item.completed) "Done" else "Pending", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                        Box {
                            IconButton(onClick = { expanded = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Options") }
                            DropdownMenu(expanded, { expanded = false }) {
                                DropdownMenuItem(text = { Text("Edit") }, onClick = { expanded = false; name = item.subject; editing = item.subject; error = "" })
                                DropdownMenuItem(text = { Text("Delete") }, onClick = { expanded = false; deleting = item.subject })
                            }
                        }
                    }
                }
            }
        }
        OutlinedButton(onClick = { name = ""; error = ""; showAdd = true }, modifier = Modifier.fillMaxWidth(), enabled = dateError.isEmpty()) { Text("+ Add Subject") }
    }
    if (showAdd || editing != null) {
        val isEdit = editing != null
        AlertDialog(onDismissRequest = { showAdd = false; editing = null }, title = { Text(if (isEdit) "Edit Subject" else "Add Subject") },
            text = { Column {
                OutlinedTextField(name, { name = it; error = "" }, label = { Text("Subject name") }, singleLine = true)
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
            } },
            confirmButton = { TextButton(onClick = {
                val clean = name.trim()
                if (clean.isNotEmpty()) scope.launch {
                    if (entries.any { it.subject.equals(clean, true) && it.subject != editing }) error = "This subject is already on this date."
                    else if (isEdit) {
                        val old = editing!!
                        val changed = dao.renameDailyEntry(selectedDate, old, clean)
                        if (changed > 0 || old == clean) { editing = null; showAdd = false } else error = "Could not rename this subject."
                    } else {
                        val inserted = dao.addDailyEntry(StudyDailyEntryEntity(selectedDate, clean))
                        if (inserted == -1L) error = "This subject is already on this date." else showAdd = false
                    }
                }
            }, enabled = name.trim().isNotEmpty()) { Text(if (isEdit) "Save" else "Add") } },
            dismissButton = { TextButton(onClick = { showAdd = false; editing = null }) { Text("Cancel") } })
    }
    deleting?.let { subject ->
        AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Delete subject?") }, text = { Text("Delete $subject from $selectedDate?") },
            confirmButton = { TextButton(onClick = { scope.launch { dao.deleteDailyEntry(selectedDate, subject); deleting = null } }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } })
    }
}
