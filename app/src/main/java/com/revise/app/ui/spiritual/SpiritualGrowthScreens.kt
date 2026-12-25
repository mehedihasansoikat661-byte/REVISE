package com.revise.app.ui.spiritual

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.revise.app.data.local.dao.SpiritualDao
import com.revise.app.data.local.entity.SpiritualRecordEntity
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeParseException

private val prayerActivities = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
private const val DHUHR_KEY = "Dhuhr"
private const val QURAN_KEY = "Quran Reading / Listening"

@Composable
private fun SpiritualTrackerScreen(
    title: String,
    activities: List<String>,
    dao: SpiritualDao,
    onBack: () -> Unit
) {
    val records by dao.getAllRecords().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    val validDate = try {
        LocalDate.parse(date)
        true
    } catch (_: DateTimeParseException) {
        false
    }
    val isFriday = runCatching { LocalDate.parse(date).dayOfWeek == java.time.DayOfWeek.FRIDAY }.getOrDefault(false)
    val visibleActivities = if (title == "Five Daily Prayers Tracker" && isFriday) activities.map { if (it == DHUHR_KEY) "Dhuhr / Jumu'ah" else it } else activities
    fun storageKey(activity: String): String = when (activity) {
        "Dhuhr / Jumu'ah" -> DHUHR_KEY
        "Quran Reading / Listening" -> QURAN_KEY
        else -> activity
    }
    LaunchedEffect(date, visibleActivities) {
        if (validDate) visibleActivities.forEach { activity ->
            val key = storageKey(activity)
            if (records.none { it.date == date && it.activity == key }) {
                dao.saveRecord(SpiritualRecordEntity(date = date, activity = key, completed = false))
            }
        }
    }
    val completedActivities = visibleActivities.count { activity ->
        val key = storageKey(activity)
        records.any { it.date == date && it.activity == key && it.completed }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            TextButton(onClick = onBack) {
                Text("← Back to Spiritual Growth")
            }
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("Track your daily spiritual activities.", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = date,
                onValueChange = { date = it },
                label = { Text("Date (YYYY-MM-DD)") },
                supportingText = { Text("You can review and update records for any date.") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            if (!validDate) {
                Text("Enter a valid date in YYYY-MM-DD format.", color = MaterialTheme.colorScheme.error)
            } else {
                Text(
                    "Completed: $completedActivities / ${activities.size}",
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                visibleActivities.forEach { activity ->
                    val key = storageKey(activity)
                    val checked = records.any {
                        it.date == date && it.activity == key && it.completed
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(activity, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { value ->
                                    scope.launch {
                                        dao.saveRecord(
                                            SpiritualRecordEntity(
                                                date = date,
                                                activity = key,
                                                completed = value
                                            )
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FiveDailyPrayersScreen(dao: SpiritualDao, onBack: () -> Unit) {
    SpiritualTrackerScreen("Five Daily Prayers Tracker", prayerActivities, dao, onBack)
}

@Composable
fun TahajjudTrackerScreen(dao: SpiritualDao, onBack: () -> Unit) {
    SpiritualTrackerScreen("Tahajjud Tracker", listOf("Tahajjud Prayer"), dao, onBack)
}

@Composable
fun QuranReadingListeningScreen(dao: SpiritualDao, onBack: () -> Unit) {
    SpiritualTrackerScreen(
        "Quran Reading & Listening",
        listOf("Quran Reading / Listening"),
        dao,
        onBack
    )
}

@Composable
fun HadithReadingScreen(dao: SpiritualDao, onBack: () -> Unit) {
    SpiritualTrackerScreen("Hadith Reading", listOf("Hadith Reading"), dao, onBack)
}
