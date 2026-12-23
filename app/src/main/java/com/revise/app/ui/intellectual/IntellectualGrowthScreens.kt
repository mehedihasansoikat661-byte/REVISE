package com.revise.app.ui.intellectual

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.revise.app.data.local.dao.IntellectualDao
import com.revise.app.data.local.entity.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeParseException

@Composable
private fun IntellectualPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        TextButton(onClick = onBack) { Text("← Back to Intellectual Growth") }
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        content()
    }
}

@Composable
fun SkillLearningTrackerScreen(dao: IntellectualDao, onBack: () -> Unit) {
    val skills by dao.getSkills().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var editingSkill by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("") }

    IntellectualPage("Add a Skill", onBack) {
        OutlinedTextField(name, { name = it; message = "" }, label = { Text("Skill name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                val newName = name.trim()
                val oldName = editingSkill
                scope.launch {
                    if (oldName == null) {
                        if (skills.any { it.name.equals(newName, ignoreCase = true) }) {
                            message = "This skill already exists."
                        } else {
                            dao.addSkill(SkillEntity(newName, note.trim()))
                            message = "Skill added."
                            name = ""
                            note = ""
                        }
                    } else if (oldName != newName && skills.any { it.name.equals(newName, ignoreCase = true) }) {
                        message = "A skill with this name already exists."
                    } else {
                        dao.updateSkill(oldName, newName, note.trim())
                        if (oldName != newName) {
                            dao.renameSkillTimeRecords(oldName, newName)
                            dao.renameSkillTimeTargets(oldName, newName)
                            dao.renamePermanentSkillTarget(oldName, newName)
                        }
                        editingSkill = null
                        name = ""
                        note = ""
                        message = "Skill updated."
                    }
                }
            },
            enabled = name.trim().isNotEmpty(),
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (editingSkill == null) "+ Add New Skill" else "Update Skill") }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(16.dp))
        Text("My Skills", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        skills.forEach { skill ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(skill.name, fontWeight = FontWeight.SemiBold)
                        if (skill.note.isNotBlank()) Text(skill.note, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = {
                        editingSkill = skill.name
                        name = skill.name
                        note = skill.note
                        message = ""
                    }) { Text("Edit") }
                    TextButton(onClick = {
                        scope.launch {
                            dao.deleteSkillTimeRecords(skill.name)
                            dao.deleteSkillTimeTargets(skill.name)
                            dao.deletePermanentSkillTarget(skill.name)
                            dao.deleteSkill(skill.name)
                            if (editingSkill == skill.name) {
                                editingSkill = null
                                name = ""
                                note = ""
                            }
                        }
                    }) { Text("Delete") }
                }
            }
        }
        if (skills.isEmpty()) Text("No skills added yet.")
    }
}

@Composable
fun SkillDevelopmentRoutineScreen(dao: IntellectualDao, onBack: () -> Unit) {
    val routines by dao.getRoutines().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    IntellectualPage("Skill Development Routine", onBack) {
        Text("Add learning activities and tick them when completed.")
        OutlinedTextField(title, { title = it }, label = { Text("Routine activity") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Button(onClick = { scope.launch { dao.addRoutine(SkillRoutineEntity(title = title.trim())); title = "" } }, enabled = title.trim().isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("+ Add Routine") }
        routines.forEach { item ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(item.completed, { checked -> scope.launch { dao.setRoutineCompleted(item.id, checked) } })
                    Text(item.title, Modifier.weight(1f))
                    TextButton(onClick = { scope.launch { dao.deleteRoutine(item.id) } }) { Text("Delete") }
                }
            }
        }
        if (routines.isEmpty()) Text("No routine activities added yet.")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkillDevelopmentTimeScreen(dao: IntellectualDao, onBack: () -> Unit) {
    val skills by dao.getSkills().collectAsState(initial = emptyList())
    val records by dao.getSkillTimeRecords().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var skill by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var newSkill by remember { mutableStateOf("") }
    val validDate = try { LocalDate.parse(date); true } catch (_: DateTimeParseException) { false }
    val h = hours.toIntOrNull()
    val m = minutes.toIntOrNull()
    val validTime = h != null && m != null && h >= 0 && m in 0..59 && (h > 0 || m > 0)
    IntellectualPage("Skill Development Time Tracking", onBack) {
        Text("Enter your learning time manually.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(newSkill, { newSkill = it }, label = { Text("Add a new skill") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedButton(onClick = { scope.launch { val value = newSkill.trim(); if (value.isNotEmpty()) { dao.addSkill(SkillEntity(value)); skill = value; newSkill = "" } } }, enabled = newSkill.trim().isNotEmpty()) { Text("Add") }
        }
        OutlinedTextField(date, { date = it }, label = { Text("Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        if (skills.isEmpty()) {
            OutlinedTextField(skill, { skill = it }, label = { Text("Skill name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        } else {
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                OutlinedTextField(skill, { }, readOnly = true, label = { Text("Select skill") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    skills.forEach { item -> DropdownMenuItem(text = { Text(item.name) }, onClick = { skill = item.name; expanded = false }) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(hours, { hours = it.filter(Char::isDigit).take(3) }, label = { Text("Hours") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(2) }, label = { Text("Minutes") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
        }
        Button(onClick = { scope.launch { dao.addSkillTime(SkillTimeEntity(date = date, skill = skill.trim(), hours = h!!, minutes = m!!)); message = "Learning time saved."; hours = ""; minutes = "" } }, enabled = validDate && validTime && skill.trim().isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Save Learning Time") }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text("Learning History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        records.forEach { record ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { Text(record.skill, fontWeight = FontWeight.Medium); Text(record.date, style = MaterialTheme.typography.bodySmall) }
                    Text("${record.hours}h ${record.minutes}m")
                }
            }
        }
        if (records.isEmpty()) Text("No learning records yet.")
    }
}

@Composable
fun BookReadingScreen(dao: IntellectualDao, onBack: () -> Unit) {
    val books by dao.getBooks().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Non-fiction") }
    var totalPages by remember { mutableStateOf("") }
    IntellectualPage("Reading Books", onBack) {
        Text("Track Fiction and Non-fiction reading.")
        OutlinedTextField(title, { title = it }, label = { Text("Book title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(author, { author = it }, label = { Text("Author (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(category == "Fiction", { category = "Fiction" }); Text("Fiction")
            Spacer(Modifier.width(12.dp))
            RadioButton(category == "Non-fiction", { category = "Non-fiction" }); Text("Non-fiction")
        }
        OutlinedTextField(totalPages, { totalPages = it.filter(Char::isDigit).take(5) }, label = { Text("Total pages (optional)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
        Button(onClick = { scope.launch { dao.saveBook(BookEntity(title = title.trim(), author = author.trim(), category = category, totalPages = totalPages.toIntOrNull() ?: 0)); title = ""; author = ""; totalPages = "" } }, enabled = title.trim().isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("+ Add Book") }
        Spacer(Modifier.height(16.dp))
        Text("My Books", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        books.forEach { book ->
            var pageText by remember(book.title, book.currentPage) { mutableStateOf(book.currentPage.toString()) }
            Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(book.title, fontWeight = FontWeight.SemiBold)
                            Text(if (book.author.isBlank()) book.category else "${book.category} • ${book.author}", style = MaterialTheme.typography.bodySmall)
                        }
                        Checkbox(book.completed, { checked -> scope.launch { dao.saveBook(book.copy(completed = checked)) } })
                    }
                    if (book.totalPages > 0) {
                        Text("Progress: ${book.currentPage}/${book.totalPages} pages")
                        LinearProgressIndicator(progress = { (book.currentPage.toFloat() / book.totalPages).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(pageText, { pageText = it.filter(Char::isDigit).take(5) }, label = { Text("Current page") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                            TextButton(onClick = { val page = pageText.toIntOrNull(); if (page != null && page in 0..book.totalPages) scope.launch { dao.saveBook(book.copy(currentPage = page, completed = page == book.totalPages)) } }) { Text("Save") }
                        }
                    }
                    TextButton(onClick = { scope.launch { dao.deleteBook(book.title) } }) { Text("Delete book") }
                }
            }
        }
        if (books.isEmpty()) Text("No books added yet.")
    }
}
