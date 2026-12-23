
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
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private val Navy = Color(0xFF101A35)
private val Gold = Color(0xFFD6B45C)
private val LightBackground = Color(0xFFF7F8FC)
private val IconBlue = Color(0xFF416A9F)
private val TileBackground = Color(0xFFF0F4FC)

private data class MotivationItem(
    val category: String,
    val message: String,
    val reference: String = ""
)

private val dailyMotivations = listOf(
    MotivationItem("ENGLISH QUOTE", "Great things are built through small, consistent steps."),
    MotivationItem("BENGALI QUOTE", "প্রতিদিনের ছোট ছোট চেষ্টা একদিন বড় পরিবর্তন আনে।"),
    MotivationItem("QURANIC VERSE", "নিশ্চয়ই কষ্টের সাথে স্বস্তি রয়েছে।", "Quran 94:5–6"),
    MotivationItem("MOTIVATIONAL TIP", "Choose one important task today and finish it before moving to the next.")
)

@Composable
fun HomeScreen(
    onPersonalGrowthClick: () -> Unit,
    onIntellectualGrowthClick: () -> Unit,
    onSpiritualGrowthClick: () -> Unit,
    onSelfCareClick: () -> Unit,
    onOverallProgressClick: () -> Unit
) {
    val today = LocalDate.now()
    val motivation = remember { dailyMotivations.random() }
    val yearStart = today.withDayOfYear(1)
    val nextYearStart = yearStart.plusYears(1)

    val totalDays = ChronoUnit.DAYS.between(yearStart, nextYearStart).toInt()
    val elapsedDays = today.dayOfYear
    val remainingDays = totalDays - elapsedDays
    val progress = elapsedDays.toFloat() / totalDays

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            "Welcome to REVISE",
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        Text(
            "Revise Yourself. Redefine Your Future.",
            color = Gold,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(24.dp))

        DailyMotivationCard(motivation)

        YearProgressCard(
            today.year, elapsedDays, remainingDays, totalDays, progress
        )

        Text(
            "Today's Activity",
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = Navy,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GrowthGridCard(
                title = "Personal Growth",
                description = "Study Routine • Study Time • Study Time Target",
                icon = Icons.Outlined.TrendingUp,
                onClick = onPersonalGrowthClick,
                modifier = Modifier.weight(1f),
                usePersonalGrowthBars = true
            )
            GrowthGridCard(
                title = "Intellectual Growth",
                description = "Skill Learning • Skill Development • Reading Books",
                icon = Icons.Outlined.Psychology,
                onClick = onIntellectualGrowthClick,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GrowthGridCard(
                title = "Spiritual Growth",
                description = "Daily Prayers • Quran • Hadith",
                icon = Icons.Outlined.FavoriteBorder,
                onClick = onSpiritualGrowthClick,
                modifier = Modifier.weight(1f)
            )
            GrowthGridCard(
                title = "Self-Care",
                description = "Sleep • Water • Exercise • Self-Control",
                icon = Icons.Outlined.AutoAwesome,
                onClick = onSelfCareClick,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(14.dp))

        DashboardCard("Overall Progress", "Track your personal growth journey.", onOverallProgressClick)
    }
}

@Composable
private fun DailyMotivationCard(item: MotivationItem) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Navy)
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(item.category, color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text(item.message, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            if (item.reference.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(item.reference, color = Gold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun YearProgressCard(
    year: Int,
    elapsed: Int,
    remaining: Int,
    total: Int,
    progress: Float
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Navy)
    ) {
        Column(Modifier.padding(18.dp)) {
            Text("YEAR PROGRESS", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(year.toString(), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("Day $elapsed / $total", color = Color.White, fontSize = 16.sp)
            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = Gold,
                trackColor = Color(0xFF39435B)
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("$elapsed", color = Gold, fontWeight = FontWeight.Bold)
                    Text("Days elapsed", color = Color.White, fontSize = 11.sp)
                }
                Column {
                    Text("$remaining", color = Gold, fontWeight = FontWeight.Bold)
                    Text("Days remaining", color = Color.White, fontSize = 11.sp)
                }
                Column {
                    Text("${(progress * 100).toInt()}%", color = Gold, fontWeight = FontWeight.Bold)
                    Text("Completed", color = Color.White, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun GrowthGridCard(
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    usePersonalGrowthBars: Boolean = false
) {
    Card(
        modifier = modifier
            .heightIn(min = 168.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = TileBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            if (usePersonalGrowthBars) {
                ThreeBarsIcon(color = Color(0xFFA66B19), modifier = Modifier.size(30.dp))
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = IconBlue,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = Navy
            )
            Spacer(Modifier.height(8.dp))
            Text(
                description,
                fontSize = 12.sp,
                color = Color(0xFF778096),
                lineHeight = 17.sp
            )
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
            drawRoundRect(
                color = color,
                topLeft = Offset(left, size.height * (1f - height)),
                size = Size(width, size.height * height),
                cornerRadius = CornerRadius(width / 3f)
            )
        }
    }
}

@Composable
private fun DashboardCard(
    title: String,
    description: String,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
            .then(
                if (onClick != null) Modifier.clickable { onClick() }
                else Modifier
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Navy)
            Spacer(Modifier.height(8.dp))
            Text(description, fontSize = 13.sp, color = Color(0xFF778096))
        }
    }
}
