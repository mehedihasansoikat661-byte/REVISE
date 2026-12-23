package com.revise.app.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.History
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.revise.app.data.local.dao.*
import java.time.LocalDate
import java.time.format.DateTimeParseException

private val Navy = Color(0xFF101A35)
private val Background = Color(0xFFF7F8FC)

private val OverallBg = Color(0xFFE8EEFF)
private val OverallInk = Color(0xFF3456A5)
private val PersonalBg = Color(0xFFFFF1DC)
private val PersonalInk = Color(0xFFA66B19)
private val IntellectualBg = Color(0xFFE4F5EA)
private val IntellectualInk = Color(0xFF26734B)
private val SpiritualBg = Color(0xFFF1E8FA)
private val SpiritualInk = Color(0xFF7950A5)
private val SelfCareBg = Color(0xFFE0F3F4)
private val SelfCareInk = Color(0xFF24777A)
private val SuggestionsBg = Color(0xFFFCE9E9)
private val SuggestionsInk = Color(0xFFA94747)
private val HistoryBg = Color(0xFFEDF0F5)
private val HistoryInk = Color(0xFF34445E)

private data class HistoryEntry(
    val date: String,
    val category: String,
    val activity: String,
    val completed: Boolean
)

private data class ChartPoint(val label: String, val actual: Float, val target: Float? = null)

private data class DashboardTile(
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val background: Color,
    val foreground: Color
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

    var selectedSection by remember { mutableStateOf<String?>(null) }
    var selectedRange by remember { mutableStateOf("Daily") }

    val today = LocalDate.now()
    val rangeDays = when (selectedRange) {
        "Daily" -> 1L
        "Weekly" -> 7L
        else -> 30L
    }
    val rangeStart = today.minusDays(rangeDays - 1)
    val dateInRange: (String) -> Boolean = { value ->
        try {
            val date = LocalDate.parse(value)
            !date.isBefore(rangeStart) && !date.isAfter(today)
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
    val studyTargetMinutes = rangedTargets.sumOf { it.hours * 60 + it.minutes }
    val targetMet = rangedTargets.count { target ->
        val actual = rangedStudy.firstOrNull { it.date == target.targetDate }
        actual != null && actual.hours * 60 + actual.minutes >= target.hours * 60 + target.minutes
    }
    val studyPercent = if (studyTargetMinutes == 0) 0f else
        (studyMinutes.toFloat() / studyTargetMinutes).coerceIn(0f, 1f)
    val spiritualDone = rangedSpiritual.count { it.completed }
    val selfCareDone = rangedSelfCare.count { it.completed }
    val spiritualPercent = if (rangedSpiritual.isEmpty()) 0f else
        spiritualDone.toFloat() / rangedSpiritual.size
    val selfCarePercent = if (rangedSelfCare.isEmpty()) 0f else
        selfCareDone.toFloat() / rangedSelfCare.size
    val completedRoutines = routines.count { it.completed }
    val completedBooks = books.count { it.completed }
    val chartDates = (0 until rangeDays.toInt()).map { rangeStart.plusDays(it.toLong()).toString() }
    val history = buildList {
        rangedStudy.forEach {
            add(HistoryEntry(it.date, "Personal Growth", "Study time: ${it.hours}h ${it.minutes}m", true))
        }
        rangedSkillTimes.forEach {
            add(HistoryEntry(it.date, "Intellectual Growth", "${it.skill}: ${it.hours}h ${it.minutes}m", true))
        }
        rangedSpiritual.forEach {
            add(HistoryEntry(it.date, "Spiritual Growth", it.activity, it.completed))
        }
        rangedSelfCare.forEach {
            add(HistoryEntry(it.date, "Self-Care", it.activity, it.completed))
        }
    }.sortedByDescending { it.date }

    val activeDays = buildSet {
        rangedStudy.forEach { add(it.date) }
        rangedSkillTimes.forEach { add(it.date) }
        rangedSpiritual.forEach { add(it.date) }
        rangedSelfCare.forEach { add(it.date) }
    }.size
    val consistency = (activeDays.toFloat() / rangeDays.toFloat()).coerceIn(0f, 1f)

    val tiles = listOf(
        
        DashboardTile("Personal Growth", "Target vs Actual", Icons.Outlined.BarChart, PersonalBg, PersonalInk),
        DashboardTile("Intellectual Growth", "Target vs Actual", Icons.Outlined.Psychology, IntellectualBg, IntellectualInk),
        DashboardTile("Spiritual Growth", "Completed / Total", Icons.Outlined.SelfImprovement, SpiritualBg, SpiritualInk),
        DashboardTile("Self-Care", "Completed / Total", Icons.Outlined.FavoriteBorder, SelfCareBg, SelfCareInk),
        
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        if (selectedSection == null) {
            Text("Progress & Performance", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Navy)
            Text(
                "Track your growth and performance",
                fontSize = 13.sp,
                color = Color.Gray,
                modifier = Modifier.padding(top = 5.dp, bottom = 12.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                listOf("Daily", "Weekly", "Monthly").forEach { range ->
                    FilterChip(selected = selectedRange == range, onClick = { selectedRange = range }, label = { Text(range) })
                }
            }
            tiles.chunked(2).forEach { rowTiles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowTiles.forEach { tile ->
                        DashboardGridCard(
                            tile = tile,
                            modifier = Modifier.weight(1f),
                            onClick = { selectedSection = tile.title }
                        )
                    }
                    if (rowTiles.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
            }
            Card(
                modifier = Modifier.fillMaxWidth().clickable { selectedSection = "Overall Progress" },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = OverallBg)
            ) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.PieChart, contentDescription = "Overall Performance", tint = OverallInk, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Overall Performance", color = OverallInk, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Combined growth overview", color = OverallInk, fontSize = 12.sp)
                    }
                    Text("›", color = OverallInk, fontSize = 26.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth().clickable { selectedSection = "Improvement Suggestions" },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SuggestionsBg)
            ) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Lightbulb, contentDescription = "Improvement Suggestions", tint = SuggestionsInk, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Improvement Suggestions", color = SuggestionsInk, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Personal guidance from your activity", color = SuggestionsInk, fontSize = 12.sp)
                    }
                    Text("›", color = SuggestionsInk, fontSize = 26.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth().clickable { selectedSection = "Activity History" },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = HistoryBg)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.History, contentDescription = "Activity History", tint = HistoryInk, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Activity History", color = HistoryInk, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Daily records and completed or missed activities", color = HistoryInk, fontSize = 12.sp)
                    }
                    Text("›", color = HistoryInk, fontSize = 26.sp)
                }
            }
        } else {
            TextButton(onClick = { selectedSection = null }) {
                Text("← Back to Progress", color = Navy)
            }
            Text(selectedSection!!, fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Navy)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Daily", "Weekly", "Monthly").forEach { range ->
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

            when (selectedSection) {
                "Overall Progress" -> {
                    DetailMetric("Study Time", formatMinutes(studyMinutes))
                    DetailMetric("Skill Learning Time", formatMinutes(skillMinutes))
                    DetailMetric("Spiritual Activities", "${spiritualDone} / ${rangedSpiritual.size}")
                    DetailMetric("Self-Care Habits", "${selfCareDone} / ${rangedSelfCare.size}")
                    DetailMetric("Active Days", "${activeDays} / ${rangeDays}")
                    DetailProgress("Activity consistency", consistency)
                }
                "Personal Growth" -> {
                    DetailMetric("Target Hours", formatMinutes(studyTargetMinutes))
                    DetailMetric("Actual Hours", formatMinutes(studyMinutes))
                    DetailMetric("Targets Achieved", "${targetMet} / ${rangedTargets.size}")
                    LineChartCard("Study — Target vs Actual", chartDates.map { date ->
                        ChartPoint(dateLabel(date), rangedStudy.filter { it.date == date }.sumOf { it.hours * 60 + it.minutes } / 60f,
                            rangedTargets.firstOrNull { it.targetDate == date }?.let { it.hours + it.minutes / 60f })
                    }, "Actual", "Target", PersonalInk)
                    Text("Study subject list: ${subjects.size}", color = Navy, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
                    SuggestionCard("Study", studySuggestion(rangedStudy.isNotEmpty(), rangedTargets.isNotEmpty(), targetMet, rangedTargets.size), PersonalBg, PersonalInk)
                }
                "Intellectual Growth" -> {
                    DetailMetric("Skill Learning Time", formatMinutes(skillMinutes))
                    DetailMetric("Skill Sessions", rangedSkillTimes.size.toString())
                    DetailMetric("Completed Routines", "$completedRoutines / ${routines.size}")
                    DetailMetric("Books Completed", "$completedBooks / ${books.size}")
                    SuggestionCard(
                        if (rangedSkillTimes.isEmpty()) "Record your skill-learning time to start tracking progress."
                        else "শুধু পরিকল্পনা করে সময় নষ্ট করো না। দক্ষতা অর্জন করতে চাইলে অলসতা বাদ দিয়ে কাজে নামো।"
                    )
                }
                "Spiritual Growth" -> {
                    DetailMetric("Completed Activities", "$spiritualDone / ${rangedSpiritual.size}")
                    DetailProgress("Completion", spiritualPercent)
                    SuggestionCard(
                        when {
                            rangedSpiritual.isEmpty() -> "এই সময়ের ইবাদতের রেকর্ড পাওয়া যায়নি। নিয়মিত ট্র্যাকার আপডেট করো।"
                            spiritualPercent >= 1f -> "আলহামদুলিল্লাহ, এই সময়ের আমলগুলো সুন্দরভাবে সম্পন্ন করেছ। আল্লাহর সন্তুষ্টির জন্য এই ধারাবাহিকতা বজায় রাখো।"
                            else -> "কিছু আমল সম্পন্ন হয়েছে, আলহামদুলিল্লাহ। ইবাদতে আরও নিয়মিত হওয়ার চেষ্টা করো।"
                        }
                    )
                }
                "Self-Care" -> {
                    DetailMetric("Completed Habits", "$selfCareDone / ${rangedSelfCare.size}")
                    DetailProgress("Completion", selfCarePercent)
                    SuggestionCard(
                        when {
                            rangedSelfCare.isEmpty() -> "এই সময়ের Self-Care রেকর্ড পাওয়া যায়নি। প্রতিদিনের অভ্যাসগুলো ট্র্যাক করো।"
                            selfCarePercent >= 1f -> "দারুণ! নিজের যত্নের অভ্যাসগুলো বজায় রাখো।"
                            else -> "কিছু অভ্যাস মেনেছ, কিন্তু ধারাবাহিকতা এখনও দুর্বল। নিজের প্রতি দায়িত্বশীল হও।"
                        }
                    )
                }
                "Improvement Suggestions" -> {
                    if (rangedStudy.isEmpty()) SuggestionCard("পড়াশোনায় নিয়মিত রেকর্ড রাখো, যাতে নিজের অগ্রগতি বুঝতে পারো।")
                    else if (rangedTargets.isNotEmpty() && targetMet < rangedTargets.size) SuggestionCard("নিজের ভবিষ্যৎ নিয়ে সত্যিই চিন্তিত হলে অবহেলা বন্ধ করো। সময় নষ্টের মূল্য একদিন তোমাকেই দিতে হবে—এখনই কাজে প্রমাণ দাও।")
                    else SuggestionCard("আলহামদুলিল্লাহ, ভালো অগ্রগতি। ধারাবাহিকতা ধরে রাখো এবং পরবর্তী লক্ষ্য নির্ধারণ করো।")
                    if (rangedSkillTimes.isEmpty()) SuggestionCard("দক্ষতা বাড়াতে নিয়মিত অনুশীলনের সময় নির্ধারণ করো।")
                    if (spiritualPercent < 1f) SuggestionCard("ইবাদতে আরও যত্নবান ও নিয়মিত হওয়ার চেষ্টা করো। আল্লাহর সন্তুষ্টিকে প্রাধান্য দাও।")
                    if (selfCarePercent < 1f) SuggestionCard("নিজের যত্নে অবহেলা বন্ধ করো। নিজের জীবনকে সুশৃঙ্খল করার দায়িত্ব তোমারই।")
                }
                "Activity History" -> {
                    Text("Latest activity records", color = Color.Gray, fontSize = 12.sp)
                    if (history.isEmpty()) {
                        EmptyHistoryCard()
                    } else {
                        history.forEach { HistoryRow(it) }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DashboardGridCard(tile: DashboardTile, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.heightIn(min = 124.dp).clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = tile.background),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Icon(tile.icon, contentDescription = tile.title, tint = tile.foreground, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(12.dp))
            Text(tile.title, color = tile.foreground, fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp)
            Text(tile.subtitle, color = tile.foreground, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun DetailMetric(title: String, value: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = Color.Gray, fontSize = 13.sp)
            Text(value, color = Navy, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DetailProgress(title: String, progress: Float) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, color = Navy, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text("${(progress.coerceIn(0f, 1f) * 100).toInt()}%", color = Navy, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(7.dp),
                color = Color(0xFFD6B45C),
                trackColor = Color(0xFFE8EBF1)
            )
        }
    }
}

@Composable
private fun SuggestionCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Text(message, color = Navy, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun HistoryRow(entry: HistoryEntry) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(entry.category, color = Navy, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(entry.date, color = Color.Gray, fontSize = 11.sp)
            }
            Text(entry.activity, color = Navy, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
            Text(
                if (entry.completed) "Completed" else "Not completed",
                color = if (entry.completed) Color(0xFF287A4B) else Color(0xFFB26A20),
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}

@Composable
private fun EmptyHistoryCard() {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Text("No activity records found for this period yet.", modifier = Modifier.padding(16.dp), color = Color.Gray)
    }
}

private fun formatMinutes(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours == 0) "${minutes}m" else "${hours}h ${minutes}m"
}
