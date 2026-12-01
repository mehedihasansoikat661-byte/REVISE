
package com.revise.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private val Navy = Color(0xFF101A35)
private val Gold = Color(0xFFD6B45C)
private val LightBackground = Color(0xFFF7F8FC)

@Composable
fun HomeScreen() {
    val today = LocalDate.now()
    val yearStart = today.withDayOfYear(1)
    val nextYearStart = yearStart.plusYears(1)

    val totalDays = ChronoUnit.DAYS.between(
        yearStart, nextYearStart
    ).toInt()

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

        DashboardCard(
            "Daily Motivation",
            "Small steps every day create big changes."
        )

        YearProgressCard(
            year = today.year,
            elapsed = elapsedDays,
            remaining = remainingDays,
            total = totalDays,
            progress = progress
        )

        DashboardCard(
            "Today's Activity",
            "Your daily growth activities will appear here."
        )

        DashboardCard(
            "Personal Growth",
            "Study Routine • Study Time • Subject Targets"
        )

        DashboardCard(
            "Intellectual Growth",
            "Skill Learning • Skill Development"
        )

        DashboardCard(
            "Spiritual Growth",
            "Daily Prayers • Quran • Hadith"
        )

        DashboardCard(
            "Self-Care",
            "Sleep • Water • Exercise • Self-Control"
        )

        DashboardCard(
            "Overall Progress",
            "Track your personal growth journey."
        )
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
        colors = CardDefaults.cardColors(
            containerColor = Navy
        )
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(
                "YEAR PROGRESS",
                color = Gold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                year.toString(),
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Day $elapsed / $total",
                color = Color.White,
                fontSize = 16.sp
            )

            Spacer(Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = Gold,
                trackColor = Color(0xFF39435B)
            )

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("$elapsed", color = Gold,
                        fontWeight = FontWeight.Bold)
                    Text("Days elapsed", color = Color.White,
                        fontSize = 11.sp)
                }

                Column {
                    Text("$remaining", color = Gold,
                        fontWeight = FontWeight.Bold)
                    Text("Days remaining", color = Color.White,
                        fontSize = 11.sp)
                }

                Column {
                    Text("${(progress * 100).toInt()}%",
                        color = Gold, fontWeight = FontWeight.Bold)
                    Text("Completed", color = Color.White,
                        fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun DashboardCard(
    title: String,
    description: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(
                title,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = Navy
            )

            Spacer(Modifier.height(8.dp))

            Text(
                description,
                fontSize = 13.sp,
                color = Color(0xFF778096)
            )
        }
    }
}
