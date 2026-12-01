
package com.revise.app.ui.progress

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

private val Navy = Color(0xFF101A35)
private val Gold = Color(0xFFD6B45C)
private val Background = Color(0xFFF7F8FC)

@Composable
fun ProgressScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            "Performance Dashboard",
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        Spacer(Modifier.height(6.dp))

        Text(
            "Monitor your personal growth journey.",
            fontSize = 13.sp,
            color = Color.Gray
        )

        Spacer(Modifier.height(22.dp))

        ProgressCard(
            "Overall Performance",
            "Your complete growth performance will appear here."
        )

        ProgressCard(
            "Personal Growth Report",
            "Study Routine • Study Time • Subject Targets"
        )

        ProgressCard(
            "Intellectual Growth Report",
            "Skill Learning • Skill Development"
        )

        ProgressCard(
            "Spiritual Growth Report",
            "Daily Prayers • Quran • Hadith"
        )

        ProgressCard(
            "Self-Care Report",
            "Sleep • Water • Exercise • Self-Control"
        )

        ProgressCard(
            "Consistency Analysis",
            "Review your daily and weekly consistency."
        )

        ProgressCard(
            "Progress Charts",
            "Visualize your growth over time."
        )

        ProgressCard(
            "Calendar & Activity History",
            "Explore date-wise completed and missed activities."
        )

        ProgressCard(
            "Improvement Suggestions",
            "Get suggestions based on your activity records."
        )
    }
}

@Composable
private fun ProgressCard(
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
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            Text(
                title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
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
