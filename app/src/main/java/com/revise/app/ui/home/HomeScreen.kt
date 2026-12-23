package com.revise.app.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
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

private data class MotivationItem(val category: String, val message: String, val reference: String = "")

private val dailyMotivations = listOf(
    MotivationItem("ENGLISH QUOTE", "Great things are built through small, consistent steps."),
    MotivationItem("BENGALI QUOTE", "প্রতিদিনের ছোট ছোট চেষ্টা একদিন বড় পরিবর্তন আনে।"),
    MotivationItem("QURANIC VERSE", "নিশ্চয়ই কষ্টের সাথে স্বস্তি রয়েছে।", "Quran 94:5–6"),
    MotivationItem("MOTIVATIONAL TIP", "Choose one important task today and finish it before moving to the next.")
)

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
    val today = LocalDate.now().toString()
    val studyRecords by studyTimeDao.getAllStudyRecords().collectAsState(initial = emptyList())
    val studyTargets by studyTargetDao.getAllTargets().collectAsState(initial = emptyList())
    val skillTimes by intellectualDao.getSkillTimeRecords().collectAsState(initial = emptyList())
    val skillTargets by intellectualDao.getPermanentSkillTargets().collectAsState(initial = emptyList())
    val spiritualRecords by spiritualDao.getAllRecords().collectAsState(initial = emptyList())
    val selfCareRecords by selfCareDao.getAllRecords().collectAsState(initial = emptyList())
    val motivation = remember { dailyMotivations.random() }

    val todayStudy = studyRecords.firstOrNull { it.date == today }
    val todayStudyMinutes = todayStudy?.let { it.hours * 60 + it.minutes } ?: 0
    val todayStudyTarget = studyTargets.firstOrNull { it.targetDate == today }?.let { it.hours * 60 + it.minutes } ?: 0
    val todaySkillMinutes = skillTimes.filter { it.date == today }.sumOf { it.hours * 60 + it.minutes }
    val permanentSkillTarget = skillTargets.sumOf { it.hours * 60 + it.minutes }
    val spiritualCompleted = spiritualRecords.count { it.date == today && it.completed }.coerceAtMost(9)
    val selfCareCompleted = selfCareRecords.count { it.date == today && it.completed }.coerceAtMost(6)
    val skillCompleted = skillTargets.count { target ->
        skillTimes.any { it.date == today && it.skill == target.skill && (it.hours > 0 || it.minutes > 0) }
    }
    val studyCompleted = if (todayStudyMinutes > 0) 1 else 0
    val completedToday = spiritualCompleted + selfCareCompleted + skillCompleted + studyCompleted
    val totalToday = 16 + skillTargets.size
    val remainingToday = (totalToday - completedToday).coerceAtLeast(0)

    val personalProgress = when {
        todayStudyTarget > 0 -> (todayStudyMinutes.toFloat() / todayStudyTarget).coerceIn(0f, 1f)
        todayStudyMinutes > 0 -> 1f
        else -> 0f
    }
    val intellectualProgress = if (permanentSkillTarget > 0) (todaySkillMinutes.toFloat() / permanentSkillTarget).coerceIn(0f, 1f) else 0f
    val spiritualProgress = spiritualCompleted / 9f
    val selfCareProgress = selfCareCompleted / 6f
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Good Morning!"
        in 12..16 -> "Good Afternoon!"
        in 17..20 -> "Good Evening!"
        else -> "Good Night!"
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Page).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(greeting, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Navy)
                Text("Welcome back to REVISE", fontSize = 14.sp, color = Color(0xFF778096), modifier = Modifier.padding(top = 3.dp))
            }
            Text("👤", fontSize = 23.sp, modifier = Modifier.clickable(onClick = onProfileClick).padding(8.dp))
        }

        Spacer(Modifier.height(18.dp))
        DailyMotivationCard(motivation)

        Text("Today's Activity Summary", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryCard("✓", "Completed", completedToday, Color(0xFFE7F4EC), IntellectualInk, Modifier.weight(1f))
            SummaryCard("◌", "Remaining", remainingToday, Color(0xFFFFF1DC), PersonalInk, Modifier.weight(1f))
        }

        Text("Overall Growth Overview", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy, modifier = Modifier.padding(top = 20.dp, bottom = 10.dp))
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                GrowthOverviewRow("Personal Growth", personalProgress, PersonalInk)
                GrowthOverviewRow("Intellectual Growth", intellectualProgress, IntellectualInk)
                GrowthOverviewRow("Spiritual Growth", spiritualProgress, SpiritualInk)
                GrowthOverviewRow("Self-Care", selfCareProgress, SelfCareInk)
            }
        }

        Text("Quick Access", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy, modifier = Modifier.padding(top = 20.dp, bottom = 10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickAccessCard("Personal Growth", Icons.Outlined.Psychology, PersonalBg, PersonalInk, onPersonalGrowthClick, true, Modifier.weight(1f))
            QuickAccessCard("Intellectual Growth", Icons.Outlined.Psychology, IntellectualBg, IntellectualInk, onIntellectualGrowthClick, false, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickAccessCard("Spiritual Growth", Icons.Outlined.FavoriteBorder, SpiritualBg, SpiritualInk, onSpiritualGrowthClick, false, Modifier.weight(1f))
            QuickAccessCard("Self-Care", Icons.Outlined.AutoAwesome, SelfCareBg, SelfCareInk, onSelfCareClick, false, Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun DailyMotivationCard(item: MotivationItem) {
    Card(Modifier.fillMaxWidth().padding(bottom = 18.dp), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Navy)) {
        Column(Modifier.padding(18.dp)) {
            Text("DAILY MOTIVATION", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(9.dp))
            Text(item.message, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 23.sp)
            if (item.reference.isNotBlank()) {
                Spacer(Modifier.height(7.dp))
                Text(item.reference, color = Gold, fontSize = 12.sp)
            } else {
                Spacer(Modifier.height(5.dp))
                Text(item.category, color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Medium)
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
            Text(label, color = Navy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("${(progress * 100).toInt()}%", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(7.dp), color = accent, trackColor = accent.copy(alpha = .13f))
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
