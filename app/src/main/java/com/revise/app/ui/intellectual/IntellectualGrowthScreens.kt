package com.revise.app.ui.intellectual

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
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
    var pendingDeleteSkill by remember { mutableStateOf<String?>(null) }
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
                    TextButton(onClick = { pendingDeleteSkill = skill.name }) { Text("Delete") }
                }
            }
        }
        if (skills.isEmpty()) Text("No skills added yet.")
    }
    pendingDeleteSkill?.let { skillName ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSkill = null },
            title = { Text("Delete skill?") },
            text = { Text("Delete $skillName and its linked targets and learning-time records?") },
            confirmButton = { TextButton(onClick = {
                scope.launch {
                    dao.deleteSkillTimeRecords(skillName)
                    dao.deleteSkillTimeTargets(skillName)
                    dao.deletePermanentSkillTarget(skillName)
                    dao.deleteSkill(skillName)
                    if (editingSkill == skillName) { editingSkill = null; name = ""; note = "" }
                }
                pendingDeleteSkill = null
            }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { pendingDeleteSkill = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SkillDevelopmentRoutineScreen(dao: IntellectualDao, onBack: () -> Unit) {
    var selectedDate by remember { mutableStateOf(LocalDate.now().toString()) }
    val routines by dao.getDailySkillEntries(selectedDate).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf("") }
    var dateError by remember { mutableStateOf("") }
    val done = routines.count { it.completed }
    IntellectualPage("Skill Development Routine", onBack) {
        Text("Add the skills you practice on each date, then tick them when completed.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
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
                Text("$done / ${routines.size} completed", fontWeight = FontWeight.SemiBold)
                LinearProgressIndicator(progress = { if (routines.isEmpty()) 0f else done.toFloat() / routines.size }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        routines.forEach { item ->
            var expanded by remember(item.skill) { mutableStateOf(false) }
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(item.completed, { checked -> scope.launch { dao.setDailySkillCompletion(selectedDate, item.skill, checked) } })
                    Text(item.skill, Modifier.weight(1f))
                    Text(if (item.completed) "Done" else "Pending", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Box {
                        IconButton(onClick = { expanded = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Options") }
                        DropdownMenu(expanded, { expanded = false }) {
                            DropdownMenuItem(text = { Text("Edit") }, onClick = { expanded = false; title = item.skill; editing = item.skill; error = "" })
                            DropdownMenuItem(text = { Text("Delete") }, onClick = { expanded = false; deleting = item.skill })
                        }
                    }
                }
            }
        }
        if (routines.isEmpty()) Text("No skills added for this date yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 18.dp))
        OutlinedButton(onClick = { title = ""; error = ""; editing = null; showAdd = true }, modifier = Modifier.fillMaxWidth(), enabled = dateError.isEmpty()) { Text("+ Add Skill") }
        if (showAdd || editing != null) {
            AlertDialog(onDismissRequest = { title = ""; editing = null; showAdd = false }, title = { Text(if (editing == null) "Add Skill" else "Edit Skill") },
                text = { Column {
                    OutlinedTextField(title, { title = it; error = "" }, label = { Text("Skill name") }, singleLine = true)
                    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                } },
                confirmButton = { TextButton(onClick = {
                    val clean = title.trim()
                    if (clean.isNotEmpty()) scope.launch {
                        if (routines.any { it.skill.equals(clean, true) && it.skill != editing }) error = "This skill is already on this date."
                        else if (editing != null) {
                            val old = editing!!
                            val changed = dao.renameDailySkillEntry(selectedDate, old, clean)
                            if (changed > 0 || old == clean) { title = ""; editing = null; showAdd = false } else error = "Could not rename this skill."
                        } else {
                            val inserted = dao.addDailySkillEntry(SkillDailyEntryEntity(selectedDate, clean))
                            if (inserted == -1L) error = "This skill is already on this date." else { title = ""; showAdd = false }
                        }
                    }
                }, enabled = title.trim().isNotEmpty()) { Text(if (editing == null) "Add" else "Save") } },
                dismissButton = { TextButton(onClick = { title = ""; editing = null; showAdd = false }) { Text("Cancel") } })
        }
        deleting?.let { skill ->
            AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Delete skill?") }, text = { Text("Delete $skill from $selectedDate?") },
                confirmButton = { TextButton(onClick = { scope.launch { dao.deleteDailySkillEntry(selectedDate, skill); deleting = null } }) { Text("Delete") } },
                dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } })
        }
    }
}

@Composable
fun SkillDevelopmentTimeScreen(dao: IntellectualDao, onBack: () -> Unit) {
    val skills by dao.getSkills().collectAsState(initial = emptyList())
    val records by dao.getSkillTimeRecords().collectAsState(initial = emptyList())
    val targets by dao.getSkillTimeTargets().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var skill by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var editingRecordId by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteRecordId by remember { mutableStateOf<Long?>(null) }
    val validDate = try { LocalDate.parse(date); true } catch (_: DateTimeParseException) { false }
    val h = hours.toIntOrNull()
    val m = minutes.toIntOrNull()
    val validTime = h != null && m != null && h >= 0 && m in 0..59 && (h > 0 || m > 0)

    IntellectualPage("Skill Time Tracker", onBack) {
        Text("Record actual time spent and compare it with the daily target for the selected date.")
        OutlinedTextField(date, { date = it; message = "" }, label = { Text("Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        if (!validDate) Text("Enter a valid date in YYYY-MM-DD format.", color = MaterialTheme.colorScheme.error)

        Text("My Skills", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
        if (skills.isEmpty()) {
            Text("Add a skill first in Add a Skill.")
        } else {
            skills.forEach { item ->
                val target = targets.firstOrNull { it.targetDate == date && it.skill == item.name }
                val actualMinutes = records.filter { it.date == date && it.skill == item.name }.sumOf { it.hours * 60 + it.minutes }
                Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Column(Modifier.fillMaxWidth().padding(13.dp)) {
                        Text(item.name, fontWeight = FontWeight.SemiBold)
                        Text("Target: " + (target?.let { "${it.hours}h ${it.minutes}m" } ?: "Not set"), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                        Text("Actual: " + if (actualMinutes == 0) "—" else "${actualMinutes / 60}h ${actualMinutes % 60}m", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 2.dp))
                        TextButton(onClick = { skill = item.name; hours = ""; minutes = ""; message = "" }) { Text("Record Time Spent") }
                    }
                }
            }
        }

        if (skill.isNotBlank()) {
            Text("Record Time Spent — $skill", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(hours, { hours = it.filter(Char::isDigit).take(3) }, label = { Text("Hours") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(2) }, label = { Text("Minutes") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            }
            Button(
                onClick = {
                    scope.launch {
                        val id = editingRecordId
                        if (id == null) dao.addSkillTime(SkillTimeEntity(date = date, skill = skill, hours = h!!, minutes = m!!))
                        else dao.updateSkillTime(id, date, skill, h!!, m!!)
                        editingRecordId = null
                        message = if (id == null) "Learning time saved." else "Learning time updated."
                        hours = ""
                        minutes = ""
                    }
                },
                enabled = validDate && validTime && skills.any { it.name == skill },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (editingRecordId == null) "Save Learning Time" else "Update Learning Time") }
            if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
        }

        Spacer(Modifier.height(16.dp))
        Text("Learning History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        records.forEach { record ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { Text(record.skill, fontWeight = FontWeight.Medium); Text(record.date, style = MaterialTheme.typography.bodySmall) }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${record.hours}h ${record.minutes}m")
                        Row {
                            TextButton(onClick = {
                                editingRecordId = record.id
                                date = record.date
                                skill = record.skill
                                hours = record.hours.toString()
                                minutes = record.minutes.toString()
                                message = ""
                            }) { Text("Edit") }
                            TextButton(onClick = { pendingDeleteRecordId = record.id }) { Text("Delete") }
                        }
                    }
                }
            }
        }
        if (records.isEmpty()) Text("No learning records yet.")
    }
    pendingDeleteRecordId?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDeleteRecordId = null },
            title = { Text("Delete learning record?") },
            text = { Text("This learning-time record will be permanently deleted.") },
            confirmButton = {
                TextButton(onClick = { scope.launch { dao.deleteSkillTime(id) }; pendingDeleteRecordId = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteRecordId = null }) { Text("Cancel") } }
        )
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
    var editingBook by remember { mutableStateOf<BookEntity?>(null) }
    var pendingDeleteBookTitle by remember { mutableStateOf<String?>(null) }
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
        Button(onClick = {
            scope.launch {
                val old = editingBook
                dao.saveBook(BookEntity(
                    title = title.trim(),
                    author = author.trim(),
                    category = category,
                    currentPage = old?.currentPage ?: 0,
                    totalPages = totalPages.toIntOrNull() ?: 0,
                    completed = old?.completed ?: false
                ))
                title = ""; author = ""; totalPages = ""; editingBook = null
            }
        }, enabled = title.trim().isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
            Text(if (editingBook == null) "+ Add Book" else "Update Book")
        }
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
                    Row {
                        TextButton(onClick = {
                            editingBook = book
                            title = book.title
                            author = book.author
                            category = book.category
                            totalPages = if (book.totalPages > 0) book.totalPages.toString() else ""
                        }) { Text("Edit book") }
                        TextButton(onClick = { pendingDeleteBookTitle = book.title }) { Text("Delete book") }
                    }
                }
            }
        }
        if (books.isEmpty()) Text("No books added yet.")
    }
    pendingDeleteBookTitle?.let { bookTitle ->
        AlertDialog(
            onDismissRequest = { pendingDeleteBookTitle = null },
            title = { Text("Delete book?") },
            text = { Text("This will permanently delete $bookTitle from your reading list.") },
            confirmButton = {
                TextButton(onClick = { scope.launch { dao.deleteBook(bookTitle) }; pendingDeleteBookTitle = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteBookTitle = null }) { Text("Cancel") } }
        )
    }
}
