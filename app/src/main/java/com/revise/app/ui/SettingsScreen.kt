package com.revise.app.ui.settings

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.revise.app.ui.DeveloperCredit
import com.revise.app.data.backup.BackupManager
import com.revise.app.data.local.database.AppDatabase
import com.revise.app.notifications.DailyReminderReceiver
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(isDarkMode: Boolean, onDarkModeChange: (Boolean) -> Unit, database: AppDatabase) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val prefs = remember { context.getSharedPreferences("revise_settings", 0) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("daily_reminder_enabled", false)) }
    var hour by remember { mutableIntStateOf(prefs.getInt("daily_reminder_hour", 20)) }
    var minute by remember { mutableIntStateOf(prefs.getInt("daily_reminder_minute", 0)) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var infoDialog by remember { mutableStateOf<String?>(null) }

    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                BackupManager.export(context, database, uri)
                snackbar.showSnackbar("Backup created successfully.")
            } catch (e: Exception) {
                snackbar.showSnackbar("Backup failed: ${e.message ?: "Unknown error"}")
            } finally { busy = false }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pendingRestore = uri }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            enabled = true
            prefs.edit().putBoolean("daily_reminder_enabled", true).apply()
            DailyReminderReceiver.schedule(context, hour, minute)
        } else {
            enabled = false
            prefs.edit().putBoolean("daily_reminder_enabled", false).apply()
            scope.launch { snackbar.showSnackbar("Notification permission is required for daily reminders.") }
        }
    }
    fun activate() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            enabled = true
            prefs.edit().putBoolean("daily_reminder_enabled", true).apply()
            DailyReminderReceiver.schedule(context, hour, minute)
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { inset ->
        Column(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState()).padding(inset).padding(20.dp)
        ) {
            Text("Settings", fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(22.dp))
            SettingsOption("Account & Security", "Manage your Google sign-in", onClick = { infoDialog = "account" })
            Card(Modifier.fillMaxWidth().padding(bottom = 12.dp), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(17.dp)) {
                    Text("Backup & Restore", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Export or restore all your REVISE records in one file.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(enabled = !busy, onClick = { backupLauncher.launch("REVISE_Backup.json") }) { Text("Create Backup") }
                        Button(enabled = !busy, onClick = { restoreLauncher.launch(arrayOf("application/json", "text/json", "*/*")) }) { Text("Restore Backup") }
                    }
                    if (busy) { Spacer(Modifier.height(8.dp)); LinearProgressIndicator(Modifier.fillMaxWidth()) }
                }
            }
            SettingsOption("Cloud Sync", "Not enabled — use Backup & Restore to keep a copy of your records.", onClick = { infoDialog = "sync" })
            Card(Modifier.fillMaxWidth().padding(bottom = 12.dp), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(17.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Daily Reminder", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(5.dp))
                            Text("Get one daily reminder to review your goals.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = enabled, onCheckedChange = { on ->
                            if (on) activate() else {
                                enabled = false
                                prefs.edit().putBoolean("daily_reminder_enabled", false).apply()
                                DailyReminderReceiver.cancel(context)
                            }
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
            SettingsOption("Daily Motivation", "One motivational item on app open", onClick = { infoDialog = "motivation" })
            Card(Modifier.fillMaxWidth().padding(bottom = 12.dp), shape = RoundedCornerShape(14.dp)) {
                Row(Modifier.fillMaxWidth().padding(17.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Appearance", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(5.dp))
                        Text(if (isDarkMode) "Dark mode is on" else "Light mode is on", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = isDarkMode, onCheckedChange = onDarkModeChange)
                }
            }
            SettingsOption("Language", "English", onClick = { infoDialog = "language" })
            SettingsOption("Privacy Policy", "How REVISE handles your data", onClick = { infoDialog = "privacy" })
            Card(Modifier.fillMaxWidth().padding(bottom = 12.dp), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(17.dp)) {
                    Text("About App", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text("REVISE — Revise Yourself. Redefine Your Future.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    DeveloperCredit()
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    infoDialog?.let { key ->
        val (title, message) = when (key) {
            "account" -> "Account & Security" to "REVISE uses Google Sign-in. You can review your signed-in account from the Profile tab. There is no Guest Mode."
            "sync" -> "Cloud Sync" to "Automatic cloud sync is not enabled. Your records stay in the app's local database. Create a backup file and keep it somewhere safe to protect your records."
            "motivation" -> "Daily Motivation" to "The Home screen displays one rotating motivational item when you open the app: a quote, a Bengali quote, a Quranic verse with translation and reference, or a motivational tip."
            "language" -> "Language" to "The app interface is currently available in English."
            "privacy" -> "Privacy Information" to "Your growth records are stored locally on this device. Google Sign-in is used for account authentication. REVISE does not currently provide automatic cloud sync. Use Backup & Restore to export or restore your records. Keep backup files private because they contain your personal records."
            else -> "About REVISE" to "REVISE\nRevise Yourself. Redefine Your Future.\n\nPersonal Growth & Life Management App\n\nDeveloped by MD. Mehedi Hasan Ibna Mahbub"
        }
        AlertDialog(
            onDismissRequest = { infoDialog = null },
            title = { Text(title) },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { infoDialog = null }) { Text("Close") } }
        )
    }

    if (pendingRestore != null) {
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("Replace current data?") },
            text = { Text("Restoring this backup replaces all current REVISE records. Create a backup of current data first if you need it.") },
            confirmButton = { TextButton(onClick = {
                val uri = pendingRestore
                pendingRestore = null
                if (uri != null) scope.launch {
                    busy = true
                    try {
                        BackupManager.restore(context, database, uri)
                        snackbar.showSnackbar("All records restored successfully.")
                    } catch (e: Exception) {
                        snackbar.showSnackbar("Restore failed: ${e.message ?: "Invalid backup"}")
                    } finally { busy = false }
                }
            }) { Text("Restore") } },
            dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingsOption(title: String, description: String, onClick: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(bottom = 12.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.padding(17.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text(description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
