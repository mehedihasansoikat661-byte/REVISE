package com.revise.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.room.InvalidationTracker
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.revise.app.data.local.database.AppDatabase
import com.revise.app.data.remote.CloudSyncManager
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
import com.google.firebase.auth.FirebaseAuth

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
    var signedInUser by remember { mutableStateOf(auth.currentUser) }
    val syncScope = rememberCoroutineScope()

    DisposableEffect(signedInUser?.uid, database) {
        val uid = signedInUser?.uid
        val observer = if (uid != null) object : InvalidationTracker.Observer(
            "study_time_records", "study_targets", "study_subjects", "skills",
            "skill_routines", "skill_time_records", "skill_time_targets",
            "skill_permanent_targets", "books", "spiritual_records", "self_care_records"
        ) {
            override fun onInvalidated(tables: Set<String>) {
                val prefs = context.getSharedPreferences("revise_settings", 0)
                if (prefs.getBoolean("cloud_auto_sync", false) && auth.currentUser?.uid == uid) {
                    syncScope.launch {
                        try { CloudSyncManager.syncNow(uid, database) } catch (_: Exception) { }
                    }
                }
            }
        } else null
        if (observer != null) database.invalidationTracker.addObserver(observer)
        onDispose {
            if (observer != null) database.invalidationTracker.removeObserver(observer)
        }
    }

    DisposableEffect(auth) {
        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            signedInUser = firebaseAuth.currentUser
            if (firebaseAuth.currentUser == null) selectedTab = 0
        }
        auth.addAuthStateListener(authListener)
        onDispose { auth.removeAuthStateListener(authListener) }
    }
    LaunchedEffect(signedInUser?.uid) {
        val uid = signedInUser?.uid ?: return@LaunchedEffect
        try {
            CloudSyncManager.restoreOrCreate(uid, database)
            context.getSharedPreferences("revise_settings", 0)
                .edit().putBoolean("cloud_auto_sync", true).apply()
        } catch (_: Exception) {
            // Keep local records intact when cloud access is unavailable.
        }
    }

    var selectedGrowth by remember { mutableStateOf<String?>(null) }
    var showStudyTimeTracking by remember { mutableStateOf(false) }
    var showStudyTimeTarget by remember { mutableStateOf(false) }
    var showStudyRoutine by remember { mutableStateOf(false) }
    var selectedIntellectualFeature by remember { mutableStateOf<String?>(null) }
    var showSkillTimeTarget by remember { mutableStateOf(false) }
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

                tabs.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = {
                            selectedTab = index
                            selectedGrowth = null
                            showStudyTimeTracking = false
                            showStudyTimeTarget = false
                            showStudyRoutine = false
                            showSkillTimeTarget = false
                            selectedIntellectualFeature = null
                            selectedSpiritualFeature = null
                            showSelfCare = false
                        },
                        icon = {
                            when (index) {
                                0 -> Text("⌂")
                                1 -> ProgressNavigationIcon()
                                2 -> Icon(Icons.Outlined.AccountCircle, contentDescription = "Profile")
                                else -> Text("⚙")
                            }
                        },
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

                selectedTab == 0 && showSkillTimeTarget -> SkillDevelopmentTimeTargetScreen(intellectualDao) { showSkillTimeTarget = false }

                selectedTab == 0 && selectedIntellectualFeature != null -> {
                    when (selectedIntellectualFeature) {
                        "Add a Skill" -> SkillLearningTrackerScreen(intellectualDao) { selectedIntellectualFeature = null }
                        "Skill Development Time" -> { selectedIntellectualFeature = null; showSkillTimeTarget = true }
                        "Skill Time Tracker" -> SkillDevelopmentTimeScreen(intellectualDao) { selectedIntellectualFeature = null }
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
                            studyTimeDao = studyTimeDao,
                            studyTargetDao = studyTargetDao,
                            intellectualDao = intellectualDao,
                            spiritualDao = spiritualDao,
                            selfCareDao = selfCareDao,
                            onPersonalGrowthClick = { selectedGrowth = "Personal Growth" },
                            onIntellectualGrowthClick = { selectedGrowth = "Intellectual Growth" },
                            onSpiritualGrowthClick = { selectedGrowth = "Spiritual Growth" },
                            onSelfCareClick = {
                                selectedGrowth = null
                                showSelfCare = true
                            },
                            onProfileClick = { selectedTab = 2 }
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
            "Study Time Target",
            "Study Time Tracking"
        )
        "Intellectual Growth" -> listOf(
            "Add a Skill",
            "Skill Development Time",
            "Skill Time Tracker",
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
                            "Add a Skill", "Skill Development Time", "Skill Time Tracker", "Reading Books" -> onIntellectualFeatureClick(activity)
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


@Composable
private fun ProgressNavigationIcon() {
    val tint = LocalContentColor.current
    Canvas(Modifier.size(24.dp)) {
        val barWidth = size.width * 0.13f
        val bars = listOf(0.38f, 0.62f, 0.82f)
        bars.forEachIndexed { index, height ->
            val left = size.width * (0.12f + index * 0.25f)
            drawRoundRect(
                color = tint,
                topLeft = Offset(left, size.height * (1f - height)),
                size = Size(barWidth, size.height * height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f)
            )
        }
        val points = listOf(
            Offset(size.width * 0.10f, size.height * 0.72f),
            Offset(size.width * 0.43f, size.height * 0.54f),
            Offset(size.width * 0.68f, size.height * 0.34f),
            Offset(size.width * 0.91f, size.height * 0.12f)
        )
        points.zipWithNext().forEach { (start, end) ->
            drawLine(tint, start, end, strokeWidth = size.width * 0.075f, cap = StrokeCap.Round)
        }
        points.forEach { point -> drawCircle(tint, radius = size.width * 0.055f, center = point) }
    }
}
