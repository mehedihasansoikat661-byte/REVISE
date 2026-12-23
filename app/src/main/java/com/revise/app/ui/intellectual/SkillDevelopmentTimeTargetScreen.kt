package com.revise.app.ui.intellectual

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import com.revise.app.data.local.dao.IntellectualDao
import com.revise.app.data.local.entity.SkillEntity
import com.revise.app.data.local.entity.SkillTimeTargetEntity
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeParseException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkillDevelopmentTimeTargetScreen(dao: IntellectualDao, onBack: () -> Unit) {
    val skills by dao.getSkills().collectAsState(initial = emptyList())
    val targets by dao.getSkillTimeTargets().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var skill by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val existing by dao.getSkillTimeTarget(date, skill).collectAsState(initial = null)

    LaunchedEffect(date, skill, existing) {
        hours = existing?.hours?.toString() ?: ""
        minutes = existing?.minutes?.toString() ?: ""
        message = ""
    }
    val validDate = try { LocalDate.parse(date); true } catch (_: DateTimeParseException) { false }
    val h = hours.toIntOrNull()
    val m = minutes.toIntOrNull()
    val validTime = h != null && m != null && h >= 0 && m in 0..59 && (h > 0 || m > 0)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        TextButton(onClick = onBack) { Text("← Back to Intellectual Growth") }
        Text("Skill Development Time Target", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Set your own target for each skill and date. You can change it whenever you need.")
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(date, { date = it }, label = { Text("Target date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(Modifier.height(10.dp))
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
            OutlinedTextField(skill, { skill = it }, readOnly = false, label = { Text("Skill") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth(), singleLine = true)
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                skills.forEach { item -> DropdownMenuItem(text = { Text(item.name) }, onClick = { skill = item.name; expanded = false }) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(hours, { hours = it.filter(Char::isDigit).take(3) }, label = { Text("Target hours") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(2) }, label = { Text("Target minutes") }, modifier = Modifier.weight(1f), singleLine = true)
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            scope.launch {
                val name = skill.trim()
                if (name.isNotEmpty()) {
                    dao.addSkill(SkillEntity(name))
                    dao.saveSkillTimeTarget(SkillTimeTargetEntity(date, name, h!!, m!!))
                    message = "Daily skill target saved."
                }
            }
        }, enabled = validDate && validTime && skill.trim().isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Save Daily Target") }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(22.dp))
        Text("Saved Daily Targets", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (targets.isEmpty()) Text("No skill targets saved yet.")
        targets.forEach { target ->
            Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(target.skill, fontWeight = FontWeight.SemiBold)
                        Text(target.targetDate, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("${target.hours}h ${target.minutes}m")
                    TextButton(onClick = { date = target.targetDate; skill = target.skill }) { Text("Edit") }
                }
            }
        }
    }
}
