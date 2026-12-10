package com.example.ui.screens

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import androidx.core.content.ContextCompat
import com.example.core.AvatarImageStore
import com.example.core.GlobalMentorStore
import com.example.core.LocalMentorConfig
import com.example.core.ProvideAvatarMotionCapture
import com.example.core.UiState
import com.example.data.AcademicCatalogs
import com.example.data.AiRepository
import com.example.data.EmploymentAlertConfig
import com.example.data.FirestoreRepository
import com.example.data.LabLaunchTarget
import com.example.data.MentorConfig
import com.example.data.SavedArtifact
import com.example.data.StudentProfile
import com.example.data.StudyTask
import com.example.data.TopicProgress
import com.example.data.TrackedJobNotice
import com.example.data.UniversalLabCatalog
import com.example.ui.components.ActiveMentorBanner
import com.example.ui.components.HolographicMentorAvatar
import com.example.ui.viewmodel.AiToolsViewModel
import com.example.ui.viewmodel.EmploymentViewModel
import com.example.ui.viewmodel.MentorViewModel
import com.example.ui.viewmodel.StudentViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

private data class TopTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private data class HubMenuCard(
    val title: String,
    val subtitle: String,
    val route: String,
    val icon: ImageVector,
    val category: String = "Tools",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShellScreen(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    darkThemeEnabled: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val sharedRepo = remember {
        val db = FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
        FirestoreRepository(db)
    }
    val sharedAiRepo = remember { AiRepository() }

    val studentViewModel: StudentViewModel = viewModel(
        key = "student_$currentUserId",
        factory = viewModelFactory {
            initializer {
                StudentViewModel(
                    firestoreRepo = sharedRepo,
                    aiRepo = sharedAiRepo,
                    currentUserId = currentUserId,
                    initialName = userDisplayName,
                    initialEmail = userEmail,
                    appContext = context.applicationContext,
                )
            }
        },
    )
    val mentorViewModel: MentorViewModel = viewModel(
        key = "mentor_$currentUserId",
        factory = viewModelFactory {
            initializer { MentorViewModel(sharedAiRepo) }
        },
    )
    val aiToolsViewModel: AiToolsViewModel = viewModel(
        key = "tools_$currentUserId",
        factory = viewModelFactory {
            initializer { AiToolsViewModel(sharedAiRepo) }
        },
    )
    val employmentViewModel: EmploymentViewModel = viewModel(
        key = "employment_$currentUserId",
        factory = viewModelFactory {
            initializer {
                EmploymentViewModel(
                    firestoreRepo = sharedRepo,
                    aiRepo = sharedAiRepo,
                    currentUserId = currentUserId,
                )
            }
        },
    )

    var homeExtendedReady by remember(currentUserId) { mutableStateOf(false) }
    var primaryStreamsReady by remember(currentUserId) { mutableStateOf(false) }
    var secondaryStreamsReady by remember(currentUserId) { mutableStateOf(false) }
    LaunchedEffect(currentUserId) {
        withFrameNanos { }
        homeExtendedReady = true
        withFrameNanos { }
        primaryStreamsReady = true
        delay(350L)
        secondaryStreamsReady = true
    }

    val profileState by if (primaryStreamsReady) {
        studentViewModel.profileState.collectAsStateWithLifecycle()
    } else {
        remember { mutableStateOf<UiState<StudentProfile?>>(UiState.Loading) }
    }
    val mentorConfigState by if (primaryStreamsReady) {
        studentViewModel.mentorConfigState.collectAsStateWithLifecycle()
    } else {
        remember(currentUserId) {
            mutableStateOf<UiState<MentorConfig>>(
                UiState.Success(GlobalMentorStore.peekCached(currentUserId) ?: MentorConfig(userId = currentUserId))
            )
        }
    }
    val tasksState by if (secondaryStreamsReady) {
        studentViewModel.tasksState.collectAsStateWithLifecycle()
    } else {
        remember { mutableStateOf<UiState<List<StudyTask>>>(UiState.Loading) }
    }
    val artifactsState by if (secondaryStreamsReady) {
        studentViewModel.artifactsState.collectAsStateWithLifecycle()
    } else {
        remember { mutableStateOf<UiState<List<SavedArtifact>>>(UiState.Loading) }
    }
    val syllabusState by if (secondaryStreamsReady) {
        studentViewModel.syllabusState.collectAsStateWithLifecycle()
    } else {
        remember { mutableStateOf<UiState<List<TopicProgress>>>(UiState.Loading) }
    }
    val statusBanner by studentViewModel.statusBanner.collectAsStateWithLifecycle()
    val planState by studentViewModel.planState.collectAsStateWithLifecycle()

    val chatHistory by mentorViewModel.messages.collectAsStateWithLifecycle()
    val replyState by mentorViewModel.replyState.collectAsStateWithLifecycle()

    val answerState by aiToolsViewModel.answerState.collectAsStateWithLifecycle()
    val paperState by aiToolsViewModel.paperState.collectAsStateWithLifecycle()
    val pyqState by aiToolsViewModel.pyqState.collectAsStateWithLifecycle()
    val quizState by aiToolsViewModel.quizState.collectAsStateWithLifecycle()
    val codingState by aiToolsViewModel.codingState.collectAsStateWithLifecycle()
    val mathState by aiToolsViewModel.mathState.collectAsStateWithLifecycle()
    val labExperimentState by aiToolsViewModel.labExperimentState.collectAsStateWithLifecycle()
    val languageState by aiToolsViewModel.languageState.collectAsStateWithLifecycle()
    val libraryState by aiToolsViewModel.libraryState.collectAsStateWithLifecycle()
    val researchState by aiToolsViewModel.researchState.collectAsStateWithLifecycle()
    val careerState by aiToolsViewModel.careerState.collectAsStateWithLifecycle()
    val departmentState by aiToolsViewModel.departmentState.collectAsStateWithLifecycle()

    val empNoticesState by if (secondaryStreamsReady) {
        employmentViewModel.noticesState.collectAsStateWithLifecycle()
    } else {
        remember { mutableStateOf<UiState<List<TrackedJobNotice>>>(UiState.Loading) }
    }
    val empPrefsState by if (secondaryStreamsReady) {
        employmentViewModel.prefsState.collectAsStateWithLifecycle()
    } else {
        remember { mutableStateOf<UiState<EmploymentAlertConfig>>(UiState.Loading) }
    }
    val parsedNoticeState by employmentViewModel.parsedNoticeState.collectAsStateWithLifecycle()
    val empCoachState by employmentViewModel.coachState.collectAsStateWithLifecycle()
    val scamAuditState by employmentViewModel.scamAuditState.collectAsStateWithLifecycle()
    val translationState by employmentViewModel.translationState.collectAsStateWithLifecycle()
    val empStatusMessage by employmentViewModel.statusMessage.collectAsStateWithLifecycle()

    val profile: StudentProfile? = (profileState as? UiState.Success)?.data
    val mentorConfig: MentorConfig = (mentorConfigState as? UiState.Success)?.data ?: MentorConfig(userId = currentUserId)
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val artifacts = (artifactsState as? UiState.Success)?.data.orEmpty()
    val syllabus = (syllabusState as? UiState.Success)?.data.orEmpty()
    val empNotices = (empNoticesState as? UiState.Success)?.data.orEmpty()
    val empPrefs = (empPrefsState as? UiState.Success)?.data ?: EmploymentAlertConfig(userId = currentUserId)

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            studentViewModel.clearStatusBanner()
        }
    }
    LaunchedEffect(empStatusMessage) {
        val msg = empStatusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            employmentViewModel.clearStatusMessage()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.HOME
    var pendingLabTarget by remember { mutableStateOf<LabLaunchTarget?>(null) }
    var examInitialTab by remember { mutableIntStateOf(0) }
    var cameraMotionRequested by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(mentorConfig.visualMode) {
        if (mentorConfig.visualMode == "Holographic + Cam") {
            val hasCam = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA,
            ) == PackageManager.PERMISSION_GRANTED
            if (hasCam) cameraMotionRequested = true
        } else if (mentorConfig.visualMode == "2D Portrait Frame") {
            cameraMotionRequested = false
        }
    }

    val topTabs = listOf(
        TopTab(AppRoutes.HOME, "Home", Icons.Default.Home),
        TopTab(AppRoutes.MENTOR, "Mentor", Icons.Default.Psychology),
        TopTab(AppRoutes.EXAMS, "Exams", Icons.Default.Quiz),
        TopTab(AppRoutes.STEM_HUB, "STEM Labs", Icons.Default.Science),
        TopTab(AppRoutes.MORE_HUB, "More", Icons.Default.Apps),
    )
    val isTopLevel = topTabs.any { it.route == currentRoute }

    fun navigateToRoute(route: String) {
        if (topTabs.any { it.route == route }) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            navController.navigate(route) { launchSingleTop = true }
        }
    }

    ProvideAvatarMotionCapture(
        cameraRequested = cameraMotionRequested,
        onCameraRequestedChange = { cameraMotionRequested = it },
    ) {
    CompositionLocalProvider(LocalMentorConfig provides mentorConfig) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    navigationIcon = {
                        if (!isTopLevel) {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier.testTag("top_back_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Navigate back")
                            }
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = when (currentRoute) {
                                    AppRoutes.HOME -> "ARISEN"
                                    AppRoutes.MENTOR -> "AI Mentor Studio"
                                    AppRoutes.EXAMS -> "Exam Intelligence"
                                    AppRoutes.STEM_HUB -> "STEM & AI Labs"
                                    AppRoutes.MORE_HUB -> "Campus, Career & More"
                                    AppRoutes.PROFILE -> "Student Profile"
                                    AppRoutes.STUDY_PLANNER -> "Study Planner"
                                    AppRoutes.CODING_TUTOR -> "AI Coding Tutor"
                                    AppRoutes.SCIENCE_LAB -> "Virtual Science Lab"
                                    AppRoutes.MATH_LAB -> "Mathematics Lab"
                                    AppRoutes.LANGUAGE_CENTRE -> "Language Centre"
                                    AppRoutes.COMPETITIVE -> "Competitive Prep"
                                    AppRoutes.COLLEGES -> "College & Univ Hub"
                                    AppRoutes.LIBRARY -> "Digital Library"
                                    AppRoutes.RESEARCH -> "Project & Research"
                                    AppRoutes.CAREER -> "Career Guidance"
                                    AppRoutes.DEPARTMENTS -> "14 AI Departments"
                                    AppRoutes.EMPLOYMENT -> "Employment & Job Alerts"
                                    else -> "ARISEN"
                                },
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "Mentor: ${mentorConfig.mentorName} • ${mentorConfig.personality}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    },
                    actions = {
                        val activeAvatarPreset = AcademicCatalogs.mentorAvatars.find { it.id == mentorConfig.avatarId }
                            ?: AcademicCatalogs.mentorAvatars.first()
                        val customMentorKey = AvatarImageStore.mentorSlotPhotoKey(mentorConfig.userId, mentorConfig.avatarId)
                        IconButton(
                            onClick = { navigateToRoute(AppRoutes.MENTOR) },
                            modifier = Modifier.testTag("top_mentor_avatar_button"),
                        ) {
                            HolographicMentorAvatar(
                                customPhotoKey = customMentorKey,
                                fallbackResId = activeAvatarPreset.drawableRes,
                                contentDescription = mentorConfig.mentorName,
                                visualMode = mentorConfig.visualMode,
                                outfitTheme = mentorConfig.outfitTheme,
                                compact = true,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                        IconButton(
                            onClick = { navigateToRoute(AppRoutes.PROFILE) },
                            modifier = Modifier.testTag("top_profile_button"),
                        ) {
                            Icon(Icons.Default.Person, contentDescription = "Student Profile")
                        }
                    },
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        topTabs.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = { navigateToRoute(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        topTabs.forEach { tab ->
                            NavigationRailItem(
                                selected = currentRoute == tab.route,
                                onClick = { navigateToRoute(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoutes.HOME,
                        enterTransition = { EnterTransition.None },
                        exitTransition = { ExitTransition.None },
                        popEnterTransition = { EnterTransition.None },
                        popExitTransition = { ExitTransition.None },
                    ) {
                        composable(AppRoutes.HOME) {
                            HomeDashboardScreen(
                                profile = profile,
                                mentorConfig = mentorConfig,
                                tasks = tasks,
                                completedTopicsCount = syllabus.count { it.completed },
                                onNavigate = { navigateToRoute(it) },
                                onToggleTask = { studentViewModel.toggleTask(it) },
                                showExtendedSections = homeExtendedReady,
                            )
                        }
                        composable(AppRoutes.MENTOR) {
                            MentorStudioScreen(
                                profile = profile,
                                mentorConfig = mentorConfig,
                                chatHistory = chatHistory,
                                replyState = replyState,
                                onSaveMentorConfig = { studentViewModel.saveMentorConfig(it) },
                                onLiveUpdateMentorConfig = { studentViewModel.applyMentorConfigLive(it) },
                                onSendMessage = { mentorViewModel.sendMessage(mentorConfig, profile, it) },
                                onClearChat = { mentorViewModel.clearChat() },
                                onSaveReplyToLibrary = { text ->
                                    studentViewModel.saveStudyArtifact(
                                        type = "MENTOR_NOTE",
                                        title = "${mentorConfig.mentorName} Guidance Note",
                                        subject = profile?.classOrCourse ?: "General",
                                        summary = text.take(160),
                                        content = text,
                                    )
                                },
                            )
                        }
                        composable(AppRoutes.EXAMS) {
                            ExamIntelligenceScreen(
                                profile = profile,
                                mentorConfig = mentorConfig,
                                syllabusProgress = syllabus,
                                answerState = answerState,
                                paperState = paperState,
                                pyqState = pyqState,
                                quizState = quizState,
                                onOpenMentor = { navigateToRoute(AppRoutes.MENTOR) },
                                onToggleChapter = { b, s, c, comp -> studentViewModel.toggleTopicCompletion(b, s, c, comp) },
                                onGenerateAnswer = { b, s, t, m, simp, diag ->
                                    aiToolsViewModel.generateExamAnswer(b, s, t, m, simp, diag, mentorConfig)
                                },
                                onGeneratePaper = { b, s, ch, tm, dur, d, ic -> aiToolsViewModel.generateQuestionPaper(b, s, ch, tm, dur, d, ic, mentorConfig) },
                                onAnalyzePyq = { b, s, f -> aiToolsViewModel.analyzePreviousPapers(b, s, f, mentorConfig) },
                                onGenerateQuiz = { s, t, e, d -> aiToolsViewModel.generateQuiz(s, t, e, d, mentorConfig = mentorConfig) },
                                onQuizCompletedXp = { studentViewModel.awardQuizXp(it) },
                                onSaveArtifact = { type, title, subj, sum, cont, tag ->
                                    studentViewModel.saveStudyArtifact(type, title, subj, sum, cont, tag)
                                },
                                initialTab = examInitialTab,
                                onConsumeInitialTab = { examInitialTab = 0 },
                            )
                        }
                        composable(AppRoutes.STEM_HUB) {
                            LabsHubScreen(
                                mentorConfig = mentorConfig,
                                onOpenMentor = { navigateToRoute(AppRoutes.MENTOR) },
                                onNavigateLab = { navigateToRoute(it) },
                                onLaunchPractical = { target ->
                                    pendingLabTarget = target
                                    navigateToRoute(target.route)
                                },
                            )
                        }
                        composable(AppRoutes.MORE_HUB) {
                            HubLauncherScreen(
                                mentorConfig = mentorConfig,
                                onOpenMentor = { navigateToRoute(AppRoutes.MENTOR) },
                                title = "Campus, Career & More",
                                subtitle = "All academic departments, college hubs, library, research & job centres.",
                                items = listOf(
                                    HubMenuCard("Study Planner & Tasks", "AI schedules, deadlines & XP streaks", AppRoutes.STUDY_PLANNER, Icons.Default.CalendarMonth),
                                    HubMenuCard("Competitive Exam Centre", "JEE, NEET, UPSC, SSC, GATE & CUET", AppRoutes.COMPETITIVE, Icons.Default.EmojiEvents),
                                    HubMenuCard("College & University Hub", "Directories, courses, fees & attendance", AppRoutes.COLLEGES, Icons.Default.AccountBalance),
                                    HubMenuCard("Digital Library", "Open textbooks, saved notes & papers", AppRoutes.LIBRARY, Icons.AutoMirrored.Filled.LibraryBooks),
                                    HubMenuCard("Project & Research Studio", "School to PhD projects & methodology", AppRoutes.RESEARCH, Icons.Default.RocketLaunch),
                                    HubMenuCard("Career Guidance", "Skills roadmap & qualification paths", AppRoutes.CAREER, Icons.Default.Work),
                                    HubMenuCard("14 AI Departments", "167 specialized disciplines & labs", AppRoutes.DEPARTMENTS, Icons.Default.AccountTree),
                                    HubMenuCard("Employment & Job Alerts", "Official portals, resume, scam check & alerts", AppRoutes.EMPLOYMENT, Icons.Default.Work),
                                    HubMenuCard("Student Profile & Account", "Photo, academic info & theme", AppRoutes.PROFILE, Icons.Default.Person),
                                ),
                                onNavigate = { navigateToRoute(it) },
                            )
                        }
                        composable(AppRoutes.PROFILE) {
                            ProfileScreen(
                                profile = profile,
                                currentUserId = currentUserId,
                                darkThemeEnabled = darkThemeEnabled,
                                onToggleDarkTheme = onToggleDarkTheme,
                                onSaveProfile = { studentViewModel.saveProfile(it) },
                                mentorConfig = mentorConfig,
                                onOpenMentorStudio = { navigateToRoute(AppRoutes.MENTOR) },
                            )
                        }
                        composable(AppRoutes.STUDY_PLANNER) {
                            StudyPlannerScreen(
                                profile = profile,
                                mentorConfig = mentorConfig,
                                tasks = tasks,
                                planState = planState,
                                onOpenMentor = { navigateToRoute(AppRoutes.MENTOR) },
                                onGeneratePlan = { g, h, hor -> studentViewModel.generateAiStudyPlan(profile, g, h, hor, mentorConfig) },
                                onAddTask = { t, s, c, p, d, due, rem, xp -> studentViewModel.addTask(t, s, c, p, d, due, rem, xp) },
                                onToggleTask = { studentViewModel.toggleTask(it) },
                                onDeleteTask = { studentViewModel.deleteTask(it) },
                            )
                        }
                        composable(AppRoutes.CODING_TUTOR) {
                            CodingTutorScreen(
                                mentorConfig = mentorConfig,
                                codingState = codingState,
                                onOpenMentor = { navigateToRoute(AppRoutes.MENTOR) },
                                onRunCodingAssistant = { l, m, lv, code ->
                                    aiToolsViewModel.runCodingAssistant(l, m, lv, code, mentorConfig)
                                },
                                onSaveArtifact = { type, title, subj, sum, cont, tag ->
                                    studentViewModel.saveStudyArtifact(type, title, subj, sum, cont, tag)
                                },
                                launchTarget = pendingLabTarget?.takeIf { it.route == AppRoutes.CODING_TUTOR },
                                onConsumeLaunchTarget = { pendingLabTarget = null },
                                currentUserId = currentUserId,
                            )
                        }
                        composable(AppRoutes.SCIENCE_LAB) {
                            ScienceLabScreen(
                                mentorConfig = mentorConfig,
                                onOpenMentor = { navigateToRoute(AppRoutes.MENTOR) },
                                launchTarget = pendingLabTarget?.takeIf { it.route == AppRoutes.SCIENCE_LAB },
                                onConsumeLaunchTarget = { pendingLabTarget = null },
                                labExperimentState = labExperimentState,
                                onRunUnlimitedLab = { disc, era, top, par ->
                                    aiToolsViewModel.runUnlimitedLabExperiment(disc, era, top, par, mentorConfig)
                                },
                                onSaveArtifact = { type, title, subj, sum, cont, tag ->
                                    studentViewModel.saveStudyArtifact(type, title, subj, sum, cont, tag)
                                },
                            )
                        }
                        composable(AppRoutes.MATH_LAB) {
                            MathLabScreen(
                                mentorConfig = mentorConfig,
                                mathState = mathState,
                                onOpenMentor = { navigateToRoute(AppRoutes.MENTOR) },
                                onSolveMath = { t, p -> aiToolsViewModel.solveMathProblem(t, p, mentorConfig) },
                                launchTarget = pendingLabTarget?.takeIf { it.route == AppRoutes.MATH_LAB },
                                onConsumeLaunchTarget = { pendingLabTarget = null },
                            )
                        }
                        composable(AppRoutes.LANGUAGE_CENTRE) {
                            LanguageCentreScreen(
                                mentorConfig = mentorConfig,
                                languageState = languageState,
                                onOpenMentor = { navigateToRoute(AppRoutes.MENTOR) },
                                onRunPractice = { lang, mode, prof, inp ->
                                    aiToolsViewModel.runLanguagePractice(lang, mode, prof, inp, mentorConfig)
                                },
                                launchTarget = pendingLabTarget?.takeIf { it.route == AppRoutes.LANGUAGE_CENTRE },
                                onConsumeLaunchTarget = { pendingLabTarget = null },
                            )
                        }
                        composable(AppRoutes.COMPETITIVE) {
                            CompetitivePrepScreen(
                                mentorConfig = mentorConfig,
                                onOpenMentor = { navigateToRoute(AppRoutes.MENTOR) },
                                onLaunchMockQuiz = { examName, subj ->
                                    aiToolsViewModel.generateQuiz(subj, examName, examName, "Exam Level", mentorConfig = mentorConfig)
                                    examInitialTab = 3
                                    navigateToRoute(AppRoutes.EXAMS)
                                },
                                onAddPrepTask = { examName ->
                                    studentViewModel.addTask(
                                        title = "Prepare $examName Syllabus & Mock Paper",
                                        subject = examName,
                                        category = "EXAM_PREP",
                                        priority = "HIGH",
                                        difficulty = "HARD",
                                        dueLabel = "This Week",
                                        reminderEnabled = true,
                                        xpReward = 40L,
                                    )
                                    navigateToRoute(AppRoutes.STUDY_PLANNER)
                                },
                            )
                        }
                        composable(AppRoutes.COLLEGES) {
                            CollegeUniversityScreen(
                                mentorConfig = mentorConfig,
                                onOpenMentor = { navigateToRoute(AppRoutes.MENTOR) },
                                onOpenAcademicPlanner = { navigateToRoute(AppRoutes.STUDY_PLANNER) },
                            )
                        }
                        composable(AppRoutes.LIBRARY) {
                            DigitalLibraryScreen(
                                mentorConfig = mentorConfig,
                                savedArtifacts = artifacts,
                                libraryState = libraryState,
                                onOpenMentor = { navigateToRoute(AppRoutes.MENTOR) },
                                onRunAssistant = { title, pass, act ->
                                    aiToolsViewModel.runLibraryAssistant(title, pass, act, mentorConfig)
                                },
                                onDeleteArtifact = { studentViewModel.deleteArtifact(it) },
                            )
                        }
                        composable(AppRoutes.RESEARCH) {
                            ResearchProjectScreen(
                                profile = profile,
                                mentorConfig = mentorConfig,
                                researchState = researchState,
                                onOpenMentor = { navigateToRoute(AppRoutes.MENTOR) },
                                onRunAssistant = { cat, lvl, m, top ->
                                    aiToolsViewModel.runProjectAndResearchAssistant(cat, lvl, m, top, mentorConfig)
                                },
                                onSaveArtifact = { type, title, subj, sum, cont, tag ->
                                    studentViewModel.saveStudyArtifact(type, title, subj, sum, cont, tag)
                                },
                            )
                        }
                        composable(AppRoutes.CAREER) {
                            CareerGuidanceScreen(
                                profile = profile,
                                mentorConfig = mentorConfig,
                                careerState = careerState,
                                onOpenMentor = { navigateToRoute(AppRoutes.MENTOR) },
                                onGenerateCareer = { q, i, s, r -> aiToolsViewModel.generateCareerRoadmap(q, i, s, r, mentorConfig) },
                                onSaveArtifact = { type, title, subj, sum, cont, tag ->
                                    studentViewModel.saveStudyArtifact(type, title, subj, sum, cont, tag)
                                },
                            )
                        }
                        composable(AppRoutes.DEPARTMENTS) {
                            DepartmentsScreen(
                                profile = profile,
                                mentorConfig = mentorConfig,
                                departmentState = departmentState,
                                onOpenMentor = { navigateToRoute(AppRoutes.MENTOR) },
                                onRunDepartmentCoach = { deptName, discName, mode, promptText, accessible ->
                                    aiToolsViewModel.runDepartmentCoach(
                                        departmentName = deptName,
                                        disciplineName = discName,
                                        mode = mode,
                                        userPrompt = promptText,
                                        accessibleReading = accessible,
                                        profile = profile,
                                        mentorConfig = mentorConfig,
                                    )
                                },
                                onSaveArtifact = { type, title, subj, sum, cont, tag ->
                                    studentViewModel.saveStudyArtifact(type, title, subj, sum, cont, tag)
                                },
                            )
                        }
                        composable(AppRoutes.EMPLOYMENT) {
                            EmploymentHubScreen(
                                profile = profile,
                                mentorConfig = mentorConfig,
                                notices = empNotices,
                                prefs = empPrefs,
                                parsedNoticeState = parsedNoticeState,
                                coachState = empCoachState,
                                scamAuditState = scamAuditState,
                                translationState = translationState,
                                onOpenMentor = { navigateToRoute(AppRoutes.MENTOR) },
                                onParseNotice = { raw, lang -> employmentViewModel.parseNotice(raw, lang) },
                                onSaveParsedNotice = { parsed -> employmentViewModel.saveParsedNoticeToTracker(parsed) },
                                onBookmarkPortal = { portal -> employmentViewModel.bookmarkOfficialPortal(portal) },
                                onToggleNoticeBookmark = { notice -> employmentViewModel.toggleBookmark(notice) },
                                onUpdateNoticeStage = { id, stage -> employmentViewModel.updateStage(id, stage) },
                                onDeleteNotice = { id -> employmentViewModel.deleteNotice(id) },
                                onSavePrefs = { cfg -> employmentViewModel.savePreferences(cfg) },
                                onRunJobMatcher = { cfg, age, focus ->
                                    employmentViewModel.runJobMatchingAndGuidance(cfg, profile, age, focus, mentorConfig)
                                },
                                onRunResumeTool = { mode, role, summary, lang ->
                                    employmentViewModel.runResumeAndInterviewCoach(mode, role, summary, lang, mentorConfig)
                                },
                                onRunSkillCoach = { track, lvl, goal, lang ->
                                    employmentViewModel.runSkillDevelopmentCoach(track.title, lvl, lang, goal, mentorConfig)
                                },
                                onRunBusinessCoach = { idea, budget, inc, lang ->
                                    employmentViewModel.runFreelanceAndStartupCoach(idea, budget, inc, lang, mentorConfig)
                                },
                                onRunEmployeeGrowth = { role, exp, goal, lang ->
                                    employmentViewModel.runEmployeeCareerGrowthCoach(role, exp, goal, lang, mentorConfig)
                                },
                                onTranslateNotice = { text, lang ->
                                    employmentViewModel.translateAndSimplifyNotice(text, lang, mentorConfig)
                                },
                                onAuditScam = { text, lang ->
                                    employmentViewModel.auditJobScamRisk(text, lang, mentorConfig)
                                },
                                onSaveToLibrary = { title, subj, content ->
                                    studentViewModel.saveStudyArtifact(
                                        type = "EMPLOYMENT_CAREER",
                                        title = title,
                                        subject = subj,
                                        summary = content.take(180),
                                        content = content,
                                        marksTag = "Career",
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
    }
    }
}

@Composable
internal fun LabsHubScreen(
    mentorConfig: MentorConfig,
    onOpenMentor: () -> Unit,
    onNavigateLab: (String) -> Unit,
    onLaunchPractical: (LabLaunchTarget) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("All") }

    val subjects = UniversalLabCatalog.labDisciplines
    val labCards = remember {
        listOf(
            HubMenuCard("AI Coding Tutor & Projects", "15+ Languages, DSA, Turing & Systems Sandbox", AppRoutes.CODING_TUTOR, Icons.Default.Code),
            HubMenuCard("Virtual Science Laboratory", "118 Elements, 6 Live Physics Sims, Bio & Unlimited History Lab", AppRoutes.SCIENCE_LAB, Icons.Default.Science),
            HubMenuCard("Mathematics Laboratory", "8 Function Families, Monte Carlo Pi & Theorem Solver", AppRoutes.MATH_LAB, Icons.Default.Functions),
            HubMenuCard("Language Learning Centre", "14 Indian & 8 Global Languages with Voice", AppRoutes.LANGUAGE_CENTRE, Icons.Default.Translate),
        )
    }

    val q = searchQuery.trim()
    val filteredLabCards = remember(q, selectedSubject, labCards) {
        labCards.filter { card ->
            val subjectOk = when (selectedSubject) {
                "All" -> true
                "Physics", "Chemistry", "Biology", "Astronomy & Space", "Earth & Climate", "Engineering & Robotics" ->
                    card.route == AppRoutes.SCIENCE_LAB
                "Mathematics" -> card.route == AppRoutes.MATH_LAB
                "Computer Science" -> card.route == AppRoutes.CODING_TUTOR
                "Languages" -> card.route == AppRoutes.LANGUAGE_CENTRE
                else -> true
            }
            val queryOk = q.isBlank() ||
                card.title.contains(q, ignoreCase = true) ||
                card.subtitle.contains(q, ignoreCase = true)
            subjectOk && queryOk
        }
    }

    val filteredPracticals = remember(q, selectedSubject) {
        AcademicCatalogs.labPracticals.filter { entry ->
            val subjectOk = selectedSubject == "All" || entry.subject.equals(selectedSubject, ignoreCase = true)
            val queryOk = q.isBlank() ||
                entry.title.contains(q, ignoreCase = true) ||
                entry.subject.contains(q, ignoreCase = true) ||
                entry.labName.contains(q, ignoreCase = true) ||
                entry.description.contains(q, ignoreCase = true) ||
                entry.keywords.contains(q, ignoreCase = true)
            subjectOk && queryOk
        }
    }

    val filteredHistorical = remember(q, selectedSubject) {
        UniversalLabCatalog.historicalArchive.filter { entry ->
            val subjectOk = selectedSubject == "All" || entry.discipline.equals(selectedSubject, ignoreCase = true)
            val queryOk = q.isBlank() ||
                entry.title.contains(q, ignoreCase = true) ||
                entry.pioneerAndYear.contains(q, ignoreCase = true) ||
                entry.discipline.contains(q, ignoreCase = true) ||
                entry.era.contains(q, ignoreCase = true) ||
                entry.description.contains(q, ignoreCase = true) ||
                entry.keywords.contains(q, ignoreCase = true)
            subjectOk && queryOk
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("labs_hub_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ActiveMentorBanner(
                mentorConfig = mentorConfig,
                contextLabel = "Lab Guide",
                onOpenMentorStudio = onOpenMentor,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("STEM, Coding & Language Labs", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search any lab or scientific experiment...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear labs search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("labs_hub_search_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(subjects) { subj ->
                    FilterChip(
                        selected = selectedSubject == subj,
                        onClick = { selectedSubject = subj },
                        label = { Text(subj) },
                        modifier = Modifier.testTag("labs_filter_chip_$subj"),
                    )
                }
            }
        }

        if (filteredLabCards.isNotEmpty()) {
            item {
                Text("4 Core Laboratories", style = MaterialTheme.typography.titleMedium)
            }
            items(filteredLabCards, key = { it.route }) { card ->
                Card(
                    onClick = { onNavigateLab(card.route) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium)
                        .testTag("hub_card_${card.route}"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(card.icon, contentDescription = card.title, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(card.title, style = MaterialTheme.typography.titleMedium)
                            Text(card.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (q.isNotBlank()) {
            item {
                val dyn = UniversalLabCatalog.buildDynamicPractical(q, selectedSubject)
                Card(
                    onClick = {
                        onLaunchPractical(
                            LabLaunchTarget(
                                route = dyn.targetRoute,
                                subTabIndex = dyn.subTabIndex,
                                presetKey = dyn.presetKey,
                            ),
                        )
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.secondary, MaterialTheme.shapes.medium)
                        .testTag("launch_unlimited_practical_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Generate Unlimited AI Practical: \"$q\"", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${dyn.discipline} • Full laws, apparatus, observation table & viva",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Launch unlimited experiment")
                    }
                }
            }
        }

        if (filteredPracticals.isNotEmpty()) {
            item {
                Text(
                    "Subject Practicals (${filteredPracticals.size})",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(filteredPracticals, key = { it.id }) { entry ->
                Card(
                    onClick = {
                        onLaunchPractical(
                            LabLaunchTarget(
                                route = entry.targetRoute,
                                subTabIndex = entry.subTabIndex,
                                presetKey = entry.presetKey,
                            ),
                        )
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), MaterialTheme.shapes.medium)
                        .testTag("practical_card_${entry.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(entry.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${entry.subject} • ${entry.labName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Text(
                                entry.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open ${entry.title}", tint = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }

        if (filteredHistorical.isNotEmpty()) {
            item {
                Text(
                    "Science Discovery Archive (${filteredHistorical.size})",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(filteredHistorical, key = { it.id }) { entry ->
                Card(
                    onClick = {
                        onLaunchPractical(
                            LabLaunchTarget(
                                route = entry.targetRoute,
                                subTabIndex = entry.subTabIndex,
                                presetKey = entry.presetKey.ifBlank { "CUSTOM:${entry.title}" },
                            ),
                        )
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), MaterialTheme.shapes.medium)
                        .testTag("hist_practical_card_${entry.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(entry.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${entry.pioneerAndYear} • ${entry.discipline}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Text(
                                entry.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open ${entry.title}", tint = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun HubLauncherScreen(
    mentorConfig: MentorConfig,
    onOpenMentor: () -> Unit,
    title: String,
    subtitle: String,
    items: List<HubMenuCard>,
    onNavigate: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ActiveMentorBanner(
                mentorConfig = mentorConfig,
                contextLabel = "Guide",
                onOpenMentorStudio = onOpenMentor,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(items, key = { it.route }) { card ->
            Card(
                onClick = { onNavigate(card.route) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium)
                    .testTag("hub_card_${card.route}"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(card.icon, contentDescription = card.title, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(card.title, style = MaterialTheme.typography.titleMedium)
                        Text(card.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
