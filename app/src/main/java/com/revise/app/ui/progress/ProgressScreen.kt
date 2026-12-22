package com.revise.app.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.revise.app.data.local.dao.*
import com.revise.app.data.local.entity.*
import java.time.LocalDate
import java.time.format.DateTimeParseException

private val Navy = Color(0xFF101A35)
private val Gold = Color(0xFFD6B45C)
private val Background = Color(0xFFF7F8FC)

private data class HistoryEntry(
    val date: String,
    val category: String,
    val activity: String,
    val completed: Boolean
)

@Composable
fun ProgressScreen(
    studyTimeDao: StudyTimeDao,
    studyTargetDao: StudyTargetDao,
    studySubjectDao: StudySubjectDao,
    intellectualDao: IntellectualDao,
    spiritualDao: SpiritualDao,
    selfCareDao: SelfCareDao
) {
    val studyRecords by studyTimeDao.getAllStudyRecords().collectAsState(initial = emptyList())
    val studyTargets by studyTargetDao.getAllTargets().collectAsState(initial = emptyList())
    val subjects by studySubjectDao.getAllSubjects().collectAsState(initial = emptyList())
    val skillTimes by intellectualDao.getSkillTimeRecords().collectAsState(initial = emptyList())
    val routines by intellectualDao.getRoutines().collectAsState(initial = emptyList())
    val books by intellectualDao.getBooks().collectAsState(initial = emptyList())
    val spiritualRecords by spiritualDao.getAllRecords().collectAsState(initial = emptyList())
    val selfCareRecords by selfCareDao.getAllRecords().collectAsState(initial = emptyList())

    var selectedRange by remember { mutableStateOf("7 Days") }
    val today = LocalDate.now()
    val rangeDays = if (selectedRange == "Today") 1L else if (selectedRange == "30 Days") 30L else 7L
    val rangeStart = today.minusDays(rangeDays - 1)
    val dateInRange: (String) -> Boolean = { value ->
        try {
            val parsed = LocalDate.parse(value)
            !parsed.isBefore(rangeStart) && !parsed.isAfter(today)
        } catch (_: DateTimeParseException) {
            false
        }
    }

    val rangedStudy = studyRecords.filter { dateInRange(it.date) }
    val rangedTargets = studyTargets.filter { dateInRange(it.targetDate) }
    val rangedSkillTimes = skillTimes.filter { dateInRange(it.date) }
    val rangedSpiritual = spiritualRecords.filter { dateInRange(it.date) }
    val rangedSelfCare = selfCareRecords.filter { dateInRange(it.date) }

    val studyMinutes = rangedStudy.sumOf { it.hours * 60 + it.minutes }
    val skillMinutes = rangedSkillTimes.sumOf { it.hours * 60 + it.minutes }
    val spiritualDone = rangedSpiritual.count { it.completed }
    val selfCareDone = rangedSelfCare.count { it.completed }
    val spiritualPercent = if (rangedSpiritual.isEmpty()) 0f else spiritualDone.toFloat() / rangedSpiritual.size
    val selfCarePercent = if (rangedSelfCare.isEmpty()) 0f else selfCareDone.toFloat() / rangedSelfCare.size

    val targetMet = rangedTargets.count { target ->
        val actual = rangedStudy.firstOrNull { it.date == target.targetDate }
        actual != null && actual.hours * 60 + actual.minutes >= target.hours * 60 + target.minutes
    }
    val targetPercent = if (rangedTargets.isEmpty()) 0f else targetMet.toFloat() / rangedTargets.size

    val history = buildList {
        rangedStudy.forEach { add(HistoryEntry(it.date, "Personal", "Study time: ${it.hours}h ${it.minutes}m", true)) }
        rangedSkillTimes.forEach { add(HistoryEntry(it.date, "Intellectual", "${it.skill}: ${it.hours}h ${it.minutes}m", true)) }
        rangedSpiritual.forEach { add(HistoryEntry(it.date, "Spiritual", it.activity, it.completed)) }
        rangedSelfCare.forEach { add(HistoryEntry(it.date, "Self-Care", it.activity, it.completed)) }
    }.sortedByDescending { it.date }.take(12)

    val activeDays = buildSet {
        rangedStudy.forEach { add(it.date) }
        rangedSkillTimes.forEach { add(it.date) }
        rangedSpiritual.forEach { add(it.date) }
        rangedSelfCare.forEach { add(it.date) }
    }.size
    val consistency = activeDays.toFloat() / rangeDays.toFloat()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("Performance Dashboard", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Navy)
        Spacer(Modifier.height(6.dp))
        Text("Your growth, progress and activity history in one place.", fontSize = 13.sp, color = Color.Gray)
        Spacer(Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Today", "7 Days", "30 Days").forEach { range ->
                FilterChip(
                    selected = selectedRange == range,
                    onClick = { selectedRange = range },
                    label = { Text(range) }
                )
            }
        }
        Text(
            "${rangeStart} to ${today}",
            color = Color.Gray,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
        )

        Text("Overall Overview", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("Study Time", formatMinutes(studyMinutes), Modifier.weight(1f))
            MetricCard("Skill Time", formatMinutes(skillMinutes), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("Active Days", "$activeDays / $rangeDays", Modifier.weight(1f))
            MetricCard("Study Targets", "$targetMet / ${rangedTargets.size}", Modifier.weight(1f))
        }

        Spacer(Modifier.height(18.dp))
        Text("Growth Reports", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy)
        ReportCard(
            "Personal Growth",
            "Study time: ${formatMinutes(studyMinutes)}",
            "Study targets achieved: $targetMet / ${rangedTargets.size}",
            targetPercent,
            "Subject checklist: ${subjects.count { it.completed }} / ${subjects.size} completed"
        )
        ReportCard(
            "Intellectual Growth",
            "Skill development time: ${formatMinutes(skillMinutes)}",
            "Saved routines completed: ${routines.count { it.completed }} / ${routines.size}",
            if (routines.isEmpty()) 0f else routines.count { it.completed }.toFloat() / routines.size,
            "Books completed: ${books.count { it.completed }} / ${books.size}"
        )
        ReportCard(
            "Spiritual Growth",
            "Completed records: $spiritualDone / ${rangedSpiritual.size}",
            "Recorded activities in this period",
            spiritualPercent,
            "Daily prayers, Tahajjud, Quran and Hadith"
        )
        ReportCard(
            "Self-Care",
            "Completed records: $selfCareDone / ${rangedSelfCare.size}",
            "Recorded habits in this period",
            selfCarePercent,
            "Sleep, water, hygiene, exercise and self-control"
        )

        Spacer(Modifier.height(18.dp))
        Text("Consistency Analysis", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy)
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("$activeDays active days out of $rangeDays", fontWeight = FontWeight.SemiBold, color = Navy)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(progress = consistency, modifier = Modifier.fillMaxWidth(), color = Gold)
                Text("${(consistency * 100).toInt()}% activity consistency", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(top = 6.dp))
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("Improvement Suggestions", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy)
        val suggestions = buildList {
            if (rangedStudy.isEmpty()) add("Add your study time record to track Personal Growth.")
            else if (rangedTargets.isNotEmpty() && targetMet < rangedTargets.size) add("Review your study targets and plan a realistic daily study session.")
            if (rangedSkillTimes.isEmpty()) add("Record a skill-learning session to build Intellectual Growth history.")
            if (rangedSpiritual.isEmpty()) add("Update your Spiritual Growth tracker to see your consistency.")
            else if (spiritualPercent < 0.7f) add("Try to make your spiritual activities more consistent.")
            if (rangedSelfCare.isEmpty()) add("Update your Self-Care checklist to track daily habits.")
            else if (selfCarePercent < 0.7f) add("Choose one or two missed self-care habits to improve tomorrow.")
        }
        val finalSuggestions = suggestions.ifEmpty {
            listOf("Great work. Keep your current routine consistent.")
        }
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                finalSuggestions.forEach { suggestion ->
                    Text("• $suggestion", color = Navy, fontSize = 13.sp, modifier = Modifier.padding(vertical = 4.dp))
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("Calendar & Activity History", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy)
        Text("Latest 12 records in the selected period", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
        if (history.isEmpty()) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Text("No activity records found for this period yet.", modifier = Modifier.padding(16.dp), color = Color.Gray)
            }
        } else {
            history.forEach { entry ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(entry.category, color = Navy, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(entry.date, color = Color.Gray, fontSize = 11.sp)
                        }
                        Text(entry.activity, color = Navy, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                        Text(if (entry.completed) "Completed" else "Not completed", color = if (entry.completed) Color(0xFF287A4B) else Color(0xFFB26A20), fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.padding(vertical = 5.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title, fontSize = 12.sp, color = Color.Gray)
            Text(value, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Navy, modifier = Modifier.padding(top = 5.dp))
        }
    }
}

@Composable
private fun ReportCard(
    title: String,
    primary: String,
    secondary: String,
    progress: Float,
    note: String
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Navy)
            Text(primary, fontSize = 13.sp, color = Navy, modifier = Modifier.padding(top = 8.dp))
            Text(secondary, fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(top = 3.dp))
            LinearProgressIndicator(progress = progress.coerceIn(0f, 1f), modifier = Modifier.fillMaxWidth().padding(top = 10.dp), color = Gold)
            Text(note, fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

private fun formatMinutes(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours == 0) "${minutes}m" else "${hours}h ${minutes}m"
}
