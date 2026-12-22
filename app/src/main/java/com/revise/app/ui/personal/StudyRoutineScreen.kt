package com.revise.app.ui.personal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.revise.app.data.local.dao.StudySubjectDao
import com.revise.app.data.local.entity.StudySubjectEntity
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyRoutineScreen(
    dao: StudySubjectDao,
    onBack: () -> Unit
) {
    val subjects by dao.getAllSubjects().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var showAddDialog by remember { mutableStateOf(false) }
    var subjectName by remember { mutableStateOf("") }
    var editingSubject by remember { mutableStateOf<String?>(null) }
    var deletingSubject by remember { mutableStateOf<String?>(null) }
    var editError by remember { mutableStateOf("") }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
        ) {
            TextButton(onClick = onBack) {
                Text("← Back to Personal Growth")
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Study Routine",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(18.dp))

            if (subjects.isEmpty()) {
                Text(
                    "No subjects added yet. Tap + Add Subject to get started.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.weight(1f))
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(subjects, key = { it.subject }) { subject ->
                        key(subject.subject) {
                            var menuExpanded by remember { mutableStateOf(false) }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = subject.subject,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Checkbox(
                                        checked = subject.completed,
                                        onCheckedChange = { checked ->
                                            scope.launch {
                                                dao.updateSubject(subject.copy(completed = checked))
                                            }
                                        }
                                    )
                                    IconButton(onClick = { menuExpanded = true }) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "Subject options"
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Edit Subject") },
                                            onClick = {
                                                menuExpanded = false
                                                subjectName = subject.subject
                                                editError = ""
                                                editingSubject = subject.subject
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Delete Subject") },
                                            onClick = {
                                                menuExpanded = false
                                                deletingSubject = subject.subject
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    subjectName = ""
                    showAddDialog = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("+ Add Subject")
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Subject") },
            text = {
                OutlinedTextField(
                    value = subjectName,
                    onValueChange = { subjectName = it },
                    label = { Text("Subject name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanName = subjectName.trim()
                        if (cleanName.isNotEmpty()) {
                            scope.launch {
                                dao.addSubject(StudySubjectEntity(subject = cleanName))
                            }
                            showAddDialog = false
                        }
                    },
                    enabled = subjectName.trim().isNotEmpty()
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    editingSubject?.let { oldName ->
        AlertDialog(
            onDismissRequest = { editingSubject = null },
            title = { Text("Edit Subject") },
            text = {
                Column {
                    OutlinedTextField(
                        value = subjectName,
                        onValueChange = {
                            subjectName = it
                            editError = ""
                        },
                        label = { Text("Subject name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (editError.isNotBlank()) {
                        Text(
                            editError,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newName = subjectName.trim()
                        if (newName.isNotEmpty()) {
                            scope.launch {
                                val changed = dao.renameSubject(oldName, newName)
                                if (changed > 0 || newName == oldName) {
                                    editingSubject = null
                                } else {
                                    editError = "A subject with this name already exists."
                                }
                            }
                        }
                    },
                    enabled = subjectName.trim().isNotEmpty()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingSubject = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    deletingSubject?.let { subjectNameToDelete ->
        AlertDialog(
            onDismissRequest = { deletingSubject = null },
            title = { Text("Delete Subject?") },
            text = { Text("Are you sure you want to delete $subjectNameToDelete? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            dao.deleteSubject(subjectNameToDelete)
                            deletingSubject = null
                        }
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingSubject = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
