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
import androidx.room.withTransaction
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.revise.app.data.remote.CloudSyncManager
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
    var cloudBusy by remember { mutableStateOf(false) }
    var cloudMessage by remember { mutableStateOf("") }
    var autoCloudSync by remember { mutableStateOf(prefs.getBoolean("cloud_auto_sync", false)) }
    var infoDialog by remember { mutableStateOf<String?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }
    var resetBusy by remember { mutableStateOf(false) }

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
            Card(Modifier.fillMaxWidth().padding(bottom = 12.dp), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(17.dp)) {
                    Text("Reset Activity Data", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text("Delete your saved study, skill, book, spiritual and self-care records to start fresh. Your Google sign-in and app settings will remain.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(enabled = !resetBusy && !busy && !cloudBusy, onClick = { showResetDialog = true }) {
                        Text(if (resetBusy) "Resetting..." else "Reset Activity Data")
                    }
                    if (resetBusy) { Spacer(Modifier.height(8.dp)); LinearProgressIndicator(Modifier.fillMaxWidth()) }
                }
            }
            Card(Modifier.fillMaxWidth().padding(bottom = 12.dp), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(17.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Cloud Sync", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("Sync your REVISE records with your signed-in Google account.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = autoCloudSync,
                            enabled = !cloudBusy,
                            onCheckedChange = { enabled ->
                                autoCloudSync = enabled
                                prefs.edit().putBoolean("cloud_auto_sync", enabled).apply()
                                cloudMessage = if (enabled) "Automatic sync is on. New record changes will sync while REVISE is open." else "Automatic sync is off."
                            }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(enabled = !cloudBusy, onClick = {
                            val uid = FirebaseAuth.getInstance().currentUser?.uid
                            if (uid == null) cloudMessage = "Sign in with Google before syncing."
                            else scope.launch {
                                cloudBusy = true
                                try {
                                    CloudSyncManager.syncNow(uid, database)
                                    cloudMessage = "Cloud sync completed successfully."
                                } catch (e: Exception) {
                                    cloudMessage = "Cloud sync failed: " + (e.message ?: "Please try again.")
                                } finally { cloudBusy = false }
                            }
                        }) { Text("Sync Now") }
                        OutlinedButton(enabled = !cloudBusy, onClick = {
                            val uid = FirebaseAuth.getInstance().currentUser?.uid
                            if (uid == null) cloudMessage = "Sign in with Google before restoring."
                            else scope.launch {
                                cloudBusy = true
                                try {
                                    CloudSyncManager.restoreFromCloud(uid, database)
                                    cloudMessage = "Cloud records restored successfully."
                                } catch (e: Exception) {
                                    cloudMessage = "Cloud restore failed: " + (e.message ?: "Please try again.")
                                } finally { cloudBusy = false }
                            }
                        }) { Text("Restore Cloud") }
                    }
                    if (cloudBusy) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    if (cloudMessage.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(cloudMessage, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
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
            "sync" -> "Cloud Sync" to "Use Sync Now to upload your records to your Google account, or Restore Cloud to replace local records with the cloud backup. Automatic sync uploads changes made while REVISE is open."
            "motivation" -> "Daily Motivation" to "The Home screen displays one rotating motivational item when you open the app: a quote, a Bengali quote, a Quranic verse with translation and reference, or a motivational tip."
            "language" -> "Language" to "The app interface is currently available in English."
            "privacy" -> "Privacy Information" to "Your growth records are stored locally and can be synced to your signed-in Google account using Cloud Sync. Keep backup files private because they contain your personal records."
            else -> "About REVISE" to "REVISE\nRevise Yourself. Redefine Your Future.\n\nPersonal Growth & Life Management App\n\nDeveloped by MD. Mehedi Hasan Ibna Mahbub"
        }
        AlertDialog(
            onDismissRequest = { infoDialog = null },
            title = { Text(title) },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { infoDialog = null }) { Text("Close") } }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { if (!resetBusy) showResetDialog = false },
            title = { Text("Reset all activity data?") },
            text = { Text("This will permanently delete all saved study records and targets, subjects, skills, skill routines, skill targets and learning history, books, spiritual records, and self-care records. Your Google account and app settings will not be deleted. This action cannot be undone.") },
            confirmButton = {
                TextButton(enabled = !resetBusy, onClick = {
                    scope.launch {
                        resetBusy = true
                        try {
                            database.withTransaction {
                                database.studyTimeDao().clearRows()
                                database.studyTargetDao().clearRows()
                                database.studySubjectDao().clearRows()
                                database.intellectualDao().clearSkills()
                                database.intellectualDao().clearRoutines()
                                database.intellectualDao().clearSkillTimes()
                                database.intellectualDao().clearSkillTimeTargets()
                                database.intellectualDao().clearPermanentSkillTargets()
                                database.intellectualDao().clearBooks()
                                database.spiritualDao().clearRows()
                                database.selfCareDao().clearRows()
                            }
                            val uid = FirebaseAuth.getInstance().currentUser?.uid
                            if (uid != null) {
                                try {
                                    CloudSyncManager.syncNow(uid, database)
                                    snackbar.showSnackbar("All activity data reset. Cloud backup cleared too.")
                                } catch (e: Exception) {
                                    snackbar.showSnackbar("Local activity data reset. Cloud backup could not be cleared: ${e.message ?: "sync error"}")
                                }
                            } else {
                                snackbar.showSnackbar("All local activity data reset. Sign in to clear any cloud backup.")
                            }
                            showResetDialog = false
                        } catch (e: Exception) {
                            snackbar.showSnackbar("Reset failed: ${e.message ?: "Please try again."}")
                        } finally { resetBusy = false }
                    }
                }) { Text("Reset Data") }
            },
            dismissButton = { TextButton(enabled = !resetBusy, onClick = { showResetDialog = false }) { Text("Cancel") } }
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
