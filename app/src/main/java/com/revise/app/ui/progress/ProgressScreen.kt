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
import androidx.compose.material.icons.outlined.NightsStay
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
        DashboardTile("Spiritual Growth", "Completed / Total", Icons.Outlined.NightsStay, SpiritualBg, SpiritualInk),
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
                    LineChartCard(
                        "Study — Target vs Actual",
                        chartDates.map { date ->
                            ChartPoint(
                                dateLabel(date),
                                rangedStudy.filter { it.date == date }.sumOf { it.hours * 60 + it.minutes } / 60f,
                                rangedTargets.firstOrNull { it.targetDate == date }?.let { it.hours + it.minutes / 60f }
                            )
                        },
                        "Actual", "Target",
                        actualColor = Color(0xFF3456A5),
                        targetColor = Color(0xFFD6A04B),
                        cardBackground = PersonalBg,
                        titleColor = PersonalInk
                    )
                    Text("Study subject list: ${subjects.size}", color = Navy, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
                    SuggestionCard("Study", studySuggestion(rangedStudy.isNotEmpty(), rangedTargets.isNotEmpty(), targetMet, rangedTargets.size), PersonalBg, PersonalInk)
                }
                "Intellectual Growth" -> {
                    DetailMetric("Skill Learning Time", formatMinutes(skillMinutes))
                    DetailMetric("Skill Sessions", rangedSkillTimes.size.toString())
                    DetailMetric("Completed Routines", "$completedRoutines / ${routines.size}")
                    DetailMetric("Books Completed", "$completedBooks / ${books.size}")
                    LineChartCard(
                        "Skills — Actual Learning Time",
                        chartDates.map { date ->
                            ChartPoint(dateLabel(date), rangedSkillTimes.filter { it.date == date }.sumOf { it.hours * 60 + it.minutes } / 60f)
                        },
                        "Actual", null,
                        actualColor = IntellectualInk,
                        targetColor = Color(0xFF8CBF9D),
                        cardBackground = IntellectualBg,
                        titleColor = IntellectualInk,
                        note = "Skill time targets are not currently saved, so the Target line is not plotted."
                    )
                    SuggestionCard("Skills", skillsSuggestion(rangedSkillTimes.isNotEmpty(), skillMinutes, completedRoutines, routines.size), IntellectualBg, IntellectualInk)
                }
                "Spiritual Growth" -> {
                    DetailMetric("Completed Activities", "$spiritualDone / ${rangedSpiritual.size}")
                    BarChartCard("Spiritual — Completed / Total", chartDates.map { date ->
                        ChartPoint(dateLabel(date), rangedSpiritual.count { it.date == date && it.completed }.toFloat(), 9f)
                    }, SpiritualInk, SpiritualBg, Color(0xFFD8C7EA))
                    SuggestionCard("Spiritual", spiritualSuggestion(rangedSpiritual.isNotEmpty(), spiritualPercent), SpiritualBg, SpiritualInk)
                }
                "Self-Care" -> {
                    DetailMetric("Completed Habits", "$selfCareDone / ${rangedSelfCare.size}")
                    BarChartCard("Self-care — Completed / Total", chartDates.map { date ->
                        ChartPoint(dateLabel(date), rangedSelfCare.count { it.date == date && it.completed }.toFloat(), 6f)
                    }, SelfCareInk, SelfCareBg, Color(0xFFB7DCDD))
                    SuggestionCard("Self-care", selfCareSuggestion(rangedSelfCare.isNotEmpty(), selfCarePercent), SelfCareBg, SelfCareInk)
                }
                "Improvement Suggestions" -> {
                    SuggestionCard("Study", studySuggestion(rangedStudy.isNotEmpty(), rangedTargets.isNotEmpty(), targetMet, rangedTargets.size), PersonalBg, PersonalInk)
                    SuggestionCard("Skills", skillsSuggestion(rangedSkillTimes.isNotEmpty(), skillMinutes, completedRoutines, routines.size), IntellectualBg, IntellectualInk)
                    SuggestionCard("Spiritual", spiritualSuggestion(rangedSpiritual.isNotEmpty(), spiritualPercent), SpiritualBg, SpiritualInk)
                    SuggestionCard("Self-care", selfCareSuggestion(rangedSelfCare.isNotEmpty(), selfCarePercent), SelfCareBg, SelfCareInk)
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
private fun SuggestionCard(title: String, message: String, background: Color = Color.White, foreground: Color = Navy) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = background)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = foreground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(message, color = foreground, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun LineChartCard(
    title: String,
    points: List<ChartPoint>,
    actualLabel: String,
    targetLabel: String?,
    actualColor: Color,
    targetColor: Color,
    cardBackground: Color,
    titleColor: Color,
    note: String? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = titleColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(top = 10.dp, bottom = 8.dp)
            ) {
                if (targetLabel != null) LegendDot(targetLabel, targetColor)
                LegendDot(actualLabel, actualColor)
            }
            if (points.none { it.actual > 0f } && points.none { (it.target ?: 0f) > 0f }) {
                Text(
                    "No records for this period yet.",
                    color = titleColor.copy(alpha = 0.75f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 28.dp)
                )
            } else {
                Canvas(Modifier.fillMaxWidth().height(170.dp)) {
                    val left = 8.dp.toPx()
                    val right = size.width - 8.dp.toPx()
                    val top = 12.dp.toPx()
                    val bottom = size.height - 12.dp.toPx()
                    val maxValue = (points.maxOfOrNull { maxOf(it.actual, it.target ?: 0f) } ?: 1f)
                        .coerceAtLeast(1f) * 1.15f
                    repeat(4) { index ->
                        val y = top + (bottom - top) * index / 3f
                        drawLine(
                            Color(0x66FFFFFF),
                            androidx.compose.ui.geometry.Offset(left, y),
                            androidx.compose.ui.geometry.Offset(right, y),
                            1.dp.toPx()
                        )
                    }
                    fun drawSeries(values: List<Float?>, color: Color) {
                        val valid = values.mapIndexedNotNull { index, value -> value?.let { index to it } }
                        valid.forEachIndexed { position, pair ->
                            val x = if (points.size <= 1) (left + right) / 2f
                                else left + (right - left) * pair.first / (points.size - 1).toFloat()
                            val y = bottom - (pair.second / maxValue) * (bottom - top)
                            drawCircle(color, 3.5.dp.toPx(), androidx.compose.ui.geometry.Offset(x, y))
                            if (position > 0) {
                                val previous = valid[position - 1]
                                val px = if (points.size <= 1) (left + right) / 2f
                                    else left + (right - left) * previous.first / (points.size - 1).toFloat()
                                val py = bottom - (previous.second / maxValue) * (bottom - top)
                                drawLine(
                                    color,
                                    androidx.compose.ui.geometry.Offset(px, py),
                                    androidx.compose.ui.geometry.Offset(x, y),
                                    2.5.dp.toPx()
                                )
                            }
                        }
                    }
                    drawSeries(points.map { it.target }, targetColor)
                    drawSeries(points.map { it.actual }, actualColor)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(points.firstOrNull()?.label.orEmpty(), color = titleColor, fontSize = 10.sp)
                    if (points.size > 2) Text(points[points.size / 2].label, color = titleColor, fontSize = 10.sp)
                    Text(points.lastOrNull()?.label.orEmpty(), color = titleColor, fontSize = 10.sp)
                }
            }
            if (note != null) {
                Text(note, color = titleColor.copy(alpha = 0.8f), fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun BarChartCard(
    title: String,
    points: List<ChartPoint>,
    accent: Color,
    cardBackground: Color,
    totalColor: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            if (points.none { it.actual > 0f }) {
                Text(
                    "No completed activities recorded for this period.",
                    color = accent.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 28.dp)
                )
            } else {
                Canvas(Modifier.fillMaxWidth().height(170.dp).padding(top = 12.dp)) {
                    val count = points.size.coerceAtLeast(1)
                    val groupWidth = size.width / count
                    val barWidth = (groupWidth * 0.48f).coerceAtMost(18.dp.toPx())
                    val maxValue = (points.maxOfOrNull { it.target ?: it.actual } ?: 1f).coerceAtLeast(1f)
                    points.forEachIndexed { index, point ->
                        val x = groupWidth * index + (groupWidth - barWidth) / 2f
                        val totalHeight = size.height * 0.82f
                        val totalBar = totalHeight * ((point.target ?: 0f) / maxValue)
                        val completedBar = totalHeight * (point.actual / maxValue)
                        drawRoundRect(
                            totalColor,
                            androidx.compose.ui.geometry.Offset(x, size.height - totalBar),
                            androidx.compose.ui.geometry.Size(barWidth, totalBar),
                            androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
                        )
                        drawRoundRect(
                            accent,
                            androidx.compose.ui.geometry.Offset(x, size.height - completedBar),
                            androidx.compose.ui.geometry.Size(barWidth, completedBar),
                            androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(points.firstOrNull()?.label.orEmpty(), color = accent, fontSize = 10.sp)
                    if (points.size > 2) Text(points[points.size / 2].label, color = accent, fontSize = 10.sp)
                    Text(points.lastOrNull()?.label.orEmpty(), color = accent, fontSize = 10.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 8.dp)) {
                LegendDot("Completed", accent)
                LegendDot("Total", totalColor)
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(8.dp).background(color, RoundedCornerShape(50)))
        Text(label, color = Color.Gray, fontSize = 11.sp)
    }
}

private fun dateLabel(value: String): String = try { LocalDate.parse(value).dayOfMonth.toString() } catch (_: Exception) { value }

private fun studySuggestion(hasRecords: Boolean, hasTargets: Boolean, achieved: Int, total: Int): String = when {
    !hasRecords -> "এই সময়ের পড়াশোনার সময় এখনো রেকর্ড হয়নি। প্রতিদিনের Study Time লিখে রাখো।"
    !hasTargets -> "Study Time রেকর্ড হয়েছে, কিন্তু এই সময়ের Target নেই। আগের দিন থেকেই বাস্তবসম্মত দৈনিক লক্ষ্য নির্ধারণ করো।"
    achieved == total -> "চমৎকার! এই সময়ের সব Study Target পূরণ হয়েছে। একই ধারাবাহিকতা বজায় রেখে দুর্বল বিষয়গুলোতেও সময় দাও।"
    else -> "তোমার " + total + "টি Study Target-এর মধ্যে " + achieved + "টি পূরণ হয়েছে। যেদিন ঘাটতি হয়েছে, পরের দিন সময় ভাগ করে পড়া শেষ করো।"
}

private fun skillsSuggestion(hasRecords: Boolean, minutes: Int, completed: Int, total: Int): String = when {
    !hasRecords && total == 0 -> "এই সময়ের Skill Learning বা Routine-এর কোনো রেকর্ড নেই। একটি skill বেছে নিয়ে নিয়মিত অনুশীলনের সময় লিখে রাখো।"
    !hasRecords -> "এই সময় Skill Learning Time রেকর্ড হয়নি। Routine থাকলে সেটি সম্পন্ন করো এবং শেখার সময়ও নথিভুক্ত করো।"
    minutes < 60 -> "এই সময় Skill Learning হয়েছে " + minutes + " মিনিট। প্রতিদিন নির্দিষ্ট অনুশীলনের সময় রাখো এবং শেখা বিষয় কাজে প্রয়োগ করো।"
    total > 0 && completed < total -> "Skill Learning চলছে। বাকি " + (total - completed) + "টি routine ধাপে ধাপে শেষ করার পরিকল্পনা করো।"
    else -> "ভালো অগ্রগতি। নিয়মিত অনুশীলন চালিয়ে যাও এবং শেখা skill দিয়ে ছোট বাস্তব কাজ সম্পন্ন করো।"
}

private fun spiritualSuggestion(hasRecords: Boolean, percent: Float): String = when {
    !hasRecords -> "এই সময়ের Spiritual activity রেকর্ড পাওয়া যায়নি। পাঁচ ওয়াক্ত নামাজসহ দৈনিক আমলগুলো নিয়মিত ট্র্যাক করো।"
    percent >= 1f -> "আলহামদুলিল্লাহ, এই সময়ের রেকর্ড করা সব Spiritual activity সম্পন্ন হয়েছে। ইবাদতে আন্তরিকতা ও ধারাবাহিকতা বজায় রাখো।"
    else -> "কিছু Spiritual activity অসম্পূর্ণ রয়েছে। নিয়মিত নামাজ ও প্রতিদিনের কুরআন পড়া/শোনার অভ্যাসে মনোযোগ দাও।"
}

private fun selfCareSuggestion(hasRecords: Boolean, percent: Float): String = when {
    !hasRecords -> "এই সময়ের Self-care রেকর্ড নেই। ঘুম, পানি পান, দাঁত ব্রাশ ও ব্যায়ামের অভ্যাসগুলো প্রতিদিন ট্র্যাক করো।"
    percent >= 1f -> "দারুণ! এই সময়ের রেকর্ড করা সব Self-care habit সম্পন্ন হয়েছে। স্বাস্থ্যকর রুটিন বজায় রাখো।"
    else -> "কিছু Self-care habit বাদ পড়েছে। ঘুম, পানি পান ও ব্যায়ামের জন্য নির্দিষ্ট সময় ঠিক করে ধারাবাহিকতা বাড়াও।"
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
