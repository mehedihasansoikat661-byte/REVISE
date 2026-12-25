package com.revise.app.ui.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.revise.app.data.local.dao.*
import com.revise.app.data.local.entity.*
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.YearMonth
import java.util.Locale
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlin.math.roundToInt

private val Navy = Color(0xFF101A35)
private val Page = Color(0xFFF7F8FC)
private val PersonalBg = Color(0xFFFFF1DC)
private val PersonalInk = Color(0xFFA66B19)
private val IntellectualBg = Color(0xFFE4F5EA)
private val IntellectualInk = Color(0xFF26734B)
private val SpiritualBg = Color(0xFFF1E8FA)
private val SpiritualInk = Color(0xFF7950A5)
private val SelfCareBg = Color(0xFFE0F3F4)
private val SelfCareInk = Color(0xFF24777A)
private val OverallBg = Color(0xFFE8EEFF)
private val OverallInk = Color(0xFF3456A5)
private val SuggestionsBg = Color(0xFFFCE9E9)
private val SuggestionsInk = Color(0xFFA94747)
private val HistoryBg = Color(0xFFEDF0F5)
private val HistoryInk = Color(0xFF34445E)
private val TargetBlue = Color(0xFF4776D0)
private val ActualGreen = Color(0xFF27966A)

private data class ActivityRow(val date: String, val group: String, val label: String, val done: Boolean, val isPlan: Boolean = false)

@Composable
fun ProgressScreen(
    studyTimeDao: StudyTimeDao,
    studyTargetDao: StudyTargetDao,
    studySubjectDao: StudySubjectDao,
    intellectualDao: IntellectualDao,
    spiritualDao: SpiritualDao,
    selfCareDao: SelfCareDao,
    initialPage: String = "Dashboard"
) {
    val study by studyTimeDao.getAllStudyRecords().collectAsState(initial = emptyList())
    val targets by studyTargetDao.getAllTargets().collectAsState(initial = emptyList())
    val subjects by studySubjectDao.getAllSubjects().collectAsState(initial = emptyList())
    val studyDailyEntries by studySubjectDao.getAllDailyEntries().collectAsState(initial = emptyList())
    val skillTimes by intellectualDao.getSkillTimeRecords().collectAsState(initial = emptyList())
    val skillDailyEntries by intellectualDao.getAllDailySkillEntries().collectAsState(initial = emptyList())
    val skillTargets by intellectualDao.getSkillTimeTargets().collectAsState(initial = emptyList())
    val routines by intellectualDao.getRoutines().collectAsState(initial = emptyList())
    val books by intellectualDao.getBooks().collectAsState(initial = emptyList())
    val bookReadingEntries by intellectualDao.getBookReadingEntries().collectAsState(initial = emptyList())
    val spiritual by spiritualDao.getAllRecords().collectAsState(initial = emptyList())
    val selfCare by selfCareDao.getAllRecords().collectAsState(initial = emptyList())

    var page by remember { mutableStateOf(initialPage) }
    val allHistory = remember(study, targets, skillTimes, skillTargets, spiritual, selfCare, bookReadingEntries) {
        buildList {
            study.forEach { add(ActivityRow(it.date, "Personal Growth", "Study time recorded: ${it.hours}h ${it.minutes}m", true)) }
            targets.forEach { add(ActivityRow(it.targetDate, "Personal Growth", "Study target set: ${it.hours}h ${it.minutes}m", false, true)) }
            skillTimes.forEach { add(ActivityRow(it.date, "Intellectual Growth", "${it.skill}: ${it.hours}h ${it.minutes}m actual learning time", true)) }
            skillTargets.forEach { add(ActivityRow(it.targetDate, "Intellectual Growth", "${it.skill}: target ${it.hours}h ${it.minutes}m", false, true)) }
            spiritual.forEach {
                val activityLabel = when {
                    it.activity == "Dhuhr" && parseDate(it.date)?.dayOfWeek == java.time.DayOfWeek.FRIDAY -> "Dhuhr / Jumu'ah"
                    else -> it.activity
                }
                add(ActivityRow(it.date, "Spiritual Growth", activityLabel, it.completed))
            }
            selfCare.forEach { add(ActivityRow(it.date, "Self-Care", it.activity, it.completed)) }
            bookReadingEntries.forEach { add(ActivityRow(it.date, "Intellectual Growth", "${it.bookTitle}: ${it.actualPages}/${it.targetPages} pages read", it.actualPages >= it.targetPages)) }
        }.sortedByDescending { it.date }
    }

    val today = LocalDate.now()
    val from = today.minusDays(6)
    val weekStudy = study.filter { inRange(it.date, from, today) }
    val weekSkill = skillTimes.filter { inRange(it.date, from, today) }
    val weekSpiritual = spiritual.filter { inRange(it.date, from, today) }
    val weekCare = selfCare.filter { inRange(it.date, from, today) }
    val studyMins = weekStudy.sumOf { it.hours * 60 + it.minutes }
    val skillMins = weekSkill.sumOf { it.hours * 60 + it.minutes }
    val weekTargets = targets.filter { inRange(it.targetDate, from, today) }
    val targetCount = weekTargets.count { t ->
        val actual = study.firstOrNull { it.date == t.targetDate }
        actual != null && actual.hours * 60 + actual.minutes >= t.hours * 60 + t.minutes
    }
    val weekTargetMissed = weekTargets.filter { it.targetDate < today.toString() }.any { target ->
        val actual = study.firstOrNull { it.date == target.targetDate }
        actual == null || actual.hours * 60 + actual.minutes < target.hours * 60 + target.minutes
    }
    val weekSkillTargets = skillTargets.filter { inRange(it.targetDate, from, today) }
    val weekSkillTargetMissed = weekSkillTargets.filter { it.targetDate < today.toString() }.any { target ->
        weekSkill.filter { it.date == target.targetDate && it.skill == target.skill }
            .sumOf { it.hours * 60 + it.minutes } < target.hours * 60 + target.minutes
    }
    val spiritualDone = weekSpiritual.count { it.completed }
    val careDone = weekCare.count { it.completed }
    val completedDaySpiritual = weekSpiritual.filter { it.date < today.toString() }
    val completedDayCare = weekCare.filter { it.date < today.toString() }
    val spiritualTrackedDays = completedDaySpiritual.map { it.date }.distinct().size
    val careTrackedDays = completedDayCare.map { it.date }.distinct().size
    val spiritualRatio = ratio(completedDaySpiritual.count { it.completed }, spiritualTrackedDays * 8)
    val careRatio = ratio(completedDayCare.count { it.completed }, careTrackedDays * 6)
    val activeDays = (weekStudy.map { it.date } + weekSkill.map { it.date } + weekSpiritual.map { it.date } + weekCare.map { it.date }).distinct().size

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (page == "Dashboard") {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 20.dp)) {
                Text("Progress & Performance", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Text("Your growth, one day at a time.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 5.dp, bottom = 18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GrowthCard("Personal Growth", PersonalBg, PersonalInk, Modifier.weight(1f), "study") { page = "Personal Growth" }
                    GrowthCard("Intellectual Growth", IntellectualBg, IntellectualInk, Modifier.weight(1f), "brain") { page = "Intellectual Growth" }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GrowthCard("Spiritual Growth", SpiritualBg, SpiritualInk, Modifier.weight(1f), "moon") { page = "Spiritual Growth" }
                    GrowthCard("Self-Care", SelfCareBg, SelfCareInk, Modifier.weight(1f), "heart") { page = "Self-Care" }
                }
                WideCard("Overall Performance", "View your complete growth overview", OverallBg, OverallInk, "overall") { page = "Overall Performance" }
                WideCard("Improvement Suggestions", "Practical guidance based on your records", SuggestionsBg, SuggestionsInk, "suggest") { page = "Improvement Suggestions" }
                WideCard("Activity History", "Review your recorded activities by date", HistoryBg, HistoryInk, "history") { page = "Activity History" }
                Spacer(Modifier.height(12.dp))
            }
        } else {
            DetailHeader(page) { page = "Dashboard" }
            when (page) {
                "Personal Growth" -> GrowthChartDetail(
                    title = page, records = study.map { it.date to (it.hours * 60 + it.minutes) },
                    targetRecords = targets.associate { it.targetDate to (it.hours * 60 + it.minutes) },
                    accent = PersonalInk, targetAvailable = true
                )
                "Intellectual Growth" -> GrowthChartDetail(
                    title = page, records = skillTimes.groupBy { it.date }.map { (date, rows) -> date to rows.sumOf { it.hours * 60 + it.minutes } },
                    targetRecords = skillTargets.groupBy { it.targetDate }.mapValues { (_, rows) -> rows.sumOf { it.hours * 60 + it.minutes } },
                    accent = IntellectualInk, targetAvailable = skillTargets.isNotEmpty()
                )
                "Spiritual Growth" -> CompletionDetail(
                    spiritual.map { it.date to it.completed }, 8, SpiritualInk,
                    listOf("Five Daily Prayers", "Tahajjud", "Quran Reading & Listening", "Hadith Reading")
                )
                "Self-Care" -> CompletionDetail(
                    selfCare.map { it.date to it.completed }, 6, SelfCareInk,
                    listOf("Sleep", "Water Intake", "Brush Teeth", "Body & Hair Wash", "Freehand Exercise", "Self-Control")
                )
                "Overall Performance" -> OverallDetail(study, skillTimes, targets, skillTargets, spiritual, selfCare, subjects, routines, books)
                "Improvement Suggestions" -> SuggestionsDetail(
                    studyRecords = weekStudy,
                    studyTargets = weekTargets,
                    studyRoutineEntries = studyDailyEntries.filter { inRange(it.date, from, today) },
                    skillRecords = weekSkill,
                    skillTargets = weekSkillTargets,
                    skillRoutineEntries = skillDailyEntries.filter { inRange(it.date, from, today) },
                    spiritualRecords = weekSpiritual,
                    selfCareRecords = weekCare,
                    bookRecords = bookReadingEntries.filter { inRange(it.date, from, today) }
                )
                "Activity History" -> HistoryDetail(allHistory)
            }
        }
    }
}

@Composable
private fun GrowthCard(title: String, bg: Color, ink: Color, modifier: Modifier, icon: String, onClick: () -> Unit) {
    Card(modifier.padding(bottom = 12.dp).height(142.dp).clickable(onClick = onClick), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = bg)) {
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            when (icon) {
                "study" -> ThreeBarsIcon(ink, Modifier.size(30.dp))
                "brain" -> BrainOutlineIcon(ink, Modifier.size(30.dp))
                "moon" -> CrescentStarIcon(ink, Modifier.size(30.dp))
                else -> HeartPulseIcon(ink, Modifier.size(30.dp))
            }
            Text(title, color = ink, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun ThreeBarsIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val width = size.width * .19f
        val gap = size.width * .13f
        val heights = listOf(.42f, .68f, .94f)
        heights.forEachIndexed { i, h ->
            val left = i * (width + gap)
            drawRoundRect(color, Offset(left, size.height * (1f - h)), androidx.compose.ui.geometry.Size(width, size.height * h), androidx.compose.ui.geometry.CornerRadius(width / 3))
        }
    }
}

@Composable
private fun WideCard(title: String, subtitle: String, bg: Color, ink: Color, kind: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 9.dp).clickable(onClick = onClick), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = bg)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(when (kind) { "overall" -> "◫"; "suggest" -> "✦"; else -> "◷" }, color = ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Column(Modifier.weight(1f).padding(start = 13.dp)) {
                Text(title, color = ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitle, color = ink.copy(alpha = .78f), fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp))
            }
            Text("›", color = ink, fontSize = 25.sp)
        }
    }
}

@Composable
private fun DetailHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(start = 8.dp, end = 18.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground) }
        Text(title, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
private fun GrowthChartDetail(
    title: String,
    records: List<Pair<String, Int>>,
    targetRecords: Map<String, Int>,
    accent: Color,
    targetAvailable: Boolean,
    permanentTargetMins: Int? = null
) {
    var period by remember { mutableStateOf("Weekly") }
    var weekOffset by remember { mutableIntStateOf(0) }
    var selectedIndex by remember { mutableIntStateOf(LocalDate.now().dayOfWeek.value - 1) }
    val today = LocalDate.now()
    val days = when (period) {
        "Daily" -> listOf(today.plusDays(weekOffset.toLong()))
        "Monthly" -> {
            val month = YearMonth.from(today).plusMonths(weekOffset.toLong())
            (1..month.lengthOfMonth()).map { month.atDay(it) }
        }
        else -> {
            val monday = today.with(DayOfWeek.MONDAY).plusWeeks(weekOffset.toLong())
            (0..6).map { monday.plusDays(it.toLong()) }
        }
    }
    val values = days.map { date -> records.filter { parseDate(it.first) == date }.sumOf { it.second } }
    val goals = days.map { date -> targetRecords[date.toString()] ?: permanentTargetMins }
    val index = selectedIndex.coerceIn(0, (days.size - 1).coerceAtLeast(0))
    val actualSelected = values.getOrNull(index) ?: 0
    val goalSelected = goals.getOrNull(index)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Daily", "Weekly", "Monthly").forEach { item ->
                FilterChip(selected = period == item, onClick = { period = item; weekOffset = 0; selectedIndex = if (item == "Daily") 0 else if (item == "Weekly") today.dayOfWeek.value - 1 else 0 }, label = { Text(item) })
            }
        }
        if (period == "Daily") {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { weekOffset--; selectedIndex = 0 }) { Text("‹ Previous") }
                Text(days.first().format(DateTimeFormatter.ofPattern("dd MMM yyyy")), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = { if (weekOffset < 0) weekOffset++; selectedIndex = 0 }, enabled = weekOffset < 0) { Text("Next ›") }
            }
        }
        if (period == "Monthly") {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { weekOffset--; selectedIndex = 0 }) { Text("‹ Previous") }
                Text(YearMonth.from(days.first()).format(DateTimeFormatter.ofPattern("MMMM yyyy")), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = { if (weekOffset < 0) weekOffset++; selectedIndex = 0 }, enabled = weekOffset < 0) { Text("Next ›") }
            }
        }
        if (period == "Weekly") {
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp).pointerInput(weekOffset) {
                    var dragDistance = 0f
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, amount -> dragDistance += amount },
                        onDragEnd = {
                            if (dragDistance > 60f) {
                                weekOffset--
                                selectedIndex = 6
                            } else if (dragDistance < -60f && weekOffset < 0) {
                                weekOffset++
                                selectedIndex = 6
                            }
                            dragDistance = 0f
                        }
                    )
                },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { weekOffset--; selectedIndex = 6 }) { Text("‹ Previous") }
                Text(when (weekOffset) { 0 -> "This week"; -1 -> "Last week"; else -> if (weekOffset < 0) "${-weekOffset} weeks ago" else "${weekOffset} weeks ahead" }, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = { if (weekOffset < 0) weekOffset++; selectedIndex = 6 }, enabled = weekOffset < 0) { Text("Next ›") }
            }
        }
        Card(Modifier.fillMaxWidth().padding(top = 10.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text(if (title == "Personal Growth") "Study Time" else "Skill Development Time", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 10.dp, bottom = 8.dp)) {
                    Legend(TargetBlue, "Target")
                    Legend(ActualGreen, "Actual")
                }
                if (period == "Weekly") {
                    ChartPlot(
                    values, goals.map { it ?: 0 }, goals.any { it != null }, index,
                    onSelect = { selectedIndex = it },
                    onWeekSwipe = { direction ->
                        if (period == "Weekly" && (direction < 0 || weekOffset < 0)) {
                            weekOffset += direction
                            selectedIndex = 6
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(190.dp)
                )
                } else {
                    ChartPlot(
                    values, goals.map { it ?: 0 }, goals.any { it != null }, index,
                    onSelect = { selectedIndex = it },
                    onWeekSwipe = { direction ->
                        if (period == "Weekly" && (direction < 0 || weekOffset < 0)) {
                            weekOffset += direction
                            selectedIndex = 6
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(190.dp)
                )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    days.forEachIndexed { i, date ->
                        Text(if (period == "Weekly") date.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH) else date.dayOfMonth.toString(), color = if (i == index) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = if (i == index) FontWeight.Bold else FontWeight.Normal)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Selected day", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        Text(days.getOrNull(index)?.format(DateTimeFormatter.ofPattern("dd MMM yyyy")) ?: "—", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Actual", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        Text(formatMinutes(actualSelected), color = ActualGreen, fontWeight = FontWeight.Bold)
                    }
                    if (targetAvailable) Column(horizontalAlignment = Alignment.End) {
                        Text("Target", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        Text(goalSelected?.let { formatMinutes(it) } ?: "Not set", color = TargetBlue, fontWeight = FontWeight.Bold)
                    }
                }
                if (!targetAvailable) Text("Set daily targets for your skills to compare target time with actual learning time.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.padding(top = 12.dp))
                Text("Drag across the chart to select a day. Use the week controls to move between weeks.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.padding(top = 12.dp))
            }
        }
    }
}

@Composable
private fun ChartPlot(
    actual: List<Int>,
    target: List<Int>,
    showTarget: Boolean,
    selected: Int,
    onSelect: (Int) -> Unit,
    onWeekSwipe: (Int) -> Unit,
    modifier: Modifier
) {
    val maxValue = (actual + if (showTarget) target else emptyList()).maxOrNull()?.coerceAtLeast(60) ?: 60
    fun indexAt(x: Float, width: Float): Int =
        (x / width.coerceAtLeast(1f) * actual.size).toInt().coerceIn(0, actual.lastIndex.coerceAtLeast(0))
    Canvas(
        modifier
            .pointerInput(actual.size) {
                var totalX = 0f
                var totalY = 0f
                var lastX = 0f
                detectDragGestures(
                    onDragStart = { start ->
                        totalX = 0f
                        totalY = 0f
                        lastX = start.x
                    },
                    onDragEnd = {
                        if (kotlin.math.abs(totalX) > kotlin.math.abs(totalY) && kotlin.math.abs(totalX) > 70f) {
                            onWeekSwipe(if (totalX < 0f) 1 else -1)
                        } else {
                            onSelect(indexAt(lastX, size.width.toFloat()))
                        }
                    },
                    onDrag = { change, amount ->
                        totalX += amount.x
                        totalY += amount.y
                        lastX = change.position.x
                        change.consume()
                    }
                )
            }
            .pointerInput(actual.size) {
                detectTapGestures { tap -> onSelect(indexAt(tap.x, size.width.toFloat())) }
            }
    ) {
        val left = 8.dp.toPx()
        val right = size.width - 8.dp.toPx()
        val top = 12.dp.toPx()
        val bottom = size.height - 12.dp.toPx()
        repeat(4) { i ->
            val y = top + (bottom - top) * i / 3f
            drawLine(Color(0xFFE9EDF3), Offset(left, y), Offset(right, y), 1.dp.toPx())
        }
        fun point(i: Int, v: Int) = Offset(
            if (actual.size <= 1) (left + right) / 2 else left + (right - left) * i / (actual.size - 1),
            bottom - (bottom - top) * v.coerceAtLeast(0) / maxValue.toFloat()
        )
        fun drawSeries(data: List<Int>, color: Color) {
            if (data.isEmpty()) return
            val path = Path()
            data.forEachIndexed { i, value ->
                val p = point(i, value)
                if (i == 0) path.moveTo(p.x, p.y) else {
                    val previous = point(i - 1, data[i - 1])
                    val midX = (previous.x + p.x) / 2f
                    path.cubicTo(midX, previous.y, midX, p.y, p.x, p.y)
                }
            }
            drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
            data.forEachIndexed { i, value -> drawCircle(color, 4.dp.toPx(), point(i, value)) }
        }
        if (showTarget) drawSeries(target, TargetBlue)
        drawSeries(actual, ActualGreen)
        if (actual.isNotEmpty()) {
            val safeIndex = selected.coerceIn(0, actual.lastIndex)
            val marker = point(safeIndex, actual[safeIndex])
            drawLine(Color.Gray.copy(alpha = .7f), Offset(marker.x, top), Offset(marker.x, bottom), 1.dp.toPx())
            drawCircle(Color(0xFF4776D0), 5.dp.toPx(), marker)
        }
    }
}

@Composable
private fun Legend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(9.dp)) { drawCircle(color) }
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.padding(start = 5.dp))
    }
}

@Composable
private fun CompletionDetail(records: List<Pair<String, Boolean>>, totalPerDay: Int, accent: Color, activityNames: List<String>) {
    var period by remember { mutableStateOf("Weekly") }
    var offset by remember { mutableIntStateOf(0) }
    val today = LocalDate.now()
    val days = when (period) {
        "Daily" -> listOf(today.plusDays(offset.toLong()))
        "Monthly" -> {
            val month = YearMonth.from(today).plusMonths(offset.toLong())
            (1..month.lengthOfMonth()).map { month.atDay(it) }
        }
        else -> {
            val monday = today.with(DayOfWeek.MONDAY).plusWeeks(offset.toLong())
            (0..6).map { monday.plusDays(it.toLong()) }
        }
    }
    val completedByDate = records.groupBy({ it.first }, { it.second })
    val values = days.map { date -> completedByDate[date.toString()]?.count { it } ?: 0 }
    val dateLabel = when (period) {
        "Daily" -> days.first().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
        "Monthly" -> YearMonth.from(days.first()).format(DateTimeFormatter.ofPattern("MMMM yyyy"))
        else -> "${days.first().format(DateTimeFormatter.ofPattern("dd MMM"))} – ${days.last().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))}"
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Daily", "Weekly", "Monthly").forEach { item ->
                FilterChip(selected = period == item, onClick = { period = item; offset = 0 }, label = { Text(item) })
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { offset-- }) { Text("‹ Previous") }
            Text(dateLabel, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            TextButton(onClick = { if (offset < 0) offset++ }, enabled = offset < 0) { Text("Next ›") }
        }
        Text("Completed / Total", color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        Text("Daily activities completed", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(15.dp)) {
            Column(Modifier.padding(14.dp)) {
                Text(if (period == "Daily") "${values.firstOrNull() ?: 0} / $totalPerDay" else "Daily completion across this period", color = accent, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    Canvas(
                        Modifier
                            .width(maxOf(300.dp, (days.size * 18).dp))
                            .height(150.dp)
                    ) {
                    val count = values.size.coerceAtLeast(1)
                    val gap = 8.dp.toPx()
                    val barWidth = ((size.width - gap * (count + 1)) / count).coerceAtLeast(3.dp.toPx())
                    val baseline = size.height - 8.dp.toPx()
                    val maxHeight = size.height - 22.dp.toPx()
                    drawLine(Color(0xFFE5E8EF), Offset(0f, baseline), Offset(size.width, baseline), 1.dp.toPx())
                    values.forEachIndexed { index, value ->
                        val height = maxHeight * (value.toFloat() / totalPerDay.coerceAtLeast(1))
                        val left = gap + index * (barWidth + gap)
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(left, baseline - height),
                            size = Size(barWidth, height),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx())
                        )
                    }
                    }
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    days.forEach { date ->
                        Text(
                            if (period == "Weekly") date.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH) else date.dayOfMonth.toString(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }
        if (period != "Daily") {
            Text("Daily Records", color = MaterialTheme.colorScheme.onBackground, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
            days.forEachIndexed { index, date ->
                val completed = values[index]
                Card(Modifier.fillMaxWidth().padding(bottom = 8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(13.dp)) {
                    Column(Modifier.padding(13.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(date.format(DateTimeFormatter.ofPattern("EEE, dd MMM")), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                            Text("$completed / $totalPerDay", color = accent, fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(
                            progress = { (completed.toFloat() / totalPerDay.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            color = accent
                        )
                    }
                }
            }
        }
        Text("Activities: ${activityNames.joinToString(" • ")}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.padding(top = 12.dp))
    }
}

@Composable
private fun OverallDetail(
    studyRecords: List<StudyTimeEntity>,
    skillRecords: List<SkillTimeEntity>,
    targets: List<StudyTargetEntity>,
    skillTargets: List<SkillTimeTargetEntity>,
    skillRoutineEntries: List<SkillDailyEntryEntity>,
    spiritualRecords: List<SpiritualRecordEntity>,
    careRecords: List<SelfCareRecordEntity>,
    subjects: List<StudySubjectEntity>,
    routines: List<SkillRoutineEntity>,
    books: List<BookEntity>
) {
    var period by remember { mutableStateOf("Weekly") }
    val today = LocalDate.now()
    val start = when (period) {
        "Daily" -> today
        "Monthly" -> today.withDayOfMonth(1)
        else -> today.with(DayOfWeek.MONDAY)
    }
    val end = today
    fun inSelectedPeriod(date: String): Boolean {
        val parsed = parseDate(date) ?: return false
        return !parsed.isBefore(start) && !parsed.isAfter(end)
    }
    val study = studyRecords.filter { inSelectedPeriod(it.date) }.sumOf { it.hours * 60 + it.minutes }
    val skill = skillRecords.filter { inSelectedPeriod(it.date) }.sumOf { it.hours * 60 + it.minutes }
    val periodTargets = targets.filter { inSelectedPeriod(it.targetDate) }
    val targetMet = periodTargets.count { target ->
        val actual = studyRecords.firstOrNull { it.date == target.targetDate }
        actual != null && actual.hours * 60 + actual.minutes >= target.hours * 60 + target.minutes
    }
    val periodSkillTargets = skillTargets.filter { inSelectedPeriod(it.targetDate) }
    val skillTargetMet = periodSkillTargets.count { target ->
        skillRecords.filter { it.date == target.targetDate && it.skill == target.skill }
            .sumOf { it.hours * 60 + it.minutes } >= target.hours * 60 + target.minutes
    }
    val spiritualDone = spiritualRecords.count { inSelectedPeriod(it.date) && it.completed }
    val careDone = careRecords.count { inSelectedPeriod(it.date) && it.completed }
    val daysCount = (java.time.temporal.ChronoUnit.DAYS.between(start, end).toInt() + 1).coerceAtLeast(1)
    val spiritualTotal = daysCount * 8
    val careTotal = daysCount * 6
    val activeDays = (studyRecords.filter { inSelectedPeriod(it.date) }.map { it.date } +
        skillRecords.filter { inSelectedPeriod(it.date) }.map { it.date } +
        spiritualRecords.filter { inSelectedPeriod(it.date) }.map { it.date } +
        careRecords.filter { inSelectedPeriod(it.date) }.map { it.date }).distinct().size

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Daily", "Weekly", "Monthly").forEach { item ->
                FilterChip(selected = period == item, onClick = { period = item }, label = { Text(item) })
            }
        }
        Text(
            when (period) {
                "Daily" -> today.format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
                "Monthly" -> today.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
                else -> "This week · ${start.format(DateTimeFormatter.ofPattern("dd MMM"))} – ${end.format(DateTimeFormatter.ofPattern("dd MMM"))}"
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 6.dp)
        )
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("Study Time", formatMinutes(study), Modifier.weight(1f))
            Metric("Skill Time", formatMinutes(skill), Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("Active Days", "$activeDays / $daysCount", Modifier.weight(1f))
            Metric("Study Targets", "$targetMet / ${periodTargets.size}", Modifier.weight(1f))
        }
        Text("Growth Reports", color = MaterialTheme.colorScheme.onBackground, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
        Report("Personal Growth", "Study time: ${formatMinutes(study)}", "Study targets: $targetMet / ${periodTargets.size}", ratio(targetMet, periodTargets.size), "Subject checklist: ${subjects.count { it.completed }} / ${subjects.size}")
        val skillTargetMinutes = periodSkillTargets.sumOf { it.hours * 60 + it.minutes }
    val skillAchievement = if (skillTargetMinutes > 0) skill.toFloat() / skillTargetMinutes else ratio(routines.count { it.completed }, routines.size)
    Report("Intellectual Growth", "Skill time: ${formatMinutes(skill)}", "Skill targets met: $skillTargetMet / ${periodSkillTargets.size} · ${if (skillTargetMinutes > 0) (skillAchievement * 100).toInt() else (skillAchievement * 100).toInt()}% of target", skillAchievement.coerceIn(0f, 1f), "Routines completed: ${routines.count { it.completed }} / ${routines.size} · Books completed: ${books.count { it.completed }} / ${books.size}")
        Report("Spiritual Growth", "Completed: $spiritualDone / $spiritualTotal", "Saved activity records", ratio(spiritualDone, spiritualTotal), "Prayers, Tahajjud, Quran and Hadith")
        Report("Self-Care", "Completed: $careDone / $careTotal", "Saved habit records", ratio(careDone, careTotal), "Sleep, water, hygiene, exercise and self-control")
    }
}

@Composable
private fun Metric(title: String, value: String, modifier: Modifier) {
    Card(modifier.padding(vertical = 5.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            Text(value, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(top = 5.dp))
        }
    }
}

@Composable
private fun Report(title: String, primary: String, secondary: String, progress: Float, note: String) {
    Card(Modifier.fillMaxWidth().padding(bottom = 10.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(15.dp)) {
        Column(Modifier.padding(15.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onBackground, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(primary, color = MaterialTheme.colorScheme.onBackground, fontSize = 12.sp, modifier = Modifier.padding(top = 7.dp))
            Text(secondary, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp))
            LinearProgressIndicator(progress = progress.coerceIn(0f, 1f), modifier = Modifier.fillMaxWidth().padding(top = 9.dp), color = TargetBlue)
            Text(note, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.padding(top = 7.dp))
        }
    }
}

@Composable
private fun SuggestionsDetail(
    studyRecords: List<StudyTimeEntity>,
    studyTargets: List<StudyTargetEntity>,
    studyRoutineEntries: List<StudyDailyEntryEntity>,
    skillRecords: List<SkillTimeEntity>,
    skillTargets: List<SkillTimeTargetEntity>,
    skillRoutineEntries: List<SkillDailyEntryEntity>,
    spiritualRecords: List<SpiritualRecordEntity>,
    selfCareRecords: List<SelfCareRecordEntity>,
    bookRecords: List<BookReadingEntryEntity>
) {
    val suggestions = mutableListOf<Pair<String, List<String>>>()

    val studyIssues = studyTargets.filter { it.targetDate < LocalDate.now().toString() }.mapNotNull { target ->
        val actual = studyRecords.filter { it.date == target.targetDate }.sumOf { it.hours * 60 + it.minutes }
        val targetMinutes = target.hours * 60 + target.minutes
        if (actual < targetMinutes) "Study Time — ${target.targetDate}: Target ${formatMinutes(targetMinutes)}, Actual ${formatMinutes(actual)}; ঘাটতি ${formatMinutes(targetMinutes - actual)}। পরের দিন এই ঘাটতি পুষিয়ে নিতে ছোট সেশনে পড়ুন।" else null
    }
    val routineStudyIssues = studyRoutineEntries.filter { !it.completed && it.date < LocalDate.now().toString() }
        .map { "Study Routine — " + it.subject + " (" + it.date + "): কাজটি সম্পন্ন হয়নি। পরের দিন এই বিষয়টি ছোট একটি নির্দিষ্ট অধ্যায়ে ভাগ করে শুরু করুন।" }
    val personalMessages = when {
        studyIssues.isNotEmpty() || routineStudyIssues.isNotEmpty() -> studyIssues + routineStudyIssues
        studyTargets.isNotEmpty() -> listOf("গত ৭ দিনের নির্ধারিত Study Time Target পূরণ হয়েছে। এই ধারাবাহিকতা বজায় রাখুন।")
        studyRecords.isNotEmpty() -> listOf("Study Time রেকর্ড আছে, কিন্তু Target সেট করা নেই। প্রতিদিনের জন্য বাস্তবসম্মত লক্ষ্য নির্ধারণ করুন।")
        else -> emptyList()
    }
    if (personalMessages.isNotEmpty()) suggestions += "Personal Growth" to personalMessages

    val skillIssues = skillTargets.filter { it.targetDate < LocalDate.now().toString() }.mapNotNull { target ->
        val actual = skillRecords.filter { it.date == target.targetDate && it.skill == target.skill }.sumOf { it.hours * 60 + it.minutes }
        val targetMinutes = target.hours * 60 + target.minutes
        if (actual < targetMinutes) "${target.skill} — ${target.targetDate}: Target ${formatMinutes(targetMinutes)}, Actual ${formatMinutes(actual)}; ঘাটতি ${formatMinutes(targetMinutes - actual)}। এই Skill-এর জন্য আলাদা অনুশীলনের সময় রাখুন।" else null
    }
    val bookIssues = bookRecords.filter { it.date < LocalDate.now().toString() && it.targetPages > 0 && it.actualPages < it.targetPages }
        .map { "${it.bookTitle} — ${it.date}: Target ${it.targetPages} পৃষ্ঠা, Actual ${it.actualPages} পৃষ্ঠা; ঘাটতি ${it.targetPages - it.actualPages} পৃষ্ঠা। পরের দিনে নির্দিষ্ট কয়েক পৃষ্ঠা পড়ার পরিকল্পনা করুন।" }
    val bookNoTarget = bookRecords.filter { it.date < LocalDate.now().toString() && it.targetPages == 0 && it.actualPages > 0 }
        .map { "${it.bookTitle} — ${it.date}: ${it.actualPages} পৃষ্ঠা পড়েছেন, কিন্তু Target সেট করা ছিল না। পরের দিনের জন্য একটি বাস্তবসম্মত পৃষ্ঠা-লক্ষ্য নির্ধারণ করুন।" }
    val routineSkillIssues = skillRoutineEntries.filter { !it.completed && it.date < LocalDate.now().toString() }
        .map { "Skill Development Routine — " + it.skill + " (" + it.date + "): অনুশীলন সম্পন্ন হয়নি। পরের দিন অন্তত ১৫–২০ মিনিট হাতে-কলমে অনুশীলন করুন।" }
    val intellectualMessages = skillIssues + bookIssues + bookNoTarget + routineSkillIssues
    val intellectualSummary = when {
        intellectualMessages.isNotEmpty() -> intellectualMessages
        skillTargets.isNotEmpty() || bookRecords.isNotEmpty() -> listOf("গত ৭ দিনের Skill ও Reading target পূরণ হয়েছে। নিয়মিত অনুশীলন ও পড়া চালিয়ে যান।")
        skillRecords.isNotEmpty() -> listOf("Skill শেখার সময় রেকর্ড আছে, কিন্তু Target নেই। প্রতিটি Skill-এর জন্য দৈনিক সময় নির্ধারণ করুন।")
        else -> emptyList()
    }
    if (intellectualSummary.isNotEmpty()) suggestions += "Intellectual Growth" to intellectualSummary

    val spiritualIssues = spiritualRecords.filter { !it.completed && it.date < LocalDate.now().toString() }
        .map { "${it.activity} — ${it.date}: সম্পন্ন হিসেবে চিহ্নিত হয়নি। পরের দিন এই ইবাদতের জন্য নির্দিষ্ট সময় ও স্মরণ করিয়ে দেওয়ার ব্যবস্থা রাখুন।" }
    if (spiritualIssues.isNotEmpty()) suggestions += "Spiritual Growth" to spiritualIssues

    val careIssues = selfCareRecords.filter { !it.completed && it.date < LocalDate.now().toString() }
        .map { "${it.activity} — ${it.date}: সম্পন্ন হয়নি। পরের দিন কাজটি সহজ করতে আগে থেকেই প্রয়োজনীয় প্রস্তুতি রাখুন।" }
    if (careIssues.isNotEmpty()) suggestions += "Self-Care" to careIssues

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
        Text("Suggestions based on your recent activity", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(bottom = 12.dp))
        if (suggestions.isEmpty()) {
            Text("গত ৭ দিনের কোনো অসম্পূর্ণ লক্ষ্য বা কার্যক্রমের রেকর্ড পাওয়া যায়নি। রেকর্ড যোগ হলে এখানে নির্দিষ্ট সাজেশন দেখানো হবে।", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        suggestions.forEach { (title, messages) ->
            Card(Modifier.fillMaxWidth().padding(bottom = 10.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(15.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text(title, color = SuggestionsInk, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    messages.forEach { message ->
                        Text("• $message", color = MaterialTheme.colorScheme.onBackground, fontSize = 13.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 7.dp))
                    }
                }
            }
        }
    }
}
@Composable
private fun HistoryDetail(rows: List<ActivityRow>) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    var showYearPicker by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf(LocalDate.now().toString()) }
    if (showYearPicker) {
        val years = (1900..2100).toList()
        val yearListState = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = (month.year - 1900).coerceIn(0, 200))
        AlertDialog(
            onDismissRequest = { showYearPicker = false },
            title = { Text("Select Year", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(state = yearListState, modifier = Modifier.fillMaxWidth().height(280.dp)) {
                    items(years) { year ->
                        Text(
                            text = year.toString(),
                            color = if (year == month.year) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (year == month.year) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.fillMaxWidth().clickable {
                                month = month.withYear(year)
                                showYearPicker = false
                            }.padding(vertical = 12.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showYearPicker = false }) { Text("Close", color = MaterialTheme.colorScheme.onBackground) }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface
        )
    }
    val recordedDates = rows.map { it.date }.toSet()
    val firstOffset = month.atDay(1).dayOfWeek.value - 1
    val selectedRows = rows.filter { it.date == selectedDate }
    val planRows = selectedRows.filter { it.isPlan }
    val completedRows = selectedRows.filter { it.done && !it.isPlan }
    val missedRows = selectedRows.filter { !it.done && !it.isPlan }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
        Text("Calendar view — select a date to see its records.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(bottom = 10.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(15.dp)) {
            Column(Modifier.padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { month = month.minusMonths(1) }) { Text("‹") }
                    TextButton(onClick = { showYearPicker = true }) {
                        Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy")), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { month = month.plusMonths(1) }) { Text("›") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { Text(it, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp) }
                }
                repeat(6) { week ->
                    Row(Modifier.fillMaxWidth()) {
                        repeat(7) { day ->
                            val number = week * 7 + day - firstOffset + 1
                            if (number in 1..month.lengthOfMonth()) {
                                val date = month.atDay(number).toString()
                                val selected = date == selectedDate
                                val hasRecords = date in recordedDates
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, RoundedCornerShape(9.dp))
                                        .clickable { selectedDate = date },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(number.toString(), color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, fontSize = 12.sp)
                                        if (hasRecords) Box(Modifier.padding(top = 2.dp).size(4.dp).background(Color(0xFF27966A), RoundedCornerShape(50)))
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f).aspectRatio(1f))
                            }
                        }
                    }
                }
            }
        }
        Text("Selected date: $selectedDate", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
        Text("Saved Targets", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        if (planRows.isEmpty()) Text("No targets saved for this date.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp))
        planRows.forEach { row -> HistoryRecordCard(row) }
        Text("Completed Activities", color = Color(0xFF27966A), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        if (completedRows.isEmpty()) Text("No completed activities recorded for this date.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp))
        completedRows.forEach { row -> HistoryRecordCard(row) }
        Text("Missed Activities", color = Color(0xFFB26A20), fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(top = 12.dp))
        if (missedRows.isEmpty()) Text("No missed activities recorded for this date.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp))
        missedRows.forEach { row -> HistoryRecordCard(row) }
    }
}

@Composable
private fun HistoryRecordCard(row: ActivityRow) {
    Card(Modifier.fillMaxWidth().padding(top = 6.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(row.group, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(row.label, color = MaterialTheme.colorScheme.onBackground, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(14.dp)) {
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
    }
}

private fun inRange(value: String, from: LocalDate, to: LocalDate): Boolean {
    val date = parseDate(value) ?: return false
    return !date.isBefore(from) && !date.isAfter(to)
}

private fun parseDate(value: String): LocalDate? = try { LocalDate.parse(value) } catch (_: DateTimeParseException) { null }
private fun ratio(done: Int, total: Int): Float = if (total <= 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)
private fun formatMinutes(total: Int): String {
    val h = total / 60
    val m = total % 60
    return if (h == 0) "${m}m" else "${h}h ${m}m"
}


@Composable
private fun CrescentStarIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        // Open crescent outline, with a distinct four-point sparkle at the upper right.
        val crescent = Path().apply {
            moveTo(size.width * .66f, size.height * .10f)
            cubicTo(size.width * .30f, size.height * .10f, size.width * .10f, size.height * .38f, size.width * .18f, size.height * .65f)
            cubicTo(size.width * .26f, size.height * .91f, size.width * .57f, size.height * .98f, size.width * .78f, size.height * .81f)
            cubicTo(size.width * .49f, size.height * .88f, size.width * .27f, size.height * .67f, size.width * .29f, size.height * .43f)
            cubicTo(size.width * .31f, size.height * .24f, size.width * .45f, size.height * .13f, size.width * .66f, size.height * .10f)
        }
        drawPath(crescent, color, style = Stroke(width = size.width * .085f, cap = StrokeCap.Round))
        val sparkle = Path().apply {
            moveTo(size.width * .83f, size.height * .06f)
            lineTo(size.width * .87f, size.height * .17f)
            lineTo(size.width * .98f, size.height * .21f)
            lineTo(size.width * .87f, size.height * .25f)
            lineTo(size.width * .83f, size.height * .36f)
            lineTo(size.width * .79f, size.height * .25f)
            lineTo(size.width * .68f, size.height * .21f)
            lineTo(size.width * .79f, size.height * .17f)
            close()
        }
        drawPath(sparkle, color)
    }
}@Composable
private fun HeartPulseIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val heart = Path().apply {
            moveTo(size.width * .50f, size.height * .88f)
            cubicTo(size.width * .39f, size.height * .76f, size.width * .12f, size.height * .55f, size.width * .12f, size.height * .34f)
            cubicTo(size.width * .12f, size.height * .12f, size.width * .39f, size.height * .08f, size.width * .50f, size.height * .28f)
            cubicTo(size.width * .61f, size.height * .08f, size.width * .88f, size.height * .12f, size.width * .88f, size.height * .34f)
            cubicTo(size.width * .88f, size.height * .55f, size.width * .61f, size.height * .76f, size.width * .50f, size.height * .88f)
        }
        drawPath(heart, color, style = Stroke(width = size.width * .085f, cap = StrokeCap.Round))
        val pulse = Path().apply {
            moveTo(size.width * .20f, size.height * .51f)
            lineTo(size.width * .38f, size.height * .51f)
            lineTo(size.width * .46f, size.height * .38f)
            lineTo(size.width * .55f, size.height * .63f)
            lineTo(size.width * .64f, size.height * .45f)
            lineTo(size.width * .79f, size.height * .45f)
        }
        drawPath(pulse, color, style = Stroke(width = size.width * .075f, cap = StrokeCap.Round))
    }
}


@Composable
private fun BrainOutlineIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val brain = Path().apply {
            moveTo(size.width * .49f, size.height * .16f)
            cubicTo(size.width * .42f, size.height * .02f, size.width * .20f, size.height * .08f, size.width * .19f, size.height * .27f)
            cubicTo(size.width * .05f, size.height * .31f, size.width * .07f, size.height * .53f, size.width * .19f, size.height * .58f)
            cubicTo(size.width * .15f, size.height * .77f, size.width * .34f, size.height * .90f, size.width * .49f, size.height * .82f)
            cubicTo(size.width * .64f, size.height * .90f, size.width * .84f, size.height * .77f, size.width * .81f, size.height * .58f)
            cubicTo(size.width * .94f, size.height * .51f, size.width * .94f, size.height * .31f, size.width * .81f, size.height * .27f)
            cubicTo(size.width * .79f, size.height * .08f, size.width * .57f, size.height * .02f, size.width * .51f, size.height * .16f)
            close()
        }
        drawPath(brain, color, style = Stroke(width = size.width * .085f, cap = StrokeCap.Round))
        val folds = Path().apply {
            moveTo(size.width * .50f, size.height * .16f)
            lineTo(size.width * .50f, size.height * .83f)
            moveTo(size.width * .28f, size.height * .29f)
            cubicTo(size.width * .39f, size.height * .25f, size.width * .43f, size.height * .36f, size.width * .42f, size.height * .46f)
            cubicTo(size.width * .40f, size.height * .57f, size.width * .31f, size.height * .59f, size.width * .25f, size.height * .55f)
            moveTo(size.width * .27f, size.height * .67f)
            cubicTo(size.width * .37f, size.height * .65f, size.width * .43f, size.height * .70f, size.width * .43f, size.height * .79f)
            moveTo(size.width * .72f, size.height * .29f)
            cubicTo(size.width * .61f, size.height * .25f, size.width * .57f, size.height * .36f, size.width * .58f, size.height * .46f)
            cubicTo(size.width * .60f, size.height * .57f, size.width * .69f, size.height * .59f, size.width * .75f, size.height * .55f)
            moveTo(size.width * .73f, size.height * .67f)
            cubicTo(size.width * .63f, size.height * .65f, size.width * .57f, size.height * .70f, size.width * .57f, size.height * .79f)
        }
        drawPath(folds, color, style = Stroke(width = size.width * .07f, cap = StrokeCap.Round))
    }
}
