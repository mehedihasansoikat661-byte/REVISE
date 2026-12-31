package com.revise.app.ui.personal

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.revise.app.data.local.dao.YearlyGoalDao
import com.revise.app.data.local.entity.YearlyGoalEntity
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun YearlyGoalsScreen(dao: YearlyGoalDao, onBack: () -> Unit) {
    var selectedYear by remember { mutableIntStateOf(LocalDate.now().year) }
    val goals by dao.getGoalsForYear(selectedYear).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<YearlyGoalEntity?>(null) }
    var deleting by remember { mutableStateOf<YearlyGoalEntity?>(null) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    val completed = goals.count { it.completed }
    val progress = if (goals.isEmpty()) 0f else completed.toFloat() / goals.size

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        TextButton(onClick = onBack) { Text("← Back to Personal Growth") }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Yearly Goals", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { selectedYear-- }) { Text("‹", style = MaterialTheme.typography.titleLarge) }
                Text(selectedYear.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = { selectedYear++ }) { Text("›", style = MaterialTheme.typography.titleLarge) }
            }
        }
        Spacer(Modifier.height(12.dp))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("$completed / ${goals.size} Goals Completed", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(16.dp))
        if (goals.isEmpty()) {
            Text("No goals added for $selectedYear yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f).padding(top = 12.dp))
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(goals, key = { it.id }) { goal ->
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = goal.completed, onCheckedChange = { checked ->
                                scope.launch { dao.updateGoal(goal.copy(completed = checked)) }
                            })
                            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                                Text(goal.title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                if (goal.description.isNotBlank()) Text(goal.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                editing = goal
                                title = goal.title
                                description = goal.description
                                error = ""
                                showDialog = true
                            }) { Icon(Icons.Default.Edit, contentDescription = "Edit goal") }
                            IconButton(onClick = { deleting = goal }) { Icon(Icons.Default.Delete, contentDescription = "Delete goal", tint = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            editing = null
            title = ""
            description = ""
            error = ""
            showDialog = true
        }, modifier = Modifier.fillMaxWidth()) { Text("+ Add New Goal") }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false; editing = null },
            title = { Text(if (editing == null) "Add New Goal" else "Edit Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it; error = "" }, label = { Text("Goal Title") }, singleLine = true)
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description (Optional)") }, minLines = 2)
                    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isBlank()) {
                        error = "Please enter a goal title."
                    } else {
                        scope.launch {
                            val duplicate = goals.any { it.title.equals(cleanTitle, ignoreCase = true) && it.id != editing?.id }
                            if (duplicate) {
                                error = "This goal already exists for $selectedYear."
                            } else {
                                val old = editing
                                if (old == null) dao.addGoal(YearlyGoalEntity(year = selectedYear, title = cleanTitle, description = description.trim()))
                                else dao.updateGoal(old.copy(title = cleanTitle, description = description.trim()))
                                showDialog = false
                                editing = null
                            }
                        }
                    }
                }) { Text(if (editing == null) "Add" else "Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false; editing = null }) { Text("Cancel") } }
        )
    }

    deleting?.let { goal ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete Goal?") },
            text = { Text("Delete \"${goal.title}\" from $selectedYear?") },
            confirmButton = {
                TextButton(onClick = { scope.launch { dao.deleteGoal(goal); deleting = null } }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
}
