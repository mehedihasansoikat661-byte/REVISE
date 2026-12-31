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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.revise.app.data.local.database.AppDatabase
import com.revise.app.data.remote.CloudSyncManager
import com.revise.app.ui.personal.StudyRoutineScreen
import com.revise.app.ui.personal.YearlyGoalsScreen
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
    val yearlyGoalDao = database.yearlyGoalDao()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showProfileScreen by remember { mutableStateOf(false) }
    var signedInUser by remember { mutableStateOf(auth.currentUser) }
    val syncScope = rememberCoroutineScope()

    DisposableEffect(signedInUser?.uid, database) {
        val uid = signedInUser?.uid
        val observer = if (uid != null) object : InvalidationTracker.Observer(
            "study_time_records", "study_targets", "study_subjects", "skills",
            "skill_routines", "skill_time_records", "skill_time_targets",
            "skill_permanent_targets", "books", "spiritual_records", "self_care_records", "yearly_goals"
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
    var showYearlyGoals by remember { mutableStateOf(false) }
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
                val tabs = listOf("Home", "Progress", "Calendar", "Settings")

                tabs.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = {
                            showProfileScreen = false
                            selectedTab = index
                            selectedGrowth = null
                            showStudyTimeTracking = false
                            showStudyTimeTarget = false
                            showStudyRoutine = false
                            showYearlyGoals = false
                            showSkillTimeTarget = false
                            selectedIntellectualFeature = null
                            selectedSpiritualFeature = null
                            showSelfCare = false
                        },
                        icon = {
                            NavigationTabIcon(index = index, tint = if (selectedTab == index) Gold else if (isDarkMode) Color(0xFFE6E8EF) else Navy)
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
                showProfileScreen -> ProfileScreen(onBack = { showProfileScreen = false })
                selectedTab == 0 && showSelfCare -> SelfCareScreen(selfCareDao) { showSelfCare = false }
                selectedTab == 0 && showYearlyGoals -> YearlyGoalsScreen(yearlyGoalDao) { showYearlyGoals = false }

                selectedTab == 0 && selectedSpiritualFeature != null -> {
                    when (selectedSpiritualFeature) {
                        "Daily Prayers & Duas Tracker" -> FiveDailyPrayersScreen(spiritualDao) { selectedSpiritualFeature = null }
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
                        onYearlyGoalsClick = { showYearlyGoals = true },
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
                            onProfileClick = { showProfileScreen = true }
                        )
                        1 -> ProgressScreen(
                            studyTimeDao = studyTimeDao,
                            studyTargetDao = studyTargetDao,
                            studySubjectDao = studySubjectDao,
                            intellectualDao = intellectualDao,
                            spiritualDao = spiritualDao,
                            selfCareDao = selfCareDao
                        )
                        2 -> ProgressScreen(studyTimeDao, studyTargetDao, studySubjectDao, intellectualDao, spiritualDao, selfCareDao, initialPage = "Activity History")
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
    onYearlyGoalsClick: () -> Unit,
    onIntellectualFeatureClick: (String) -> Unit,
    onSpiritualFeatureClick: (String) -> Unit,
    onSelfCareClick: () -> Unit
) {
    val activities = when (title) {
        "Personal Growth" -> listOf(
            "Study Routine",
            "Study Time Target",
            "Study Time Tracking",
            "Yearly Goals"
        )
        "Intellectual Growth" -> listOf(
            "Add a Skill",
            "Skill Development Time",
            "Skill Time Tracker",
            "Reading Books"
        )
        "Spiritual Growth" -> listOf(
            "Daily Prayers & Duas Tracker",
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
            Text("← Back to Home", color = MaterialTheme.colorScheme.onBackground)
        }

        Spacer(Modifier.height(12.dp))
        Text(
            title,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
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
                            "Yearly Goals" -> onYearlyGoalsClick()
                            "Add a Skill", "Skill Development Time", "Skill Time Tracker", "Reading Books" -> onIntellectualFeatureClick(activity)
                            "Daily Prayers & Duas Tracker", "Tahajjud Tracker", "Quran Reading & Listening", "Hadith Reading" -> onSpiritualFeatureClick(activity)
                            "Sleep", "Water Intake", "Brush Teeth", "Body & Hair Wash", "Freehand Exercise", "Self-Control" -> onSelfCareClick()
                        }
                    },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Text(
                    activity,
                    modifier = Modifier.padding(18.dp),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}


@Composable
private fun NavigationTabIcon(index: Int, tint: Color) {
    Canvas(Modifier.size(24.dp)) {
        val w = size.width
        val h = size.height
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        when (index) {
            0 -> {
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w*.12f,h*.46f); lineTo(w*.50f,h*.13f); lineTo(w*.88f,h*.46f)
                    moveTo(w*.22f,h*.40f); lineTo(w*.22f,h*.88f); lineTo(w*.78f,h*.88f); lineTo(w*.78f,h*.40f)
                    moveTo(w*.43f,h*.88f); lineTo(w*.43f,h*.61f); lineTo(w*.57f,h*.61f); lineTo(w*.57f,h*.88f)
                }
                drawPath(p,tint,style=stroke)
            }
            1 -> {
                listOf(.35f,.57f,.78f).forEachIndexed { i,v -> val x=w*(.27f+i*.23f); drawRoundRect(tint,Offset(x,h*(1f-v)),Size(w*.12f,h*v),androidx.compose.ui.geometry.CornerRadius(w*.04f)) }
                val trend = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w*.10f,h*.43f)
                    lineTo(w*.37f,h*.29f)
                    lineTo(w*.60f,h*.35f)
                    lineTo(w*.90f,h*.10f)
                }
                drawPath(trend,tint,style=androidx.compose.ui.graphics.drawscope.Stroke(width=w*.09f,cap=StrokeCap.Round,join=androidx.compose.ui.graphics.StrokeJoin.Round))
            }
            2 -> {
                drawRoundRect(tint,Offset(w*.13f,h*.22f),Size(w*.74f,h*.67f),androidx.compose.ui.geometry.CornerRadius(w*.09f),style=stroke)
                drawLine(tint,Offset(w*.13f,h*.42f),Offset(w*.87f,h*.42f),strokeWidth=w*.075f,cap=StrokeCap.Round)
                drawLine(tint,Offset(w*.34f,h*.12f),Offset(w*.34f,h*.32f),strokeWidth=w*.075f,cap=StrokeCap.Round)
                drawLine(tint,Offset(w*.66f,h*.12f),Offset(w*.66f,h*.32f),strokeWidth=w*.075f,cap=StrokeCap.Round)
                listOf(.29f,.50f,.71f).forEach { x -> drawCircle(tint,w*.035f,Offset(w*x,h*.59f)); drawCircle(tint,w*.035f,Offset(w*x,h*.75f)) }
            }
            else -> {
                val cx=w*.5f; val cy=h*.5f
                drawCircle(tint,w*.18f,Offset(cx,cy),style=stroke)
                for (i in 0 until 8) { val a=(Math.PI/4*i).toFloat(); drawLine(tint,Offset(cx+kotlin.math.cos(a)*w*.27f,cy+kotlin.math.sin(a)*w*.27f),Offset(cx+kotlin.math.cos(a)*w*.40f,cy+kotlin.math.sin(a)*w*.40f),strokeWidth=w*.09f,cap=StrokeCap.Round) }
            }
        }
    }
}
