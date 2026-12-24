package com.revise.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.revise.app.data.local.dao.*
import java.time.LocalDate
import java.time.LocalTime

private val Navy = Color(0xFF101A35)
private val Gold = Color(0xFFD6B45C)
private val Page = Color(0xFFF7F8FC)
private val PersonalBg = Color(0xFFFFF1DC)
private val PersonalInk = Color(0xFFA66B19)
private val IntellectualBg = Color(0xFFE4F5EA)
private val IntellectualInk = Color(0xFF26734B)
private val SpiritualBg = Color(0xFFF1E8FA)
private val SpiritualInk = Color(0xFF7950A5)
private val SelfCareBg = Color(0xFFE0F3F4)
private val SelfCareInk = Color(0xFF24777A)

@Composable
fun HomeScreen(
    studyTimeDao: StudyTimeDao,
    studyTargetDao: StudyTargetDao,
    intellectualDao: IntellectualDao,
    spiritualDao: SpiritualDao,
    selfCareDao: SelfCareDao,
    onPersonalGrowthClick: () -> Unit,
    onIntellectualGrowthClick: () -> Unit,
    onSpiritualGrowthClick: () -> Unit,
    onSelfCareClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    val context = LocalContext.current
    val today = LocalDate.now().toString()
    val studyRecords by studyTimeDao.getAllStudyRecords().collectAsState(initial = emptyList())
    val studyTargets by studyTargetDao.getAllTargets().collectAsState(initial = emptyList())
    val skillTimes by intellectualDao.getSkillTimeRecords().collectAsState(initial = emptyList())
    val skillTargets by intellectualDao.getSkillTimeTargets().collectAsState(initial = emptyList())
    val spiritualRecords by spiritualDao.getAllRecords().collectAsState(initial = emptyList())
    val selfCareRecords by selfCareDao.getAllRecords().collectAsState(initial = emptyList())
    val motivation = remember(context) { MotivationLibrary.next(context) }

    val todayStudy = studyRecords.firstOrNull { it.date == today }
    val todayStudyMinutes = todayStudy?.let { it.hours * 60 + it.minutes } ?: 0
    val todayStudyTarget = studyTargets.firstOrNull { it.targetDate == today }?.let { it.hours * 60 + it.minutes } ?: 0
    val todaySkillMinutes = skillTimes.filter { it.date == today }.sumOf { it.hours * 60 + it.minutes }
    val todaySkillTarget = skillTargets.filter { it.targetDate == today }.sumOf { it.hours * 60 + it.minutes }
    val spiritualCompleted = spiritualRecords.count { it.date == today && it.completed }.coerceAtMost(8)
    val selfCareCompleted = selfCareRecords.count { it.date == today && it.completed }.coerceAtMost(6)
    val todaySkillTargets = skillTargets.filter { it.targetDate == today }
    val skillCompleted = todaySkillTargets.count { target ->
        skillTimes.any { it.date == today && it.skill == target.skill && (it.hours > 0 || it.minutes > 0) }
    }
    val studyCompleted = if (todayStudyMinutes > 0) 1 else 0
    val completedToday = spiritualCompleted + selfCareCompleted + skillCompleted + studyCompleted
    val totalToday = 15 + todaySkillTargets.size
    val remainingToday = (totalToday - completedToday).coerceAtLeast(0)

    val personalProgress = when {
        todayStudyTarget > 0 -> todayStudyMinutes.toFloat() / todayStudyTarget
        todayStudyMinutes > 0 -> 1f
        else -> 0f
    }
    val intellectualProgress = if (todaySkillTarget > 0) todaySkillMinutes.toFloat() / todaySkillTarget else 0f
    val spiritualProgress = spiritualCompleted / 8f
    val selfCareProgress = selfCareCompleted / 6f
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Good Morning!"
        in 12..16 -> "Good Afternoon!"
        in 17..20 -> "Good Evening!"
        else -> "Good Night!"
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(greeting, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Text("Welcome back to REVISE", fontSize = 14.sp, color = Color(0xFF778096), modifier = Modifier.padding(top = 3.dp))
            }
            Icon(Icons.Outlined.AccountCircle, contentDescription = "Profile", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.clickable(onClick = onProfileClick).padding(8.dp).size(28.dp))
        }

        Spacer(Modifier.height(18.dp))
        DailyMotivationCard(motivation)

        Text("Today's Activity Summary", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryCard("✓", "Completed", completedToday, Color(0xFFE7F4EC), IntellectualInk, Modifier.weight(1f))
            SummaryCard("◌", "Remaining", remainingToday, Color(0xFFFFF1DC), PersonalInk, Modifier.weight(1f))
        }

        Text("Overall Growth Overview", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 20.dp, bottom = 10.dp))
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                GrowthOverviewRow("Personal Growth", personalProgress, PersonalInk)
                GrowthOverviewRow("Intellectual Growth", intellectualProgress, IntellectualInk)
                GrowthOverviewRow("Spiritual Growth", spiritualProgress, SpiritualInk)
                GrowthOverviewRow("Self-Care", selfCareProgress, SelfCareInk)
            }
        }

        Text("Quick Access", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 20.dp, bottom = 10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickAccessCard("Personal Growth", Icons.Outlined.Psychology, PersonalBg, PersonalInk, onPersonalGrowthClick, true, Modifier.weight(1f))
            QuickAccessCard("Intellectual Growth", Icons.Outlined.Psychology, IntellectualBg, IntellectualInk, onIntellectualGrowthClick, false, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickAccessCard("Spiritual Growth", Icons.Filled.Nightlight, SpiritualBg, SpiritualInk, onSpiritualGrowthClick, false, Modifier.weight(1f))
            QuickAccessCard("Self-Care", Icons.Filled.Favorite, SelfCareBg, SelfCareInk, onSelfCareClick, false, Modifier.weight(1f))
        }

        Spacer(Modifier.height(22.dp))
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Image(
                painter = painterResource(id = com.revise.app.R.mipmap.ic_launcher),
                contentDescription = "REVISE logo",
                modifier = Modifier.size(42.dp)
            )
            Text(
                text = "REVISE",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 18.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.sp
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun DailyMotivationCard(item: DailyMotivationItem) {
    Card(Modifier.fillMaxWidth().padding(bottom = 18.dp), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Color(0xFFF5D98A).copy(alpha = .55f)), colors = CardDefaults.cardColors(containerColor = Color(0xFF263B50))) {
        Column(Modifier.padding(18.dp)) {
            Text("DAILY MOTIVATION", color = Color(0xFFF5D98A), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(9.dp))
            Text(item.message, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 23.sp)
            if (item.reference.isNotBlank()) {
                Spacer(Modifier.height(7.dp))
                Text(item.reference, color = Color(0xFFF5D98A), fontSize = 12.sp)
            } else {
                Spacer(Modifier.height(5.dp))
                Text(item.category, color = Color(0xFFF5D98A), fontSize = 10.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun SummaryCard(symbol: String, label: String, value: Int, background: Color, ink: Color, modifier: Modifier) {
    Card(modifier, shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = background)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(symbol, color = ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(9.dp))
            Column {
                Text(label, color = ink, fontSize = 12.sp)
                Text(value.toString(), color = ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GrowthOverviewRow(label: String, progress: Float, accent: Color) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = MaterialTheme.colorScheme.onBackground, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("${(progress * 100).toInt()}%", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(7.dp), color = accent, trackColor = accent.copy(alpha = .13f))
    }
}

@Composable
private fun QuickAccessCard(
    title: String,
    icon: ImageVector,
    background: Color,
    accent: Color,
    onClick: () -> Unit,
    usePersonalGrowthBars: Boolean,
    modifier: Modifier
) {
    Card(modifier.padding(bottom = 12.dp).heightIn(min = 112.dp).clickable(onClick = onClick), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = background)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            if (usePersonalGrowthBars) ThreeBarsIcon(accent, Modifier.size(30.dp))
            else if (title == "Spiritual Growth") CrescentStarIcon(accent, Modifier.size(30.dp))
            else if (title == "Self-Care") HeartPulseIcon(accent, Modifier.size(30.dp))
            else if (title == "Intellectual Growth") BrainOutlineIcon(accent, Modifier.size(30.dp))
            else Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(30.dp))
            Spacer(Modifier.height(12.dp))
            Text(title, color = accent, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun ThreeBarsIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val width = size.width * .19f
        val gap = size.width * .13f
        val heights = listOf(.42f, .68f, .94f)
        heights.forEachIndexed { index, height ->
            val left = index * (width + gap)
            drawRoundRect(color, Offset(left, size.height * (1f - height)), Size(width, size.height * height), CornerRadius(width / 3f))
        }
    }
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
