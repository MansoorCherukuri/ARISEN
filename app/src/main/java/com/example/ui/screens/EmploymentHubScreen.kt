package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.EmploymentAlertConfig
import com.example.data.EmploymentCatalog
import com.example.data.EmploymentPillar
import com.example.data.EmploymentSectionInfo
import com.example.data.MentorConfig
import com.example.data.OfficialPortalEntry
import com.example.data.ParsedJobNoticeResult
import com.example.data.SkillTrackEntry
import com.example.data.StudentProfile
import com.example.data.TrackedJobNotice
import com.example.ui.components.ActiveMentorBanner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmploymentHubScreen(
    profile: StudentProfile?,
    mentorConfig: MentorConfig,
    notices: List<TrackedJobNotice>,
    prefs: EmploymentAlertConfig,
    parsedNoticeState: UiState<ParsedJobNoticeResult>,
    coachState: UiState<String>,
    scamAuditState: UiState<String>,
    translationState: UiState<String>,
    onOpenMentor: () -> Unit,
    onParseNotice: (rawText: String, language: String) -> Unit,
    onSaveParsedNotice: (ParsedJobNoticeResult) -> Unit,
    onBookmarkPortal: (OfficialPortalEntry) -> Unit,
    onToggleNoticeBookmark: (TrackedJobNotice) -> Unit,
    onUpdateNoticeStage: (String, String) -> Unit,
    onDeleteNotice: (String) -> Unit,
    onSavePrefs: (EmploymentAlertConfig) -> Unit,
    onRunJobMatcher: (EmploymentAlertConfig, ageYears: String, focus: String) -> Unit,
    onRunResumeTool: (mode: String, targetRole: String, summary: String, lang: String) -> Unit,
    onRunSkillCoach: (track: SkillTrackEntry, level: String, goal: String, lang: String) -> Unit,
    onRunBusinessCoach: (idea: String, cityBudget: String, inclusion: String, lang: String) -> Unit,
    onRunEmployeeGrowth: (role: String, exp: String, goal: String, lang: String) -> Unit,
    onTranslateNotice: (noticeText: String, indianLanguage: String) -> Unit,
    onAuditScam: (suspiciousText: String, lang: String) -> Unit,
    onSaveToLibrary: (title: String, subject: String, content: String) -> Unit,
) {
    val pillars = EmploymentPillar.entries
    var selectedPillarIdx by remember { mutableIntStateOf(0) }
    var activeSectionId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedEduTier by remember { mutableStateOf("All") }
    var selectedWorkMode by remember { mutableStateOf("All") }
    var govtSubGroup by remember { mutableStateOf("All") }
    var translationSeed by remember { mutableStateOf("") }

    BackHandler(enabled = activeSectionId != null) {
        activeSectionId = null
    }

    fun selectPillar(index: Int) {
        selectedPillarIdx = index.coerceIn(0, pillars.lastIndex)
        activeSectionId = null
    }

    fun openSection(sectionId: String) {
        val info = EmploymentCatalog.allSections.find { it.id == sectionId }
        if (info != null) {
            selectedPillarIdx = pillars.indexOf(info.pillar).coerceAtLeast(0)
        }
        activeSectionId = sectionId
    }

    val nowEpochMs = System.currentTimeMillis()
    val activeNotices = remember(notices, nowEpochMs) { notices.filter { !it.isExpiredAt(nowEpochMs) } }
    val expiredNotices = remember(notices, nowEpochMs) { notices.filter { it.isExpiredAt(nowEpochMs) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        PrimaryScrollableTabRow(
            selectedTabIndex = selectedPillarIdx,
            edgePadding = 12.dp,
        ) {
            pillars.forEachIndexed { idx, pillar ->
                Tab(
                    selected = selectedPillarIdx == idx,
                    onClick = { selectPillar(idx) },
                    text = { Text(pillar.title) },
                    modifier = Modifier.testTag("employment_pillar_tab_${pillar.name.lowercase()}"),
                )
            }
        }

        val currentPillar = pillars[selectedPillarIdx]
        val activeSection = activeSectionId?.let { id -> EmploymentCatalog.allSections.find { it.id == id } }

        if (activeSection != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = { activeSectionId = null },
                    modifier = Modifier.testTag("emp_section_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to ${currentPillar.title}")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(activeSection.title, style = MaterialTheme.typography.titleLarge)
                    Text(activeSection.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("employment_hub_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ActiveMentorBanner(
                    mentorConfig = mentorConfig,
                    contextLabel = activeSection?.title ?: "AI Employment & Career Ecosystem",
                    onOpenMentorStudio = onOpenMentor,
                )
            }

            if (activeSection == null) {
                item {
                    Text(currentPillar.title, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        currentPillar.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    DashboardStatsRow(
                        portalsCount = EmploymentCatalog.officialPortals.size,
                        activeTracked = activeNotices.size,
                        expiredTracked = expiredNotices.size,
                    )
                }

                val pillarSections = EmploymentCatalog.allSections.filter { it.pillar == currentPillar }
                items(pillarSections, key = { it.id }) { section ->
                    Card(
                        onClick = { openSection(section.id) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium)
                            .testTag("emp_section_card_${section.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = sectionIcon(section.id),
                                contentDescription = section.title,
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(section.title, style = MaterialTheme.typography.titleMedium)
                                Text(section.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open ${section.title}")
                        }
                    }
                }
            } else {
                when (activeSection.id) {
                    "employment_dashboard",
                    "govt_jobs",
                    "private_jobs",
                    "mnc_jobs",
                    "startup_jobs",
                    "internships",
                    "apprenticeships",
                    "international_jobs",
                    "freshers_jobs",
                    "experienced_jobs" -> {
                        item {
                            EmploymentOpportunitiesFilters(
                                sectionId = activeSection.id,
                                searchQuery = searchQuery,
                                onSearchChange = { searchQuery = it },
                                selectedEduTier = selectedEduTier,
                                onEduTierChange = { selectedEduTier = it },
                                selectedWorkMode = selectedWorkMode,
                                onWorkModeChange = { selectedWorkMode = it },
                                govtSubGroup = govtSubGroup,
                                onGovtSubGroupChange = { govtSubGroup = it },
                            )
                        }

                        if (activeSection.id == "employment_dashboard") {
                            item {
                                EmploymentNoticeAnalyzerCard(
                                    parsedState = parsedNoticeState,
                                    preferredLanguage = prefs.preferredLanguage,
                                    onParseNotice = onParseNotice,
                                    onSaveParsedNotice = onSaveParsedNotice,
                                )
                            }
                        }

                        val matchingPortals = filterPortals(
                            sectionId = activeSection.id,
                            query = searchQuery,
                            eduTier = selectedEduTier,
                            workMode = selectedWorkMode,
                            govtSubGroup = govtSubGroup,
                        )
                        item {
                            Text("Verified Official Recruitment Portals (${matchingPortals.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        items(matchingPortals, key = { it.id }) { portal ->
                            OfficialPortalCard(
                                portal = portal,
                                onBookmarkPortal = onBookmarkPortal,
                            )
                        }

                        val matchingTracked = activeNotices.filter { notice ->
                            val categoryMatch = when (activeSection.id) {
                                "employment_dashboard" -> true
                                "govt_jobs" -> notice.sector in setOf("Central Government", "State Government", "PSU", "Railways", "Banking", "Defence")
                                "private_jobs" -> notice.sector.contains("Private", true)
                                "mnc_jobs" -> notice.sector.contains("MNC", true)
                                "startup_jobs" -> notice.sector.contains("Startup", true)
                                "internships" -> notice.workMode.contains("Internship", true) || notice.sector.contains("Internship", true)
                                "apprenticeships" -> notice.workMode.contains("Apprenticeship", true) || notice.sector.contains("Apprenticeship", true)
                                "international_jobs" -> notice.workMode.contains("International", true) || notice.sector.contains("International", true)
                                "freshers_jobs" -> notice.qualifications.contains("Fresher", true) || notice.sector.contains("Fresher", true)
                                "experienced_jobs" -> notice.qualifications.contains("Experienced", true) || notice.sector.contains("Experienced", true)
                                else -> true
                            }
                            val queryMatch = searchQuery.isBlank() ||
                                notice.postName.contains(searchQuery, true) ||
                                notice.companyOrDept.contains(searchQuery, true) ||
                                notice.qualifications.contains(searchQuery, true)
                            val eduMatch = selectedEduTier == "All" || notice.qualifications.contains(selectedEduTier, true)
                            categoryMatch && queryMatch && eduMatch
                        }

                        if (matchingTracked.isNotEmpty()) {
                            item {
                                Text("Your Active Tracked Notices (${matchingTracked.size})", style = MaterialTheme.typography.titleMedium)
                            }
                            items(matchingTracked, key = { it.id.ifBlank { it.postName } }) { itemNotice ->
                                TrackedNoticeCard(
                                    notice = itemNotice,
                                    expired = false,
                                    onToggleBookmark = onToggleNoticeBookmark,
                                    onUpdateStage = onUpdateNoticeStage,
                                    onDelete = onDeleteNotice,
                                    onExplainInLanguage = { item ->
                                        val summary = "${item.postName} at ${item.companyOrDept}. Qualifications: ${item.qualifications}. Fee: ${item.applicationFee}. Last date: ${item.lastDate}."
                                        translationSeed = summary
                                        onTranslateNotice(summary, prefs.preferredLanguage)
                                        openSection("notifications_alerts")
                                    },
                                )
                            }
                        }

                        if (activeSection.id != "employment_dashboard") {
                            item {
                                EmploymentNoticeAnalyzerCard(
                                    parsedState = parsedNoticeState,
                                    preferredLanguage = prefs.preferredLanguage,
                                    onParseNotice = onParseNotice,
                                    onSaveParsedNotice = onSaveParsedNotice,
                                )
                            }
                        }
                    }

                    "ai_career_guidance" -> item {
                        AiJobMatchingSectionContent(
                            prefs = prefs,
                            profile = profile,
                            coachState = coachState,
                            onRunJobMatcher = onRunJobMatcher,
                            onSaveToLibrary = onSaveToLibrary,
                        )
                    }

                    "resume_interview" -> item {
                        ResumeAndInterviewCenterContent(
                            preferredLanguage = prefs.preferredLanguage,
                            coachState = coachState,
                            onRunTool = onRunResumeTool,
                            onSaveToLibrary = onSaveToLibrary,
                        )
                    }

                    "skill_development" -> item {
                        SkillDevelopmentSectionContent(
                            preferredLanguage = prefs.preferredLanguage,
                            coachState = coachState,
                            onRunSkillCoach = onRunSkillCoach,
                            onSaveToLibrary = onSaveToLibrary,
                        )
                    }

                    "freelancing_self_employment", "govt_schemes" -> item {
                        SelfEmploymentAndSchemesContent(
                            isSchemesSection = activeSection.id == "govt_schemes",
                            preferredLanguage = prefs.preferredLanguage,
                            coachState = coachState,
                            onRunBusinessCoach = onRunBusinessCoach,
                            onSaveToLibrary = onSaveToLibrary,
                        )
                    }

                    "employee_growth" -> item {
                        EmployeeGrowthSectionContent(
                            preferredLanguage = prefs.preferredLanguage,
                            coachState = coachState,
                            onRunGrowthCoach = onRunEmployeeGrowth,
                            onSaveToLibrary = onSaveToLibrary,
                        )
                    }

                    "notifications_alerts" -> item {
                        NotificationsAlertsAndTranslatorContent(
                            prefs = prefs,
                            activeNotices = activeNotices,
                            expiredNotices = expiredNotices,
                            translationState = translationState,
                            initialTranslationSeed = translationSeed,
                            onSavePrefs = onSavePrefs,
                            onTranslateNotice = onTranslateNotice,
                            onToggleBookmark = onToggleNoticeBookmark,
                            onUpdateStage = onUpdateNoticeStage,
                            onDeleteNotice = onDeleteNotice,
                        )
                    }

                    "scam_verification" -> item {
                        ScamVerificationContent(
                            preferredLanguage = prefs.preferredLanguage,
                            scamAuditState = scamAuditState,
                            onAuditScam = onAuditScam,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardStatsRow(
    portalsCount: Int,
    activeTracked: Int,
    expiredTracked: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatBox("Verified Portals", "$portalsCount", Modifier.weight(1f))
        StatBox("Active Tracked", "$activeTracked", Modifier.weight(1f))
        StatBox("Expired Archive", "$expiredTracked", Modifier.weight(1f))
    }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = MaterialTheme.shapes.small,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmploymentOpportunitiesFilters(
    sectionId: String,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedEduTier: String,
    onEduTierChange: (String) -> Unit,
    selectedWorkMode: String,
    onWorkModeChange: (String) -> Unit,
    govtSubGroup: String,
    onGovtSubGroupChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            label = { Text("Search portals, departments, qualifications...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("employment_search_input"),
        )
        if (sectionId == "govt_jobs") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("All", "Central Government", "State Government", "PSU", "Railways", "Banking", "Defence")) { sub ->
                    FilterChip(selected = govtSubGroup == sub, onClick = { onGovtSubGroupChange(sub) }, label = { Text(sub) })
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(EmploymentCatalog.educationTiers) { tier ->
                FilterChip(
                    selected = selectedEduTier == tier,
                    onClick = { onEduTierChange(tier) },
                    label = { Text(tier) },
                    modifier = Modifier.testTag("emp_edu_chip_$tier"),
                )
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(EmploymentCatalog.workModeFilters) { mode ->
                FilterChip(
                    selected = selectedWorkMode == mode,
                    onClick = { onWorkModeChange(mode) },
                    label = { Text(mode) },
                    modifier = Modifier.testTag("emp_mode_chip_$mode"),
                )
            }
        }
    }
}

private fun filterPortals(
    sectionId: String,
    query: String,
    eduTier: String,
    workMode: String,
    govtSubGroup: String,
): List<OfficialPortalEntry> {
    return EmploymentCatalog.officialPortals.filter { p ->
        val secMatch = when (sectionId) {
            "employment_dashboard" -> true
            "govt_jobs" -> p.categoryId == "govt_jobs" && (govtSubGroup == "All" || p.sectorTag.equals(govtSubGroup, true))
            "freshers_jobs" -> p.categoryId == "freshers_jobs" || p.educationTiers.contains("Freshers")
            "experienced_jobs" -> p.categoryId == "experienced_jobs" || p.educationTiers.contains("Experienced")
            else -> p.categoryId == sectionId
        }
        val eduMatch = eduTier == "All" || p.educationTiers.any { it.equals(eduTier, true) }
        val modeMatch = workMode == "All" || p.workModes.any { it.equals(workMode, true) }
        val queryMatch = query.isBlank() ||
            p.title.contains(query, true) ||
            p.departmentOrOrg.contains(query, true) ||
            p.sectorTag.contains(query, true) ||
            p.description.contains(query, true)
        secMatch && eduMatch && modeMatch && queryMatch
    }
}

private fun sectionIcon(id: String): ImageVector = when (id) {
    "employment_dashboard" -> Icons.Default.Dashboard
    "govt_jobs" -> Icons.Default.AccountBalance
    "private_jobs" -> Icons.Default.Business
    "mnc_jobs" -> Icons.Default.Work
    "startup_jobs" -> Icons.Default.RocketLaunch
    "internships" -> Icons.Default.School
    "apprenticeships" -> Icons.Default.Engineering
    "international_jobs" -> Icons.Default.Public
    "freshers_jobs" -> Icons.Default.WorkspacePremium
    "experienced_jobs" -> Icons.Default.WorkHistory
    "skill_development" -> Icons.Default.School
    "ai_career_guidance" -> Icons.Default.AutoAwesome
    "resume_interview" -> Icons.Default.Work
    "freelancing_self_employment" -> Icons.Default.RocketLaunch
    "govt_schemes" -> Icons.Default.Diversity3
    "employee_growth" -> Icons.AutoMirrored.Filled.TrendingUp
    "notifications_alerts" -> Icons.Default.NotificationsActive
    "scam_verification" -> Icons.Default.Security
    else -> Icons.Default.Work
}
