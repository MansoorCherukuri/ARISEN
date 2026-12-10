package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.core.AvatarImageStore
import com.example.core.GlobalMentorStore
import com.example.core.MentorPromptBuilder
import com.example.core.UiState
import com.example.data.AcademicCatalogs
import com.example.data.EmploymentAlertConfig
import com.example.data.EmploymentCatalog
import com.example.data.EmploymentPillar
import com.example.data.LabLaunchTarget
import com.example.data.MentorConfig
import com.example.data.SpecializedDepartmentsCatalog
import com.example.data.TrackedJobNotice
import com.example.data.UniversalLabCatalog
import com.example.ui.screens.CodingTutorScreen
import com.example.ui.screens.DepartmentsScreen
import com.example.ui.screens.EmploymentHubScreen
import com.example.ui.screens.ExamIntelligenceScreen
import com.example.ui.screens.LabsHubScreen
import com.example.ui.screens.LanguageCentreScreen
import com.example.ui.screens.MathLabScreen
import com.example.ui.screens.MentorStudioScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ScienceLabScreen
import com.example.ui.screens.evaluateMathFunction
import com.example.ui.screens.evaluateUniversalMathCurve
import com.example.ui.theme.AiBlockTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiBlockAppTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testMentor = MentorConfig(
        userId = "test_uid",
        mentorName = "Itachi",
        avatarId = "tribute_itachi",
        personality = "Analytical Teacher",
    )

    @Test
    fun labsHubSearchAndPracticalJumpEmitsTarget() {
        var launchedTarget: LabLaunchTarget? = null
        composeRule.setContent {
            AiBlockTheme {
                LabsHubScreen(
                    mentorConfig = testMentor,
                    onOpenMentor = {},
                    onNavigateLab = {},
                    onLaunchPractical = { launchedTarget = it },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("labs_hub_search_input").performTextInput("Prism")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("labs_hub_list").performScrollToNode(hasTestTag("practical_card_phy_optics"))
        composeRule.onNodeWithTag("practical_card_phy_optics").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertNotNull(launchedTarget)
        assertEquals("science_lab", launchedTarget?.route)
        assertEquals(0, launchedTarget?.subTabIndex)
        assertEquals("Prism Optics Refraction", launchedTarget?.presetKey)
    }

    @Test
    fun labsHubSubjectFilterShowsChemistryPracticals() {
        composeRule.setContent {
            AiBlockTheme {
                LabsHubScreen(
                    mentorConfig = testMentor,
                    onOpenMentor = {},
                    onNavigateLab = {},
                    onLaunchPractical = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("labs_filter_chip_Chemistry").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("labs_hub_list").performScrollToNode(hasTestTag("practical_card_chem_carbon"))
        composeRule.onNodeWithTag("practical_card_chem_carbon").assertIsDisplayed()
        composeRule.onNodeWithTag("labs_hub_list").performScrollToNode(hasTestTag("practical_card_chem_periodic"))
        composeRule.onNodeWithTag("practical_card_chem_periodic").assertIsDisplayed()
    }

    @Test
    fun scienceLabSearchAndBiologyExpansionWork() {
        composeRule.setContent {
            AiBlockTheme {
                ScienceLabScreen(
                    mentorConfig = testMentor,
                    onOpenMentor = {},
                    launchTarget = LabLaunchTarget(
                        route = "science_lab",
                        subTabIndex = 1,
                        presetKey = "20",
                    ),
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Shell Configuration: 2 - 8 - 8 - 2").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("science_lab_search_input").performTextInput("DNA")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("science_quick_jump_bio_dna").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("bio_practical_Molecular Genetics & DNA Replication").assertIsDisplayed()
    }

    @Test
    fun mathLabNegativeFrequencyEvaluatesAccuratelyAndSearchFilters() {
        val expected = 1.5f * 2f * sin(-2.0f * 0.8f) + 0.5f
        val actual = evaluateMathFunction(
            isQuadratic = false,
            a = 1.5f,
            b = -2.0f,
            c = 0.5f,
            x = 0.8f,
        )
        assertEquals(expected, actual, 0.0001f)

        composeRule.setContent {
            AiBlockTheme {
                MathLabScreen(
                    mentorConfig = testMentor,
                    mathState = UiState.Idle,
                    onOpenMentor = {},
                    onSolveMath = { _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("math_lab_search_input").performTextInput("Calculus")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Calculus: Derivative Critical Points").assertIsDisplayed()
    }

    @Test
    fun codingAndLanguageLabsSupportInlineSearch() {
        composeRule.setContent {
            AiBlockTheme {
                CodingTutorScreen(
                    mentorConfig = testMentor,
                    codingState = UiState.Idle,
                    onOpenMentor = {},
                    onRunCodingAssistant = { _, _, _, _ -> },
                    onSaveArtifact = { _, _, _, _, _, _ -> },
                    launchTarget = LabLaunchTarget(route = "coding_tutor", presetKey = "Kotlin"),
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coding_language_picker_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coding_language_search_input").performTextInput("Kotlin")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coding_lang_chip_Kotlin").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("coding_lessons_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coding_search_input").performTextInput("Variables")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coding_lessons_list").performScrollToNode(hasTestTag("coding_curriculum_row"))
        composeRule.onNodeWithTag("coding_lesson_z2_variables").assertIsDisplayed()
    }

    @Test
    fun languageCentreSearchFiltersLanguages() {
        composeRule.setContent {
            AiBlockTheme {
                LanguageCentreScreen(
                    mentorConfig = testMentor,
                    languageState = UiState.Idle,
                    onOpenMentor = {},
                    onRunPractice = { _, _, _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("language_search_input").performTextInput("Japanese")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("language_chip_Japanese").assertIsDisplayed()
    }

    @Test
    fun examIntelligenceOpensDirectlyToMockQuizTabWhenRequested() {
        composeRule.setContent {
            AiBlockTheme {
                ExamIntelligenceScreen(
                    profile = null,
                    mentorConfig = testMentor,
                    syllabusProgress = emptyList(),
                    answerState = UiState.Idle,
                    paperState = UiState.Idle,
                    pyqState = UiState.Idle,
                    quizState = UiState.Idle,
                    onOpenMentor = {},
                    onToggleChapter = { _, _, _, _ -> },
                    onGenerateAnswer = { _, _, _, _, _, _ -> },
                    onGeneratePaper = { _, _, _, _, _, _, _ -> },
                    onAnalyzePyq = { _, _, _ -> },
                    onGenerateQuiz = { _, _, _, _ -> },
                    onQuizCompletedXp = {},
                    onSaveArtifact = { _, _, _, _, _, _ -> },
                    initialTab = 3,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("AI Quiz & Mock Test Centre").assertIsDisplayed()
    }

    @Test
    fun mentorStudioDisplaysClassicRealFanTributeAndPhotoUpload() {
        composeRule.setContent {
            AiBlockTheme {
                MentorStudioScreen(
                    profile = null,
                    mentorConfig = testMentor,
                    chatHistory = emptyList(),
                    replyState = UiState.Idle,
                    onSaveMentorConfig = {},
                    onSendMessage = {},
                    onClearChat = {},
                    onSaveReplyToLibrary = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mentor_customize_tab").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mentor_upload_photo_button").assertIsDisplayed()
        composeRule.onNodeWithTag("avatar_card_classic_strategist").assertIsDisplayed()
        composeRule.onNodeWithTag("mentor_avatar_row").performScrollToNode(hasTestTag("avatar_card_tribute_itachi"))
        composeRule.onNodeWithTag("avatar_card_tribute_itachi").assertIsDisplayed()
        composeRule.onNodeWithTag("mentor_avatar_row").performScrollToNode(hasTestTag("avatar_card_tribute_gojo"))
        composeRule.onNodeWithTag("avatar_card_tribute_gojo").assertIsDisplayed()
        composeRule.onNodeWithTag("mentor_customize_list").performScrollToNode(hasTestTag("mentor_name_input"))
        composeRule.onNodeWithTag("mentor_name_input").performTextInput(" Sensei")
        composeRule.waitForIdle()
    }

    @Test
    fun specializedDepartmentsCatalogAndInteractiveStudioWork() {
        assertEquals(14, SpecializedDepartmentsCatalog.departments.size)
        assertEquals(167, SpecializedDepartmentsCatalog.totalDisciplineCount)

        var invokedDept = ""
        var invokedDiscipline = ""
        composeRule.setContent {
            AiBlockTheme {
                DepartmentsScreen(
                    profile = null,
                    mentorConfig = testMentor,
                    departmentState = UiState.Idle,
                    onOpenMentor = {},
                    onRunDepartmentCoach = { dept, disc, _, _, _ ->
                        invokedDept = dept
                        invokedDiscipline = disc
                    },
                    onSaveArtifact = { _, _, _, _, _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("departments_search_input").performTextInput("Moot Court")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("matched_discipline_law_moot").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("department_detail_list").performScrollToNode(hasTestTag("department_generate_button"))
        composeRule.onNodeWithTag("department_generate_button").performClick()
        composeRule.waitForIdle()

        assertEquals("AI Law and Legal Education Department", invokedDept)
        assertEquals("AI Moot Court Training", invokedDiscipline)
    }

    @Test
    fun profileScreenShowsMyPicturePickerCard() {
        composeRule.setContent {
            AiBlockTheme {
                ProfileScreen(
                    profile = null,
                    currentUserId = "test_uid",
                    darkThemeEnabled = true,
                    onToggleDarkTheme = {},
                    onSaveProfile = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_upload_photo_button").assertIsDisplayed()
    }

    @Test
    fun prabhasAndStarkSlotsHaveExactNamesAndDistinctPhotoKeys() {
        val prabhasPreset = AcademicCatalogs.mentorAvatars.find { it.id == "tribute_prabhas" }
        val starkPreset = AcademicCatalogs.mentorAvatars.find { it.id == "tribute_rdj" }
        assertNotNull(prabhasPreset)
        assertNotNull(starkPreset)
        assertEquals("prabhas", prabhasPreset?.defaultName)
        assertEquals("STARK", starkPreset?.defaultName)

        val prabhasKey = AvatarImageStore.mentorSlotPhotoKey("uid_1", "tribute_prabhas")
        val starkKey = AvatarImageStore.mentorSlotPhotoKey("uid_1", "tribute_rdj")
        assertNotEquals(prabhasKey, starkKey)

        composeRule.setContent {
            AiBlockTheme {
                MentorStudioScreen(
                    profile = null,
                    mentorConfig = testMentor,
                    chatHistory = emptyList(),
                    replyState = UiState.Idle,
                    onSaveMentorConfig = {},
                    onSendMessage = {},
                    onClearChat = {},
                    onSaveReplyToLibrary = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mentor_customize_tab").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mentor_avatar_row").performScrollToNode(hasTestTag("avatar_card_tribute_prabhas"))
        composeRule.onNodeWithTag("avatar_card_tribute_prabhas").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Attach Photo to prabhas").assertIsDisplayed()

        composeRule.onNodeWithTag("mentor_avatar_row").performScrollToNode(hasTestTag("avatar_card_tribute_rdj"))
        composeRule.onNodeWithTag("avatar_card_tribute_rdj").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Attach Photo to STARK").assertIsDisplayed()
    }

    @Test
    fun employmentHubCoversAll18SectionsPillarsFiltersAndExpiredSplit() {
        assertEquals(18, EmploymentCatalog.allSections.size)
        assertEquals(4, EmploymentPillar.entries.size)
        assertTrue(EmploymentCatalog.officialPortals.all { it.officialUrl.startsWith("https://") })

        val now = System.currentTimeMillis()
        val notices = listOf(
            TrackedJobNotice(
                id = "active_1",
                userId = "uid_1",
                companyOrDept = "SSC",
                postName = "Junior Technician Active",
                sector = "Central Government",
                qualifications = "10th-pass, ITI",
                location = "India",
                workMode = "Full-Time",
                lastDate = "2030-01-01",
                deadlineEpochMs = now + 86_400_000L * 30,
                sourceName = "User-Submitted Notice",
                verificationStatus = "UNVERIFIED_USER_INPUT",
                stage = "SAVED",
            ),
            TrackedJobNotice(
                id = "expired_1",
                userId = "uid_1",
                companyOrDept = "RRB",
                postName = "Closed Clerk Drive",
                sector = "Railways",
                qualifications = "12th-pass",
                location = "India",
                workMode = "Full-Time",
                lastDate = "2020-01-01",
                deadlineEpochMs = now - 86_400_000L * 30,
                sourceName = "User-Submitted Notice",
                verificationStatus = "UNVERIFIED_USER_INPUT",
                stage = "SAVED",
            ),
        )

        var scamAudited = ""
        composeRule.setContent {
            AiBlockTheme {
                EmploymentHubScreen(
                    profile = null,
                    mentorConfig = testMentor,
                    notices = notices,
                    prefs = EmploymentAlertConfig(userId = "uid_1"),
                    parsedNoticeState = UiState.Idle,
                    coachState = UiState.Idle,
                    scamAuditState = UiState.Idle,
                    translationState = UiState.Idle,
                    onOpenMentor = {},
                    onParseNotice = { _, _ -> },
                    onSaveParsedNotice = {},
                    onBookmarkPortal = {},
                    onToggleNoticeBookmark = {},
                    onUpdateNoticeStage = { _, _ -> },
                    onDeleteNotice = {},
                    onSavePrefs = {},
                    onRunJobMatcher = { _, _, _ -> },
                    onRunResumeTool = { _, _, _, _ -> },
                    onRunSkillCoach = { _, _, _, _ -> },
                    onRunBusinessCoach = { _, _, _, _ -> },
                    onRunEmployeeGrowth = { _, _, _, _ -> },
                    onTranslateNotice = { _, _ -> },
                    onAuditScam = { txt, _ -> scamAudited = txt },
                    onSaveToLibrary = { _, _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()

        // Navigate into Government Jobs dedicated section
        composeRule.onNodeWithTag("employment_hub_list").performScrollToNode(hasTestTag("emp_section_card_govt_jobs"))
        composeRule.onNodeWithTag("emp_section_card_govt_jobs").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("employment_hub_list").performScrollToNode(hasTestTag("portal_card_ssc_india"))
        composeRule.onNodeWithTag("portal_card_ssc_india").assertIsDisplayed()

        // Switch to Alerts & Safety pillar -> active vs expired separation & unverified label
        composeRule.onNodeWithTag("employment_pillar_tab_alerts_safety").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("emp_section_card_notifications_alerts").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Active Tracked Notices (1)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Expired Job Notifications Archive (1)").performScrollTo().assertIsDisplayed()

        // Open Scam Verification section
        composeRule.onNodeWithTag("emp_section_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("emp_section_card_scam_verification").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scam_check_input").performTextInput("Pay Rs 1500 registration fee via UPI")
        composeRule.onNodeWithTag("run_scam_audit_button").performClick()
        composeRule.waitForIdle()
        assertEquals("Pay Rs 1500 registration fee via UPI", scamAudited)
    }

    @Test
    fun mainActivityLaunchesAndAuthScreenRendersCleanly() {
        val scenario = androidx.test.core.app.ActivityScenario.launch(MainActivity::class.java)
        scenario.use { actScenario ->
            actScenario.onActivity { activity ->
                assertNotNull(activity.window)
            }
        }
    }

    @Test
    fun avatarImageStoreCachesExistenceLookup() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val key = "cache_test_key"
        val file = AvatarImageStore.peekPhotoFile(context, key)
        if (file.exists()) file.delete()
        kotlinx.coroutines.runBlocking {
            AvatarImageStore.clearPhoto(context, key)
        }
        assertTrue(!AvatarImageStore.hasPhoto(context, key))
    }

    @Test
    fun motionCaptureMathAndVoicePulseWork() {
        assertEquals(18f, com.example.core.MotionMath.clampTilt(42f))
        assertEquals(-18f, com.example.core.MotionMath.clampTilt(-99f))
        val (yawLeft, _) = com.example.core.MotionMath.normalizeFaceCenter(
            faceMidX = 10f,
            faceMidY = 60f,
            frameWidth = 160,
            frameHeight = 120,
            mirrored = true,
        )
        assertTrue(yawLeft > 5f)
        assertTrue(com.example.core.MotionMath.isHolographicMode("Holographic Aura"))
        assertTrue(com.example.core.MotionMath.isHolographicMode("Holographic + Cam"))
        assertTrue(!com.example.core.MotionMath.isHolographicMode("2D Portrait Frame"))

        com.example.core.VoicePulseBus.setSpeaking(true)
        assertTrue(com.example.core.VoicePulseBus.amplitude.value > 0.5f)
        com.example.core.VoicePulseBus.setMicAmplitude(0.85f)
        assertEquals(0.85f, com.example.core.VoicePulseBus.amplitude.value, 0.01f)
        com.example.core.VoicePulseBus.reset()
        assertEquals(0f, com.example.core.VoicePulseBus.amplitude.value, 0.001f)
    }

    @Test
    fun holographicAvatarsRenderAcrossHomeBannerAndMentorStudio() {
        composeRule.setContent {
            AiBlockTheme {
                com.example.core.ProvideAvatarMotionCapture(
                    cameraRequested = false,
                    onCameraRequestedChange = {},
                ) {
                    androidx.compose.foundation.layout.Column {
                        com.example.ui.components.ActiveMentorBanner(
                            mentorConfig = testMentor,
                            contextLabel = "Holographic Test",
                            onOpenMentorStudio = {},
                        )
                        MentorStudioScreen(
                            profile = null,
                            mentorConfig = testMentor,
                            chatHistory = emptyList(),
                            replyState = UiState.Idle,
                            onSaveMentorConfig = {},
                            onSendMessage = {},
                            onClearChat = {},
                            onSaveReplyToLibrary = {},
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("active_mentor_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("mentor_chat_holographic_avatar").assertIsDisplayed()
        composeRule.onNodeWithTag("mentor_motion_telemetry_label").assertIsDisplayed()
        composeRule.onNodeWithTag("mentor_chat_cam_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("mentor_chat_recenter_button").assertIsDisplayed()

        composeRule.onNodeWithTag("mentor_customize_tab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mentor_studio_holographic_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("mentor_studio_camera_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("mentor_studio_recenter_button").assertIsDisplayed()
    }

    @Test
    fun mentorCustomizationPropagatesLiveAcrossAllSections() {
        var latestLiveConfig: MentorConfig? = null
        composeRule.setContent {
            val activeMentorState = androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableStateOf(testMentor)
            }
            AiBlockTheme {
                com.example.core.ProvideAvatarMotionCapture(
                    cameraRequested = false,
                    onCameraRequestedChange = {},
                ) {
                    androidx.compose.foundation.layout.Column {
                        com.example.ui.components.ActiveMentorBanner(
                            mentorConfig = activeMentorState.value,
                            contextLabel = "Other Section",
                            onOpenMentorStudio = {},
                        )
                        MentorStudioScreen(
                            profile = null,
                            mentorConfig = activeMentorState.value,
                            chatHistory = emptyList(),
                            replyState = UiState.Idle,
                            onSaveMentorConfig = { activeMentorState.value = it },
                            onLiveUpdateMentorConfig = {
                                latestLiveConfig = it
                                activeMentorState.value = it
                            },
                            onSendMessage = {},
                            onClearChat = {},
                            onSaveReplyToLibrary = {},
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Switch to Customize Mentor tab and pick STARK + 3D Studio Render + Amber Gold Crest without pressing Save
        composeRule.onNodeWithTag("mentor_customize_tab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mentor_customize_list").performScrollToNode(hasTestTag("mentor_avatar_row"))
        composeRule.onNodeWithTag("mentor_avatar_row").performScrollToNode(hasTestTag("avatar_card_tribute_rdj"))
        composeRule.onNodeWithTag("avatar_card_tribute_rdj").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals("tribute_rdj", latestLiveConfig?.avatarId)

        composeRule.onNodeWithTag("mentor_customize_list").performScrollToNode(hasTestTag("visual_mode_chip_3D Studio Render"))
        composeRule.onNodeWithTag("visual_mode_chip_3D Studio Render").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Amber Gold Crest").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertNotNull(latestLiveConfig)
        assertEquals("tribute_rdj", latestLiveConfig?.avatarId)
        assertEquals("STARK", latestLiveConfig?.mentorName)
        assertEquals("3D Studio Render", latestLiveConfig?.visualMode)
        assertEquals("Amber Gold Crest", latestLiveConfig?.outfitTheme)

        // Banner in other sections immediately reflects the updated mentor name and outfit theme
        composeRule.onNodeWithText("STARK • Other Section").assertIsDisplayed()
        composeRule.onNodeWithText("• Amber Gold Crest)", substring = true).assertIsDisplayed()
    }

    @Test
    fun universalChemistryLabCoversAll118ElementsAndBohrShells() {
        assertEquals(118, UniversalLabCatalog.allElements.size)
        assertEquals(listOf(2, 8, 8, 2), UniversalLabCatalog.electronShellsFor(20))
        assertEquals(listOf(2, 8, 18, 32, 18, 1), UniversalLabCatalog.electronShellsFor(79))
        assertEquals(listOf(2, 8, 18, 32, 32, 18, 8), UniversalLabCatalog.electronShellsFor(118))

        composeRule.setContent {
            AiBlockTheme {
                ScienceLabScreen(
                    mentorConfig = testMentor,
                    onOpenMentor = {},
                    launchTarget = LabLaunchTarget(
                        route = "science_lab",
                        subTabIndex = 1,
                        presetKey = "118",
                    ),
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Atomic Number Z = 118 (Oganesson (Og))").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Shell Configuration: 2 - 8 - 18 - 32 - 32 - 18 - 8").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun labsHubAndScienceLabSupportUnlimitedCustomPracticalsAndPhysicsSims() {
        var ranTopic = ""
        composeRule.setContent {
            val targetState = androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableStateOf<LabLaunchTarget?>(null)
            }
            AiBlockTheme {
                val activeTarget = targetState.value
                if (activeTarget == null) {
                    LabsHubScreen(
                        mentorConfig = testMentor,
                        onOpenMentor = {},
                        onNavigateLab = {},
                        onLaunchPractical = { targetState.value = it },
                    )
                } else {
                    ScienceLabScreen(
                        mentorConfig = testMentor,
                        onOpenMentor = {},
                        launchTarget = activeTarget,
                        onRunUnlimitedLab = { _, _, top, _ -> ranTopic = top },
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("labs_hub_search_input").performTextInput("Millikan Oil Drop Experiment 1909")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("labs_hub_list").performScrollToNode(hasTestTag("launch_unlimited_practical_button"))
        composeRule.onNodeWithTag("launch_unlimited_practical_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertEquals("Millikan Oil Drop Experiment 1909", ranTopic)
        composeRule.onNodeWithText("Unlimited Practicals Since the Discovery of Science").assertIsDisplayed()
    }

    @Test
    fun mathLabSupportsExpandedCurveFamiliesAndMonteCarloPi() {
        val gaussPeak = evaluateUniversalMathCurve("Gaussian Bell Curve", 1.0f, 0.0f, 0.0f, 0.0f)
        val logisticMid = evaluateUniversalMathCurve("Logistic Growth & Chaos", 1.0f, 1.0f, 0.0f, 0.0f)
        val fourierPos = evaluateUniversalMathCurve("Fourier Square Wave", 1.0f, 1.0f, 0.0f, 1.0f)
        assertEquals(2.5f, gaussPeak, 0.01f)
        assertEquals(1.5f, logisticMid, 0.01f)
        assertTrue(fourierPos > 1.0f)

        composeRule.setContent {
            AiBlockTheme {
                MathLabScreen(
                    mentorConfig = testMentor,
                    mathState = UiState.Idle,
                    onOpenMentor = {},
                    onSolveMath = { _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("math_curve_row").performScrollToNode(hasTestTag("math_curve_chip_Fourier Square Wave"))
        composeRule.onNodeWithTag("math_curve_chip_Fourier Square Wave").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("math_lab_list").performScrollToNode(hasTestTag("monte_carlo_pi_button"))
        composeRule.onNodeWithTag("monte_carlo_pi_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("math_lab_list").performScrollToNode(androidx.compose.ui.test.hasText("Monte Carlo Pi Estimate", substring = true))
        composeRule.onNodeWithText("Monte Carlo Pi Estimate", substring = true).assertIsDisplayed()
    }

    @Test
    fun globalMentorStorePersistsAndPropagatesAcrossPromptsAndProfile() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val customConfig = MentorConfig(
            userId = "sync_uid_1",
            mentorName = "STARK",
            avatarId = "tribute_rdj",
            category = "Custom Fan Tribute",
            visualMode = "Holographic + Cam",
            outfitTheme = "Amber Gold Crest",
            personality = "Witty & Genius",
            voiceStyle = "Crisp Futuristic",
            voiceSpeed = 1.25,
            voicePitch = 0.95,
            teachingDepth = "Competitive / JEE-NEET",
            explanationLength = "Concise",
            examOriented = true,
            stepByStep = true,
            languageCode = "hi-IN",
        )
        GlobalMentorStore.saveCached(context, "sync_uid_1", customConfig, pendingSync = true)
        assertTrue(GlobalMentorStore.hasPendingLocalSync(context, "sync_uid_1"))

        val reloaded = GlobalMentorStore.loadCached(context, "sync_uid_1")
        assertNotNull(reloaded)
        assertEquals("STARK", reloaded?.mentorName)
        assertEquals("Witty & Genius", reloaded?.personality)
        assertEquals("hi-IN", reloaded?.languageCode)
        assertEquals(1.25, reloaded?.voiceSpeed ?: 0.0, 0.01)

        val sysPrompt = MentorPromptBuilder.buildSystemInstruction(reloaded!!)
        assertTrue(sysPrompt.contains("STARK"))
        assertTrue(sysPrompt.contains("Witty & Genius"))
        assertTrue(sysPrompt.contains("Competitive / JEE-NEET"))
        assertTrue(sysPrompt.contains("Concise"))
        assertTrue(sysPrompt.contains("hi-IN"))

        composeRule.setContent {
            AiBlockTheme {
                ProfileScreen(
                    profile = null,
                    currentUserId = "sync_uid_1",
                    darkThemeEnabled = true,
                    onToggleDarkTheme = {},
                    onSaveProfile = {},
                    mentorConfig = reloaded,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("STARK • Synced Global AI Mentor").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun homeDashboardDisplaysFullModuleEcosystem() {
        composeRule.setContent {
            AiBlockTheme {
                com.example.ui.screens.HomeDashboardScreen(
                    profile = null,
                    mentorConfig = testMentor,
                    tasks = emptyList(),
                    completedTopicsCount = 4,
                    onNavigate = {},
                    onToggleTask = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_talk_mentor_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("module_mentor"))
        composeRule.onNodeWithTag("module_mentor").assertIsDisplayed()
        composeRule.onNodeWithTag("module_exams").assertIsDisplayed()
        composeRule.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("module_science"))
        composeRule.onNodeWithTag("module_science").assertIsDisplayed()
        composeRule.onNodeWithTag("module_math").assertIsDisplayed()
        composeRule.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("module_employment"))
        composeRule.onNodeWithTag("module_departments").assertIsDisplayed()
        composeRule.onNodeWithTag("module_employment").assertIsDisplayed()
    }

    @Test
    fun codingTutorStartsFromZeroAssessesLevelAndRunsDebugDrills() {
        assertEquals(
            com.example.core.CodingLevels.ZERO,
            com.example.core.CodingCurriculumCatalog.evaluatePlacementLevel(0, 0, 0),
        )
        assertEquals(
            com.example.core.CodingLevels.BEGINNER,
            com.example.core.CodingCurriculumCatalog.evaluatePlacementLevel(1, 1, 1),
        )
        assertEquals(
            com.example.core.CodingLevels.INTERMEDIATE,
            com.example.core.CodingCurriculumCatalog.evaluatePlacementLevel(2, 2, 2),
        )
        assertEquals(
            com.example.core.CodingLevels.ADVANCED,
            com.example.core.CodingCurriculumCatalog.evaluatePlacementLevel(3, 3, 3),
        )

        var capturedLang = ""
        var capturedMode = ""
        var capturedLevel = ""
        var capturedPrompt = ""

        composeRule.setContent {
            AiBlockTheme {
                CodingTutorScreen(
                    mentorConfig = testMentor,
                    codingState = UiState.Idle,
                    onOpenMentor = {},
                    onRunCodingAssistant = { lang, mode, lvl, code ->
                        capturedLang = lang
                        capturedMode = mode
                        capturedLevel = lvl
                        capturedPrompt = code
                    },
                    onSaveArtifact = { _, _, _, _, _, _ -> },
                    currentUserId = "coding_test_user",
                )
            }
        }
        composeRule.waitForIdle()

        // Open separate Lessons sheet -> defaults to zero prior coding experience with Lesson 1 prompt
        composeRule.onNodeWithTag("coding_lessons_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coding_lessons_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("coding_lessons_list").performScrollToNode(hasTestTag("coding_active_level_text"))
        composeRule.onNodeWithText("Level: ${com.example.core.CodingLevels.ZERO}").assertIsDisplayed()
        composeRule.onNodeWithTag("coding_start_from_zero_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals("Python", capturedLang)
        assertEquals("Teach From Scratch", capturedMode)
        assertEquals(com.example.core.CodingLevels.ZERO, capturedLevel)
        assertTrue(capturedPrompt.contains("What Is Coding"))

        // Re-open Lessons sheet -> run diagnostic level check to Intermediate -> closes and runs debug drill in IDE
        composeRule.onNodeWithTag("coding_lessons_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coding_assessment_toggle_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coding_lessons_list").performScrollToNode(hasTestTag("coding_apply_assessment_button"))
        composeRule.onNodeWithTag("diag_q1_2").performScrollTo().performClick()
        composeRule.onNodeWithTag("diag_q2_2").performScrollTo().performClick()
        composeRule.onNodeWithTag("diag_q3_2").performScrollTo().performClick()
        composeRule.onNodeWithTag("coding_apply_assessment_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("coding_lessons_list").performScrollToNode(hasTestTag("coding_active_level_text"))
        composeRule.onNodeWithText("Level: ${com.example.core.CodingLevels.INTERMEDIATE}").assertIsDisplayed()
        composeRule.onNodeWithTag("coding_lessons_close_button").performClick()
        composeRule.waitForIdle()

        // Load Bug Drill via IDE editor menu & tap Debug
        composeRule.onNodeWithTag("coding_editor_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coding_load_bug_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coding_debug_button").performClick()
        composeRule.waitForIdle()

        assertEquals("Debug & Fix Step-by-Step", capturedMode)
        assertEquals(com.example.core.CodingLevels.INTERMEDIATE, capturedLevel)
        assertTrue(capturedPrompt.contains("binary_search_buggy"))
    }

    @Test
    fun syntaxEngineTokenizesExplainsAndFormatsCleanly() {
        val code = """
            # Store points
            if score >= 10:
            print("Great", 42)
        """.trimIndent()
        val tokens = com.example.core.CodeSyntaxEngine.tokenize(code, "Python")
        assertTrue(tokens.any { it.text == "# Store points" && it.role == com.example.core.CodeTokenRole.COMMENT })
        assertTrue(tokens.any { it.text == "if" && it.role == com.example.core.CodeTokenRole.KEYWORD })
        assertTrue(tokens.any { it.text == "score" && it.role == com.example.core.CodeTokenRole.VARIABLE })
        assertTrue(tokens.any { it.text == ">=" && it.role == com.example.core.CodeTokenRole.OPERATOR })
        assertTrue(tokens.any { it.text == "print" && it.role == com.example.core.CodeTokenRole.FUNCTION })
        assertTrue(tokens.any { it.text == "\"Great\"" && it.role == com.example.core.CodeTokenRole.STRING })
        assertTrue(tokens.any { it.text == "42" && it.role == com.example.core.CodeTokenRole.NUMBER })

        val ifToken = tokens.first { it.text == "if" }
        val explanation = com.example.core.CodeSyntaxEngine.explainToken(ifToken, "Python")
        assertTrue(explanation.roleLabel.contains("if"))
        assertTrue(explanation.simpleMeaning.contains("true", ignoreCase = true))

        val formatted = com.example.core.CodeSyntaxEngine.formatIndentation(code, "Python")
        assertTrue(formatted.contains("    print(\"Great\", 42)"))
    }

    @Test
    fun beginnerCodeTracerTracksVariablesOutputPredictionAndErrors() {
        val sample = """
            total = 0
            for i in range(1, 4):
                total += i
                print("Step", i, total)
        """.trimIndent()
        val trace = com.example.core.BeginnerCodeTracer.trace(sample, "Python")
        org.junit.Assert.assertNull(trace.error)
        assertEquals(listOf("Step 1 1", "Step 2 3", "Step 3 6"), trace.finalOutputLines)
        assertEquals("6", trace.finalVariables["total"])
        assertTrue(trace.steps.any { "total" in it.changedKeys })
        assertTrue(trace.whyOutputSummary.contains("Step", ignoreCase = true) || trace.whyOutputSummary.contains("step", ignoreCase = true))

        val exactPred = com.example.core.BeginnerCodeTracer.comparePrediction("Step 1 1\nStep 2 3\nStep 3 6", trace.finalOutputLines)
        assertEquals(com.example.core.PredictionMatchKind.EXACT_MATCH, exactPred.kind)

        val nameBuggy = """
            name = Aarav
            print(name)
        """.trimIndent()
        val nameBugTrace = com.example.core.BeginnerCodeTracer.trace(nameBuggy, "Python")
        assertNotNull(nameBugTrace.error)
        assertEquals(1, nameBugTrace.error?.lineNumber)
        assertTrue(nameBugTrace.error?.errorTitle?.contains("Aarav") == true)

        val syntaxBuggy = """
            name = "Aarav"
            print("Welcome to coding, " name)
        """.trimIndent()
        val syntaxBugTrace = com.example.core.BeginnerCodeTracer.trace(syntaxBuggy, "Python")
        assertNotNull(syntaxBugTrace.error)
        assertEquals(2, syntaxBugTrace.error?.lineNumber)
        assertTrue(syntaxBugTrace.error?.errorTitle?.contains("Missing Comma") == true)
    }

    @Test
    fun codingTutorInteractiveEditorTraceVariablesAndFormattedMentorReplyWork() {
        val sampleResponse = """
            ## Simple Explanation
            Variables act like labeled storage boxes.

            ## Expected Output
            ```output
            Hello, Aarav
            2 + 3 = 5
            ```

            ## Quick Summary
            You stored text and calculated numbers step by step!
        """.trimIndent()

        var capturedMentorOpen = false
        composeRule.setContent {
            AiBlockTheme {
                CodingTutorScreen(
                    mentorConfig = testMentor,
                    codingState = UiState.Success(sampleResponse),
                    onOpenMentor = { capturedMentorOpen = true },
                    onRunCodingAssistant = { _, _, _, _ -> },
                    onSaveArtifact = { _, _, _, _, _, _ -> },
                    currentUserId = "interactive_coding_test_user",
                )
            }
        }
        composeRule.waitForIdle()

        // 1. Minimal IDE entry: top bar, dominant editor, action strip, collapsed bottom drawer
        composeRule.onNodeWithTag("coding_ide_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("coding_editor_input").assertIsDisplayed()
        composeRule.onNodeWithTag("coding_action_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("coding_bottom_drawer").assertIsDisplayed()
        composeRule.onNodeWithTag("coding_panel_output").assertDoesNotExist()
        composeRule.onNodeWithTag("coding_lessons_sheet").assertDoesNotExist()

        // Compact language selector opens cleanly & switches to Kotlin
        composeRule.onNodeWithTag("coding_language_picker_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coding_language_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("coding_lang_chip_Python").performClick()
        composeRule.waitForIdle()

        // Tap Symbols mode reveals contextual token popover on tap
        composeRule.onNodeWithTag("coding_mode_inspect_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coding_tap_inspector_view").assertIsDisplayed()
        composeRule.onNodeWithTag("coding_token_pills_row").performScrollToNode(hasTestTag("code_token_pill_print"))
        composeRule.onNodeWithTag("code_token_pill_print").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coding_token_inspector_card").assertIsDisplayed()

        // 2. Run opens Terminal Output tab in expandable bottom drawer
        composeRule.onNodeWithTag("run_coding_tutor_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coding_panel_output").assertIsDisplayed()
        composeRule.onNodeWithTag("terminal_output_box").assertIsDisplayed()
        composeRule.onNodeWithTag("coding_why_output_card").assertIsDisplayed()

        // 3. Visual Debug tab displays stepper, variables table & Next step works
        composeRule.onNodeWithTag("coding_tab_debug").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coding_panel_debug").assertIsDisplayed()
        composeRule.onNodeWithTag("coding_trace_studio_card").assertIsDisplayed()
        composeRule.onNodeWithTag("coding_variables_table").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("coding_trace_next_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Step 2/", substring = true).performScrollTo().assertIsDisplayed()

        // 4. Ask Kael tab displays formatted AI response + question input
        composeRule.onNodeWithTag("coding_tab_kael").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("coding_panel_kael").assertIsDisplayed()
        composeRule.onNodeWithTag("coding_kael_question_input").assertIsDisplayed()
        composeRule.onNodeWithTag("coding_ai_response_card").performScrollTo().assertIsDisplayed()

        // Kael top shortcut opens Mentor Studio
        composeRule.onNodeWithTag("coding_mentor_shortcut").performClick()
        composeRule.waitForIdle()
        assertTrue(capturedMentorOpen)

        // Verify custom ARISEN app logo resource exists
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        assertTrue(ctx.resources.getIdentifier("arisen_app_logo", "drawable", ctx.packageName) != 0)
    }
}


