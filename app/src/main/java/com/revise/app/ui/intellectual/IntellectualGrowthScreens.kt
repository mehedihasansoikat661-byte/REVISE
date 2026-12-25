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
    // Add a Skill now uses the same date-based entries and history as Skill Development Routine.
    // Both screens stay synchronized; the master skill list remains available to Skill Time Tracker.
    SkillDevelopmentRoutineScreen(dao, onBack, pageTitle = "Add a Skill")
}

@Composable
fun SkillDevelopmentRoutineScreen(dao: IntellectualDao, onBack: () -> Unit, pageTitle: String = "Skill Development Routine") {
    var selectedDate by remember { mutableStateOf(LocalDate.now().toString()) }
    val routines by dao.getDailySkillEntries(selectedDate).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    // Keep skills visible in Skill Time Tracker without making its time records date-specific.
    LaunchedEffect(routines) {
        routines.forEach { dao.addSkill(SkillEntity(it.skill, "")) }
    }
    var title by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf("") }
    var dateError by remember { mutableStateOf("") }
    val done = routines.count { it.completed }
    IntellectualPage(pageTitle, onBack) {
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
                            if (changed > 0 || old == clean) {
                                dao.addSkill(SkillEntity(clean, ""))
                                title = ""; editing = null; showAdd = false
                            } else error = "Could not rename this skill."
                        } else {
                            val inserted = dao.addDailySkillEntry(SkillDailyEntryEntity(selectedDate, clean))
                            if (inserted == -1L) error = "This skill is already on this date." else {
                                dao.addSkill(SkillEntity(clean, ""))
                                title = ""; showAdd = false
                            }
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
        Text("Select a previous date to see each skill's Target and Actual time.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val historyDates = (records.map { it.date } + targets.map { it.targetDate }).distinct().sortedDescending()
        historyDates.forEach { historyDate ->
            val dateRecords = records.filter { it.date == historyDate }
            val dateTargets = targets.filter { it.targetDate == historyDate }
            var expandedHistory by remember(historyDate) { mutableStateOf(false) }
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(Modifier.fillMaxWidth().padding(10.dp)) {
                    TextButton(onClick = { expandedHistory = !expandedHistory }, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(historyDate, fontWeight = FontWeight.SemiBold)
                            Text(if (expandedHistory) "Hide ▲" else "View Target & Actual ▼")
                        }
                    }
                    if (expandedHistory) {
                        val historySkills = (dateTargets.map { it.skill } + dateRecords.map { it.skill }).distinct().sorted()
                        historySkills.forEach { historySkill ->
                            val target = dateTargets.firstOrNull { it.skill == historySkill }
                            val actual = dateRecords.filter { it.skill == historySkill }.sumOf { it.hours * 60 + it.minutes }
                            val matchingRecord = dateRecords.firstOrNull { it.skill == historySkill }
                            Divider()
                            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
                                Text(historySkill, fontWeight = FontWeight.SemiBold)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Target: " + (target?.let { "${it.hours}h ${it.minutes}m" } ?: "Not set"))
                                    Text("Actual: " + if (actual == 0) "—" else "${actual / 60}h ${actual % 60}m")
                                }
                                if (matchingRecord != null) {
                                    Row {
                                        TextButton(onClick = {
                                            editingRecordId = matchingRecord.id
                                            date = matchingRecord.date
                                            skill = matchingRecord.skill
                                            hours = matchingRecord.hours.toString()
                                            minutes = matchingRecord.minutes.toString()
                                            message = ""
                                        }) { Text("Edit Actual") }
                                        TextButton(onClick = { pendingDeleteRecordId = matchingRecord.id }) { Text("Delete Actual") }
                                    }
                                }
                            }
                        }
                        if (historySkills.isEmpty()) Text("No target or actual records for this date.")
                    }
                }
            }
        }
        if (historyDates.isEmpty()) Text("No learning history yet.")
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
    val history by dao.getBookReadingEntries().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Non-fiction") }
    var totalPages by remember { mutableStateOf("") }
    var editingBook by remember { mutableStateOf<BookEntity?>(null) }
    var pendingDeleteBookTitle by remember { mutableStateOf<String?>(null) }

    var readingDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var readingBook by remember { mutableStateOf("") }
    var targetPages by remember { mutableStateOf("") }
    var actualPages by remember { mutableStateOf("") }
    var editingEntry by remember { mutableStateOf<BookReadingEntryEntity?>(null) }
    var pendingDeleteEntry by remember { mutableStateOf<BookReadingEntryEntity?>(null) }
    var bookMenuExpanded by remember { mutableStateOf(false) }
    var entryError by remember { mutableStateOf("") }
    val validDate = runCatching { LocalDate.parse(readingDate); true }.getOrDefault(false)
    val targetValue = targetPages.toIntOrNull()
    val actualValue = actualPages.toIntOrNull()
    val validPages = targetValue != null && actualValue != null && targetValue >= 0 && actualValue >= 0 && (targetValue > 0 || actualValue > 0)

    IntellectualPage("Reading Books", onBack) {
        Text("Track Fiction and Non-fiction reading, plus daily page targets and actual reading.")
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
                dao.saveBook(BookEntity(title = title.trim(), author = author.trim(), category = category,
                    currentPage = old?.currentPage ?: 0, totalPages = totalPages.toIntOrNull() ?: 0,
                    completed = old?.completed ?: false))
                title = ""; author = ""; totalPages = ""; editingBook = null
            }
        }, enabled = title.trim().isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
            Text(if (editingBook == null) "+ Add Book" else "Update Book")
        }

        Divider(Modifier.padding(vertical = 16.dp))
        Text("Daily Reading Record", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(readingDate, { readingDate = it; entryError = "" }, label = { Text("Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true, isError = !validDate)
        Box {
            OutlinedTextField(readingBook, { readingBook = it; entryError = "" }, label = { Text("Book title") }, modifier = Modifier.fillMaxWidth(), singleLine = true, readOnly = true, trailingIcon = { TextButton(onClick = { bookMenuExpanded = true }) { Text("Select") } })
            DropdownMenu(expanded = bookMenuExpanded, onDismissRequest = { bookMenuExpanded = false }) {
                books.forEach { book -> DropdownMenuItem(text = { Text(book.title) }, onClick = { readingBook = book.title; bookMenuExpanded = false }) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(targetPages, { targetPages = it.filter(Char::isDigit).take(5); entryError = "" }, label = { Text("Target pages") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            OutlinedTextField(actualPages, { actualPages = it.filter(Char::isDigit).take(5); entryError = "" }, label = { Text("Actual pages") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
        }
        if (entryError.isNotBlank()) Text(entryError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        Button(onClick = {
            val dateOk = runCatching { LocalDate.parse(readingDate).toString() }.getOrNull()
            val t = targetPages.toIntOrNull()
            val a = actualPages.toIntOrNull()
            if (dateOk == null) entryError = "Enter a valid date in YYYY-MM-DD format."
            else if (books.none { it.title == readingBook }) entryError = "Select a book from My Books first."
            else if (t == null || a == null || t < 0 || a < 0 || (t == 0 && a == 0)) entryError = "Enter a Target or Actual page count greater than zero."
            else scope.launch {
                val oldEntry = editingEntry
                if (oldEntry != null && (oldEntry.date != dateOk || oldEntry.bookTitle != readingBook)) {
                    dao.deleteBookReadingEntry(oldEntry.date, oldEntry.bookTitle)
                }
                dao.saveBookReadingEntry(BookReadingEntryEntity(dateOk, readingBook, t, a))
                editingEntry = null
                targetPages = ""; actualPages = ""; entryError = ""
            }
        }, enabled = validDate && validPages && readingBook.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text(if (editingEntry == null) "Save Daily Reading" else "Update Daily Reading")
        }
        Text("Saving the same book on the same date updates that record instead of creating a duplicate.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)

        Divider(Modifier.padding(vertical = 16.dp))
        Text("Reading History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (history.isEmpty()) Text("No daily reading records yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
        history.groupBy { it.date }.toSortedMap(compareByDescending { it }).forEach { (date, entries) ->
            Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(date, fontWeight = FontWeight.Bold)
                    entries.forEach { entry ->
                        Divider(Modifier.padding(vertical = 7.dp))
                        Text(entry.bookTitle, fontWeight = FontWeight.SemiBold)
                        Text("Target: ${entry.targetPages} pages  •  Actual: ${entry.actualPages} pages", style = MaterialTheme.typography.bodySmall)
                        val difference = entry.targetPages - entry.actualPages
                        Text(if (difference > 0) "Shortfall: $difference pages" else if (difference < 0) "Target exceeded by ${-difference} pages" else "Target achieved", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        Row {
                            TextButton(onClick = {
                                editingEntry = entry
                                readingDate = entry.date
                                readingBook = entry.bookTitle
                                targetPages = entry.targetPages.toString()
                                actualPages = entry.actualPages.toString()
                                entryError = ""
                            }) { Text("Edit") }
                            TextButton(onClick = { pendingDeleteEntry = entry }) { Text("Delete") }
                        }
                    }
                }
            }
        }

        Divider(Modifier.padding(vertical = 16.dp))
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
                            editingBook = book; title = book.title; author = book.author
                            category = book.category; totalPages = if (book.totalPages > 0) book.totalPages.toString() else ""
                        }) { Text("Edit book") }
                        TextButton(onClick = { pendingDeleteBookTitle = book.title }) { Text("Delete book") }
                    }
                }
            }
        }
        if (books.isEmpty()) Text("No books added yet.")
    }
    pendingDeleteBookTitle?.let { bookTitle ->
        AlertDialog(onDismissRequest = { pendingDeleteBookTitle = null }, title = { Text("Delete book?") },
            text = { Text("This will permanently delete $bookTitle from your reading list. Its reading history will remain available.") },
            confirmButton = { TextButton(onClick = { scope.launch { dao.deleteBook(bookTitle); pendingDeleteBookTitle = null } }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { pendingDeleteBookTitle = null }) { Text("Cancel") } })
    }
    pendingDeleteEntry?.let { entry ->
        AlertDialog(onDismissRequest = { pendingDeleteEntry = null }, title = { Text("Delete reading record?") },
            text = { Text("Delete ${entry.bookTitle}'s reading record for ${entry.date}?") },
            confirmButton = { TextButton(onClick = { scope.launch { dao.deleteBookReadingEntry(entry.date, entry.bookTitle); pendingDeleteEntry = null } }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { pendingDeleteEntry = null }) { Text("Cancel") } })
    }
}
