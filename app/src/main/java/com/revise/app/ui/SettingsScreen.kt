
package com.revise.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF101A35)
private val Background = Color(0xFFF7F8FC)

@Composable
fun SettingsScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(20.dp)
    ) {
        Text(
            "Settings",
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        Spacer(Modifier.height(22.dp))

        SettingsOption("Account & Security", "Manage your account security")
        SettingsOption("Backup & Restore", "Protect your personal data")
        SettingsOption("Cloud Sync", "Synchronize your app data")
        SettingsOption("Notifications", "Manage reminders and alerts")
        SettingsOption("Daily Motivation", "Manage motivational messages")
        SettingsOption("Appearance", "Light and dark mode")
        SettingsOption("Language", "English")
        SettingsOption("Privacy Policy", "Read our privacy policy")
        SettingsOption("About App", "REVISE app information")
    }
}

@Composable
private fun SettingsOption(title: String, description: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(Modifier.padding(17.dp)) {
            Text(
                title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Navy
            )
            Spacer(Modifier.height(5.dp))
            Text(
                description,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}
