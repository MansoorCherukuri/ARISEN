package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.data.AiRepository
import com.example.data.EmploymentAlertConfig
import com.example.data.FirestoreRepository
import com.example.data.MentorConfig
import com.example.data.OfficialPortalEntry
import com.example.data.ParsedJobNoticeResult
import com.example.data.StudentProfile
import com.example.data.TrackedJobNotice
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private const val EMP_TAG = "EmploymentViewModel"
private const val EMP_STOP_MS = 5000L

class EmploymentViewModel(
    private val firestoreRepo: FirestoreRepository,
    private val aiRepo: AiRepository,
    val currentUserId: String,
) : ViewModel() {

    private fun mapStreamError(error: Throwable, label: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(EMP_TAG, "Error observing $label", rootError)
        return UiState.Error(rootError.message ?: "Failed to load $label")
    }

    val noticesState: StateFlow<UiState<List<TrackedJobNotice>>> =
        firestoreRepo.observeEmploymentNotices(currentUserId)
            .map<List<TrackedJobNotice>, UiState<List<TrackedJobNotice>>> { UiState.Success(it) }
            .catch { emit(mapStreamError(it, "employmentNotices")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(EMP_STOP_MS), UiState.Loading)

    val prefsState: StateFlow<UiState<EmploymentAlertConfig>> =
        firestoreRepo.observeEmploymentPrefs(currentUserId)
            .map<EmploymentAlertConfig?, UiState<EmploymentAlertConfig>> { cfg ->
                UiState.Success(cfg ?: EmploymentAlertConfig(userId = currentUserId))
            }
            .catch { emit(mapStreamError(it, "employmentPrefs")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(EMP_STOP_MS), UiState.Loading)

    private val _parsedNoticeState = MutableStateFlow<UiState<ParsedJobNoticeResult>>(UiState.Idle)
    val parsedNoticeState: StateFlow<UiState<ParsedJobNoticeResult>> = _parsedNoticeState.asStateFlow()

    private val _coachState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val coachState: StateFlow<UiState<String>> = _coachState.asStateFlow()

    private val _scamAuditState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val scamAuditState: StateFlow<UiState<String>> = _scamAuditState.asStateFlow()

    private val _translationState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val translationState: StateFlow<UiState<String>> = _translationState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun parseNotice(rawNoticeText: String, targetLanguage: String) {
        if (rawNoticeText.isBlank()) return
        viewModelScope.launch {
            _parsedNoticeState.value = UiState.Loading
            try {
                val parsed = aiRepo.parseJobNotice(rawNoticeText.trim(), targetLanguage)
                _parsedNoticeState.value = UiState.Success(parsed)
            } catch (e: TimeoutCancellationException) {
                _parsedNoticeState.value = UiState.Error("Notice parser timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EMP_TAG, "Notice parsing failed", e)
                _parsedNoticeState.value = UiState.Error(e.localizedMessage ?: "Failed to analyze notice.")
            }
        }
    }

    fun saveParsedNoticeToTracker(
        parsed: ParsedJobNoticeResult,
        notes: String = "",
    ) {
        val epochMs = parseIsoEndOfDayEpochMs(parsed.deadlineIsoDate)
        val notice = TrackedJobNotice(
            userId = currentUserId,
            companyOrDept = parsed.companyOrDept,
            postName = parsed.postName,
            sector = parsed.sector,
            qualifications = parsed.qualifications,
            ageLimit = parsed.ageLimit,
            salary = parsed.salary,
            vacancies = parsed.vacancies,
            location = parsed.location,
            workMode = parsed.workMode,
            applicationFee = parsed.applicationFee,
            startDate = parsed.startDate,
            lastDate = parsed.lastDate,
            deadlineEpochMs = epochMs,
            selectionProcess = parsed.selectionProcess,
            officialLink = parsed.officialLink,
            sourceName = "User-Submitted Notice (AI Extracted)",
            publishedDate = parsed.publishedDate,
            verificationStatus = "UNVERIFIED_USER_INPUT",
            stage = "SAVED",
            bookmarked = true,
            notes = notes.ifBlank { parsed.verificationAdvisory },
        )
        saveTrackedNotice(notice)
    }

    fun saveManualNotice(notice: TrackedJobNotice) {
        saveTrackedNotice(
            notice.copy(
                userId = currentUserId,
                verificationStatus = "UNVERIFIED_USER_INPUT",
                sourceName = notice.sourceName.ifBlank { "User-Submitted Notice" },
            )
        )
    }

    fun bookmarkOfficialPortal(portal: OfficialPortalEntry) {
        val notice = TrackedJobNotice(
            userId = currentUserId,
            companyOrDept = portal.departmentOrOrg,
            postName = portal.title,
            sector = portal.sectorTag,
            qualifications = portal.educationTiers.joinToString(", "),
            location = "India / Official Portal",
            workMode = portal.workModes.firstOrNull() ?: "Full-Time",
            officialLink = portal.officialUrl,
            sourceName = portal.sourceAuthority,
            publishedDate = "Live Official Portal",
            deadlineEpochMs = 0L,
            verificationStatus = "OFFICIAL_PORTAL",
            stage = "SAVED",
            bookmarked = true,
            notes = portal.description,
        )
        saveTrackedNotice(notice)
    }

    private fun saveTrackedNotice(notice: TrackedJobNotice) {
        viewModelScope.launch {
            val res = firestoreRepo.saveEmploymentNotice(notice)
            _statusMessage.value = if (res.isSuccess) {
                "Saved '${notice.postName}' to your cloud tracker."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save job notice."
            }
        }
    }

    fun updateStage(noticeId: String, stage: String) {
        viewModelScope.launch {
            val res = firestoreRepo.updateEmploymentNoticeStage(currentUserId, noticeId, stage)
            if (res.isFailure) {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update stage."
            }
        }
    }

    fun toggleBookmark(notice: TrackedJobNotice) {
        viewModelScope.launch {
            val res = firestoreRepo.toggleNoticeBookmark(currentUserId, notice)
            if (res.isFailure) {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update bookmark."
            }
        }
    }

    fun deleteNotice(noticeId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteEmploymentNotice(currentUserId, noticeId)
            if (res.isFailure) {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to remove notice."
            }
        }
    }

    fun savePreferences(config: EmploymentAlertConfig) {
        viewModelScope.launch {
            val res = firestoreRepo.saveEmploymentPrefs(config.copy(userId = currentUserId))
            _statusMessage.value = if (res.isSuccess) {
                "Employment alert preferences synced to cloud."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save alert settings."
            }
        }
    }

    private fun buildMentorPersona(mentorConfig: MentorConfig): String = """
        ${com.example.core.MentorPromptBuilder.buildSystemInstruction(mentorConfig, "Career and Employment Mentor in ARISEN")}
        Never invent unverified vacancies, deadlines, salaries, or official URLs.
        Direct candidates strictly to authentic portals (.gov.in, .nic.in, AICTE, NAPS, Skill India, NCS, official company /careers) and warn against any paid job scams.
    """.trimIndent()

    private fun streamTo(
        target: MutableStateFlow<UiState<String>>,
        prompt: String,
        mentorConfig: MentorConfig,
    ) {
        viewModelScope.launch {
            target.value = UiState.Loading
            try {
                var full = ""
                aiRepo.streamPrompt(prompt, buildMentorPersona(mentorConfig)).collect { partial ->
                    full = partial
                    target.value = UiState.Streaming(partial)
                }
                target.value = if (full.isNotBlank()) {
                    UiState.Success(full)
                } else {
                    UiState.Error("AI returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                target.value = UiState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(EMP_TAG, "Employment AI stream failed", e)
                target.value = UiState.Error(e.localizedMessage ?: "Failed to run AI assistant.")
            }
        }
    }

    fun runJobMatchingAndGuidance(
        config: EmploymentAlertConfig,
        profile: StudentProfile?,
        ageYears: String,
        focusQuestion: String,
        mentorConfig: MentorConfig,
    ) {
        val prompt = """
            AI Employment Job Matcher & Career Guidance (India + Global)
            Candidate Education Tier: ${config.educationTier} (Academic record: ${profile?.classOrCourse ?: "General"})
            Experience Level: ${config.experienceLevel}
            Age: $ageYears
            Skills: ${config.skills}
            Preferred Sectors: ${config.preferredSectors}
            Preferred Locations & Work Modes: ${config.preferredLocations} | ${config.workModes}
            Inclusion Focus: ${config.inclusionFocus}
            Preferred Output Language: ${config.preferredLanguage}
            Candidate Question / Goal: $focusQuestion

            Provide:
            1. Top 5 Best-Fit Job Roles & Official Exam/Portal Routes matching this exact qualification & age.
            2. Eligibility & Skill Gap Analysis with concrete next steps.
            3. Inclusive Support / Government Scheme recommendations if applicable (Rural, Women/Career Restart, PwD, Freshers).
            4. Which verified official portals (NCS, SSC, UPSC, RRB, IBPS, AICTE Internships, NAPS, Skill India Digital, Company /careers) to monitor without inventing any fake vacancy numbers.
        """.trimIndent()
        streamTo(_coachState, prompt, mentorConfig)
    }

    fun runResumeAndInterviewCoach(
        mode: String,
        targetRole: String,
        candidateSummary: String,
        language: String,
        mentorConfig: MentorConfig,
    ) {
        val prompt = """
            AI Resume, Interview & Workplace Readiness Studio
            Tool Mode: $mode (Resume Builder / Cover Letter / Interview Preparation / Mock Interview / Aptitude Practice / Communication Training / Portfolio Development)
            Target Role / Dept: $targetRole
            Language: $language
            Candidate Background & Prompt:
            $candidateSummary

            Produce clean, practical, ATS-friendly, ready-to-use output tailored for Indian & MNC recruiters or Govt interviews.
        """.trimIndent()
        streamTo(_coachState, prompt, mentorConfig)
    }

    fun runSkillDevelopmentCoach(
        trackTitle: String,
        level: String,
        language: String,
        goal: String,
        mentorConfig: MentorConfig,
    ) {
        val prompt = """
            AI Skill Development Centre
            Skill Track: $trackTitle
            Learner Level: $level
            Language: $language
            Goal: $goal
            Provide a 4-week project-first learning roadmap, free/official resource types (Skill India Digital Hub, SWAYAM/NPTEL, NAPS), daily exercises, and verifiable portfolio ideas.
        """.trimIndent()
        streamTo(_coachState, prompt, mentorConfig)
    }

    fun runFreelanceAndStartupCoach(
        businessOrSkill: String,
        budgetAndCity: String,
        inclusionTrack: String,
        language: String,
        mentorConfig: MentorConfig,
    ) {
        val prompt = """
            AI Freelancing, Startup & Self-Employment Coach (India)
            Venture / Skill Focus: $businessOrSkill
            Budget & Location: $budgetAndCity
            Inclusion / Community Focus: $inclusionTrack
            Language: $language
            Provide:
            1. Service / Startup Offer Positioning & Pricing Model (realistic range disclaimer)
            2. Client Acquisition & Ethical Platform Checklist
            3. Step-by-Step Lean Business Plan & Udyam/MSME Readiness
            4. Relevant Govt Support Portals (PMEGP, PM MUDRA via JanSamarth, Stand-Up India, DAY-NRLM, Startup India).
        """.trimIndent()
        streamTo(_coachState, prompt, mentorConfig)
    }

    fun runEmployeeCareerGrowthCoach(
        currentRole: String,
        yearsExperience: String,
        growthGoal: String,
        language: String,
        mentorConfig: MentorConfig,
    ) {
        val prompt = """
            AI Career Growth Coach for Employed Professionals
            Current Role: $currentRole
            Experience: $yearsExperience
            Objective: $growthGoal (Promotion / Salary Growth / Role Switch / Leadership & Workplace Skills)
            Language: $language
            Provide a 90-day promotion/hike action plan, measurable impact bullets, negotiation script frameworks, and strategic upskilling recommendations.
        """.trimIndent()
        streamTo(_coachState, prompt, mentorConfig)
    }

    fun translateAndSimplifyNotice(
        noticeSummary: String,
        indianLanguage: String,
        mentorConfig: MentorConfig,
    ) {
        val prompt = """
            Translate and explain this employment notification & application steps clearly in $indianLanguage so regional candidates can understand every eligibility rule, selection stage, and document needed without missing any safety warning.
            Notice Text:
            $noticeSummary
        """.trimIndent()
        streamTo(_translationState, prompt, mentorConfig)
    }

    fun auditJobScamRisk(
        suspiciousText: String,
        language: String,
        mentorConfig: MentorConfig,
    ) {
        val prompt = """
            Employment Scam & Recruitment Fraud Verification Audit
            Language: $language
            Submitted Message / Job Offer / Link / Email:
            $suspiciousText

            Analyze carefully for:
            1. Overall Risk Verdict (HIGH RISK SCAM / CAUTION - VERIFY / APPEARS STANDARD)
            2. Specific Red Flags Detected (upfront registration/laptop fees, non-official Gmail/WhatsApp senders, fake .com lookalike domains mimicking .gov.in, unrealistic salary guarantees, OTP/KYC phishing).
            3. Exact Verification Steps to confirm directly with the organization.
            4. Official Reporting Channels in India: National Cyber Crime Reporting Portal (https://cybercrime.gov.in) and helpline 1930.
        """.trimIndent()
        streamTo(_scamAuditState, prompt, mentorConfig)
    }

    companion object {
        fun parseIsoEndOfDayEpochMs(isoDate: String): Long {
            val clean = isoDate.trim()
            if (clean.isBlank()) return 0L
            return runCatching {
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    isLenient = false
                    timeZone = TimeZone.getTimeZone("Asia/Kolkata")
                }
                val parsed = fmt.parse(clean) ?: return 0L
                // End of that IST day (23:59:59)
                parsed.time + 86_399_000L
            }.getOrDefault(0L)
        }
    }
}
