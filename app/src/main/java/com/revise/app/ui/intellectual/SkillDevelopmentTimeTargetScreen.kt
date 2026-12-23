package com.revise.app.ui.intellectual

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.revise.app.data.local.dao.IntellectualDao
import com.revise.app.data.local.entity.SkillTimeTargetEntity
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeParseException

@Composable
fun SkillDevelopmentTimeTargetScreen(dao: IntellectualDao, onBack: () -> Unit) {
    val skills by dao.getSkills().collectAsState(initial = emptyList())
    val targets by dao.getSkillTimeTargets().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var skill by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<SkillTimeTargetEntity?>(null) }
    var message by remember { mutableStateOf("") }
    val validDate = try { LocalDate.parse(date); true } catch (_: DateTimeParseException) { false }
    val h = hours.toIntOrNull()
    val m = minutes.toIntOrNull()
    val validTime = h != null && m != null && h >= 0 && m in 0..59 && (h > 0 || m > 0)
    val selected = targets.firstOrNull { it.targetDate == date && it.skill == skill }

    LaunchedEffect(date, skill, targets, editing) {
        if (!editing) {
            hours = selected?.hours?.toString() ?: ""
            minutes = selected?.minutes?.toString() ?: ""
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        TextButton(onClick = onBack) { Text("← Back to Intellectual Growth") }
        Text("Skill Development Time", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Set a daily time target for each skill and date.")
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(date, { date = it; editing = false; message = "" }, label = { Text("Target date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        if (!validDate) Text("Enter a valid date in YYYY-MM-DD format.", color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(10.dp))
        if (skills.isEmpty()) Text("Add your skills first in Add a Skill.")
        else {
            Text("Select skill", fontWeight = FontWeight.SemiBold)
            skills.forEach { item ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    RadioButton(selected = skill == item.name, onClick = { skill = item.name; editing = false; message = "" })
                    Text(item.name)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(hours, { hours = it.filter(Char::isDigit).take(3) }, label = { Text("Target hours") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(2) }, label = { Text("Target minutes") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    scope.launch {
                        dao.saveSkillTimeTarget(SkillTimeTargetEntity(date, skill, h!!, m!!))
                        editing = false
                        message = "Daily skill target saved."
                    }
                },
                enabled = validDate && skill.isNotBlank() && validTime,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (selected == null) "Save Daily Target" else "Update Daily Target") }
            if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(22.dp))
        Text("Saved Skill Targets", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (targets.isEmpty()) Text("No skill targets saved yet.")
        targets.forEach { target ->
            Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(target.skill, fontWeight = FontWeight.SemiBold)
                        Text(target.targetDate, style = MaterialTheme.typography.bodySmall)
                        Text("Target: ${target.hours}h ${target.minutes}m", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = {
                        date = target.targetDate
                        skill = target.skill
                        hours = target.hours.toString()
                        minutes = target.minutes.toString()
                        editing = true
                        message = ""
                    }) { Text("Edit") }
                    TextButton(onClick = { pendingDelete = target }) { Text("Delete") }
                }
            }
        }
    }
    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete skill target?") },
            text = { Text("Delete the target for ${target.skill} on ${target.targetDate}?") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { dao.deleteSkillTimeTarget(target.targetDate, target.skill) }
                    if (date == target.targetDate && skill == target.skill) { hours = ""; minutes = ""; editing = false }
                    pendingDelete = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
}
