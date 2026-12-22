package com.revise.app.ui.settings

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.revise.app.notifications.DailyReminderReceiver

@Composable
fun SettingsScreen(isDarkMode: Boolean, onDarkModeChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("revise_settings", 0) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("daily_reminder_enabled", false)) }
    var hour by remember { mutableIntStateOf(prefs.getInt("daily_reminder_hour", 20)) }
    var minute by remember { mutableIntStateOf(prefs.getInt("daily_reminder_minute", 0)) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) { enabled = true; prefs.edit().putBoolean("daily_reminder_enabled", true).apply(); DailyReminderReceiver.schedule(context, hour, minute) }
    }
    fun activate() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else { enabled = true; prefs.edit().putBoolean("daily_reminder_enabled", true).apply(); DailyReminderReceiver.schedule(context, hour, minute) }
    }
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().background(colors.background).verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text("Settings", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = colors.onBackground)
        Spacer(Modifier.height(22.dp))
        SettingsOption("Account & Security", "Manage your account security")
        SettingsOption("Backup & Restore", "Protect your personal data")
        SettingsOption("Cloud Sync", "Cloud backup and synchronization")
        Card(Modifier.fillMaxWidth().padding(bottom = 12.dp), shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface)) {
            Column(Modifier.padding(17.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Daily Reminder", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                        Spacer(Modifier.height(5.dp))
                        Text("Get one daily reminder to review your goals.", fontSize = 12.sp, color = colors.onSurfaceVariant)
                    }
                    Switch(checked = enabled, onCheckedChange = { on ->
                        if (on) activate() else { enabled = false; prefs.edit().putBoolean("daily_reminder_enabled", false).apply(); DailyReminderReceiver.cancel(context) }
                    })
                }
                if (enabled) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        TimePickerDialog(context, { _, h, m ->
                            hour = h; minute = m
                            prefs.edit().putInt("daily_reminder_hour", h).putInt("daily_reminder_minute", m).apply()
                            DailyReminderReceiver.schedule(context, h, m)
                        }, hour, minute, false).show()
                    }) { Text("Reminder time: %02d:%02d".format(hour, minute)) }
                }
            }
        }
        SettingsOption("Daily Motivation", "Manage motivational messages")
        Card(Modifier.fillMaxWidth().padding(bottom = 12.dp), shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface)) {
            Row(Modifier.fillMaxWidth().padding(17.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Appearance", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                    Spacer(Modifier.height(5.dp))
                    Text(if (isDarkMode) "Dark mode is on" else "Light mode is on", fontSize = 12.sp, color = colors.onSurfaceVariant)
                }
                Switch(checked = isDarkMode, onCheckedChange = onDarkModeChange)
            }
        }
        SettingsOption("Language", "English")
        SettingsOption("Privacy Policy", "Read our privacy policy")
        SettingsOption("About App", "REVISE app information")
    }
}
@Composable
private fun SettingsOption(title: String, description: String) {
    val colors = MaterialTheme.colorScheme
    Card(Modifier.fillMaxWidth().padding(bottom = 12.dp), shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface)) {
        Column(Modifier.padding(17.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
            Spacer(Modifier.height(5.dp))
            Text(description, fontSize = 12.sp, color = colors.onSurfaceVariant)
        }
    }
}