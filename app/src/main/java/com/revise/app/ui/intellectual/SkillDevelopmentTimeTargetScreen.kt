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
import com.revise.app.data.local.entity.SkillPermanentTargetEntity
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkillDevelopmentTimeTargetScreen(dao: IntellectualDao, onBack: () -> Unit) {
    val skills by dao.getSkills().collectAsState(initial = emptyList())
    val targets by dao.getPermanentSkillTargets().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var skill by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val selectedTarget = targets.firstOrNull { it.skill == skill }

    LaunchedEffect(skill, targets) {
        hours = selectedTarget?.hours?.toString() ?: ""
        minutes = selectedTarget?.minutes?.toString() ?: ""
        message = ""
    }

    val h = hours.toIntOrNull()
    val m = minutes.toIntOrNull()
    val validTime = h != null && m != null && h >= 0 && m in 0..59 && (h > 0 || m > 0)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        TextButton(onClick = onBack) { Text("← Back to Intellectual Growth") }
        Text("Skill Development Time (Permanent)", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Set one permanent daily target for each skill. It stays saved until you edit or delete it.")
        Spacer(Modifier.height(18.dp))

        if (skills.isEmpty()) {
            Text("Add your skills first in Add a Skill.")
        } else {
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                OutlinedTextField(
                    value = skill,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Select skill") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                    singleLine = true
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    skills.forEach { item ->
                        DropdownMenuItem(text = { Text(item.name) }, onClick = { skill = item.name; expanded = false })
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(hours, { hours = it.filter(Char::isDigit).take(3) }, label = { Text("Target hours") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(2) }, label = { Text("Target minutes") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    scope.launch {
                        dao.savePermanentSkillTarget(SkillPermanentTargetEntity(skill, h!!, m!!))
                        message = "Permanent skill target saved."
                    }
                },
                enabled = skill.isNotBlank() && validTime,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (selectedTarget == null) "Save Permanent Target" else "Update Permanent Target") }
            if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
        }

        Spacer(Modifier.height(22.dp))
        Text("Permanent Skill Targets", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (targets.isEmpty()) Text("No permanent skill targets saved yet.")
        targets.forEach { target ->
            Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(target.skill, fontWeight = FontWeight.SemiBold)
                        Text("Daily target · Permanent", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("${target.hours}h ${target.minutes}m")
                    TextButton(onClick = { skill = target.skill }) { Text("Edit") }
                    TextButton(onClick = { scope.launch { dao.deletePermanentSkillTarget(target.skill); if (skill == target.skill) skill = "" } }) { Text("Delete") }
                }
            }
        }
    }
}
