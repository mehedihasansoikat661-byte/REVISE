package com.revise.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.revise.app.data.local.database.AppDatabase
import com.revise.app.ui.personal.StudyRoutineScreen
import com.revise.app.ui.home.HomeScreen
import com.revise.app.ui.personal.StudyTimeTargetScreen
import com.revise.app.ui.personal.StudyTimeTrackingScreen
import com.revise.app.ui.intellectual.*
import com.revise.app.ui.spiritual.*
import com.revise.app.ui.selfcare.SelfCareScreen
import com.revise.app.ui.progress.ProgressScreen
import com.revise.app.ui.profile.ProfileScreen
import com.revise.app.ui.settings.SettingsScreen
import com.google.firebase.auth.FirebaseAuth\nimport com.revise.app.data.sync.CloudSyncManager\nimport kotlinx.coroutines.flow.merge\nimport kotlinx.coroutines.flow.map\nimport kotlinx.coroutines.flow.debounce\nimport kotlinx.coroutines.flow.collect\nimport kotlinx.coroutines.flow.catch

private val Navy = Color(0xFF101A35)
private val Gold = Color(0xFFD6B45C)
private val Background = Color(0xFFF7F8FC)

@Composable
fun MainScreen(isDarkMode: Boolean, onDarkModeChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    val auth = remember { FirebaseAuth.getInstance() }
    val database = remember(context) { AppDatabase.getDatabase(context) }
    val studyTimeDao = database.studyTimeDao()
    val studyTargetDao = database.studyTargetDao()
    val studySubjectDao = database.studySubjectDao()
    val intellectualDao = database.intellectualDao()
    val spiritualDao = database.spiritualDao()
    val selfCareDao = database.selfCareDao()

    var selectedTab by remember { mutableIntStateOf(0) }
    var signedInUser by remember { mutableStateOf(auth.currentUser) }\n\n    LaunchedEffect(signedInUser?.uid) {\n        val uid = signedInUser?.uid ?: return@LaunchedEffect\n        try {\n            CloudSyncManager.syncOnStart(database)\n            merge(\n                studyTimeDao.getAllStudyRecords().map { Unit },\n                studyTargetDao.getAllTargets().map { Unit },\n                studySubjectDao.getAllSubjects().map { Unit },\n                intellectualDao.getSkills().map { Unit },\n                intellectualDao.getRoutines().map { Unit },\n                intellectualDao.getSkillTimeRecords().map { Unit },\n                intellectualDao.getBooks().map { Unit },\n                spiritualDao.getAllRecords().map { Unit },\n                selfCareDao.getAllRecords().map { Unit }\n            ).debounce(1800).catch { }.collect {\n                if (FirebaseAuth.getInstance().currentUser?.uid == uid) {\n                    CloudSyncManager.uploadLatest(database)\n                }\n            }\n        } catch (_: Exception) {\n            // Keep local-first use available when offline or when cloud setup is pending.\n        }\n    }\n

    DisposableEffect(auth) {
        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            signedInUser = firebaseAuth.currentUser
            if (firebaseAuth.currentUser == null) selectedTab = 0
        }
        auth.addAuthStateListener(authListener)
        onDispose { auth.removeAuthStateListener(authListener) }
    }
    var selectedGrowth by remember { mutableStateOf<String?>(null) }
    var showStudyTimeTracking by remember { mutableStateOf(false) }
    var showStudyTimeTarget by remember { mutableStateOf(false) }
    var showStudyRoutine by remember { mutableStateOf(false) }
    var selectedIntellectualFeature by remember { mutableStateOf<String?>(null) }
    var selectedSpiritualFeature by remember { mutableStateOf<String?>(null) }
    var showSelfCare by remember { mutableStateOf(false) }

    if (signedInUser == null) {
        // Google sign-in is required before any app content can be opened.
        ProfileScreen()
    } else {
    Scaffold(
        bottomBar = {
            NavigationBar {
                val tabs = listOf("Home", "Progress", "Profile", "Settings")
                val icons = listOf("⌂", "▥", "●", "⚙")

                tabs.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = {
                            selectedTab = index
                            selectedGrowth = null
                            showStudyTimeTracking = false
                            showStudyTimeTarget = false
                            showStudyRoutine = false
                            selectedIntellectualFeature = null
                            selectedSpiritualFeature = null
                            showSelfCare = false
                        },
                        icon = { Text(icons[index]) },
                        label = { Text(title) }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
            when {
                selectedTab == 0 && showSelfCare -> SelfCareScreen(selfCareDao) { showSelfCare = false }

                selectedTab == 0 && selectedSpiritualFeature != null -> {
                    when (selectedSpiritualFeature) {
                        "Five Daily Prayers Tracker" -> FiveDailyPrayersScreen(spiritualDao) { selectedSpiritualFeature = null }
                        "Tahajjud Tracker" -> TahajjudTrackerScreen(spiritualDao) { selectedSpiritualFeature = null }
                        "Quran Reading & Listening" -> QuranReadingListeningScreen(spiritualDao) { selectedSpiritualFeature = null }
                        "Hadith Reading" -> HadithReadingScreen(spiritualDao) { selectedSpiritualFeature = null }
                    }
                }

                selectedTab == 0 && selectedIntellectualFeature != null -> {
                    when (selectedIntellectualFeature) {
                        "Skill Learning Tracker" -> SkillLearningTrackerScreen(intellectualDao) { selectedIntellectualFeature = null }
                        "Skill Development Routine" -> SkillDevelopmentRoutineScreen(intellectualDao) { selectedIntellectualFeature = null }
                        "Skill Development Time Tracking" -> SkillDevelopmentTimeScreen(intellectualDao) { selectedIntellectualFeature = null }
                        "Reading Books" -> BookReadingScreen(intellectualDao) { selectedIntellectualFeature = null }
                    }
                }

                selectedTab == 0 && showStudyRoutine -> {
                    StudyRoutineScreen(
                        dao = studySubjectDao,
                        onBack = { showStudyRoutine = false }
                    )
                }

                selectedTab == 0 && showStudyTimeTracking -> {
                    StudyTimeTrackingScreen(
                        dao = studyTimeDao,
                        onBack = { showStudyTimeTracking = false }
                    )
                }

                selectedTab == 0 && showStudyTimeTarget -> {
                    StudyTimeTargetScreen(
                        targetDao = studyTargetDao,
                        studyTimeDao = studyTimeDao,
                        onBack = { showStudyTimeTarget = false }
                    )
                }

                selectedTab == 0 && selectedGrowth != null -> {
                    GrowthSectionScreen(
                        title = selectedGrowth!!,
                        onBack = { selectedGrowth = null },
                        onStudyTimeClick = { showStudyTimeTracking = true },
                        onStudyTargetClick = { showStudyTimeTarget = true },
                        onStudyRoutineClick = { showStudyRoutine = true },
                        onIntellectualFeatureClick = { selectedIntellectualFeature = it },
                        onSpiritualFeatureClick = { selectedSpiritualFeature = it },
                        onSelfCareClick = { showSelfCare = true }
                    )
                }

                else -> {
                    when (selectedTab) {
                        0 -> HomeScreen(
                            onPersonalGrowthClick = { selectedGrowth = "Personal Growth" },
                            onIntellectualGrowthClick = { selectedGrowth = "Intellectual Growth" },
                            onSpiritualGrowthClick = { selectedGrowth = "Spiritual Growth" },
                            onSelfCareClick = {
                                selectedGrowth = null
                                showSelfCare = true
                            },
                            onOverallProgressClick = {
                                selectedGrowth = null
                                showSelfCare = false
                                selectedTab = 1
                            }
                        )
                        1 -> ProgressScreen(
                            studyTimeDao = studyTimeDao,
                            studyTargetDao = studyTargetDao,
                            studySubjectDao = studySubjectDao,
                            intellectualDao = intellectualDao,
                            spiritualDao = spiritualDao,
                            selfCareDao = selfCareDao
                        )
                        2 -> ProfileScreen()
                        3 -> SettingsScreen(isDarkMode = isDarkMode, onDarkModeChange = onDarkModeChange, database = database)
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun GrowthSectionScreen(
    title: String,
    onBack: () -> Unit,
    onStudyTimeClick: () -> Unit,
    onStudyTargetClick: () -> Unit,
    onStudyRoutineClick: () -> Unit,
    onIntellectualFeatureClick: (String) -> Unit,
    onSpiritualFeatureClick: (String) -> Unit,
    onSelfCareClick: () -> Unit
) {
    val activities = when (title) {
        "Personal Growth" -> listOf(
            "Study Routine",
            "Study Time Tracking",
            "Study Time Target"
        )
        "Intellectual Growth" -> listOf(
            "Skill Learning Tracker",
            "Skill Development Routine",
            "Skill Development Time Tracking",
            "Reading Books"
        )
        "Spiritual Growth" -> listOf(
            "Five Daily Prayers Tracker",
            "Tahajjud Tracker",
            "Quran Reading & Listening",
            "Hadith Reading"
        )
        else -> listOf(
            "Sleep",
            "Water Intake",
            "Brush Teeth",
            "Body & Hair Wash",
            "Freehand Exercise",
            "Self-Control"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Back to Home", color = Navy)
        }

        Spacer(Modifier.height(12.dp))
        Text(
            title,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            color = Navy
        )
        Spacer(Modifier.height(20.dp))

        activities.forEach { activity ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clickable {
                        when (activity) {
                            "Study Time Tracking" -> onStudyTimeClick()
                            "Study Time Target" -> onStudyTargetClick()
                            "Study Routine" -> onStudyRoutineClick()
                            "Skill Learning Tracker", "Skill Development Routine", "Skill Development Time Tracking", "Reading Books" -> onIntellectualFeatureClick(activity)
                            "Five Daily Prayers Tracker", "Tahajjud Tracker", "Quran Reading & Listening", "Hadith Reading" -> onSpiritualFeatureClick(activity)
                            "Sleep", "Water Intake", "Brush Teeth", "Body & Hair Wash", "Freehand Exercise", "Self-Control" -> onSelfCareClick()
                        }
                    },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Text(
                    activity,
                    modifier = Modifier.padding(18.dp),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Navy
                )
            }
        }
    }
}
