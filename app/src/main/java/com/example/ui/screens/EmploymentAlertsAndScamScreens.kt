package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.EmploymentAlertManager
import com.example.core.UiState
import com.example.data.EmploymentAlertConfig
import com.example.data.EmploymentCatalog
import com.example.data.TrackedJobNotice

@Composable
fun NotificationsAlertsAndTranslatorContent(
    prefs: EmploymentAlertConfig,
    activeNotices: List<TrackedJobNotice>,
    expiredNotices: List<TrackedJobNotice>,
    translationState: UiState<String>,
    initialTranslationSeed: String,
    onSavePrefs: (EmploymentAlertConfig) -> Unit,
    onTranslateNotice: (String, String) -> Unit,
    onToggleBookmark: (TrackedJobNotice) -> Unit,
    onUpdateStage: (String, String) -> Unit,
    onDeleteNotice: (String) -> Unit,
) {
    val context = LocalContext.current
    var eduTier by remember(prefs) { mutableStateOf(prefs.educationTier) }
    var skills by remember(prefs) { mutableStateOf(prefs.skills.orEmpty()) }
    var locations by remember(prefs) { mutableStateOf(prefs.preferredLocations.orEmpty()) }
    var selectedLang by remember(prefs) { mutableStateOf(prefs.preferredLanguage) }
    var dailyAlerts by remember(prefs) { mutableStateOf(prefs.dailyAlertsEnabled) }
    var alertFeedback by remember { mutableStateOf<String?>(null) }

    var noticeToTranslate by remember(initialTranslationSeed) { mutableStateOf(initialTranslationSeed) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            dailyAlerts = true
            EmploymentAlertManager.postJobAlertNotification(
                context,
                "ARISEN Employment Alerts Active",
                "Daily reminders configured for $eduTier roles in $selectedLang.",
            )
            alertFeedback = "Notification permission granted and test alert sent!"
        } else {
            dailyAlerts = false
            alertFeedback = "Notification permission denied. In-app alerts remain active."
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Daily Job Notifications & Alert Preferences", style = MaterialTheme.typography.titleMedium)
            }
            Text("Education Eligibility", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(EmploymentCatalog.educationTiers.filter { it != "All" }) { tier ->
                    FilterChip(selected = eduTier == tier, onClick = { eduTier = tier }, label = { Text(tier) })
                }
            }
            Text("Notification & Explanation Language (14 Indian Languages)", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(EmploymentCatalog.indianNoticeLanguages) { lang ->
                    FilterChip(selected = selectedLang == lang, onClick = { selectedLang = lang }, label = { Text(lang) })
                }
            }
            OutlinedTextField(
                value = skills,
                onValueChange = { skills = it },
                label = { Text("Alert Keywords / Skills") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = locations,
                onValueChange = { locations = it },
                label = { Text("Preferred States / Cities / Remote") },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Enable Daily Local Notification Alerts", style = MaterialTheme.typography.titleSmall)
                    Text("Receive local alerts for matching portals & deadlines", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = dailyAlerts,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !EmploymentAlertManager.hasNotificationPermission(context)
                        ) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            dailyAlerts = wantEnable
                            if (wantEnable) {
                                EmploymentAlertManager.postJobAlertNotification(
                                    context,
                                    "Job Alert Preferences Active",
                                    "Watching $eduTier opportunities • $selectedLang summary mode.",
                                )
                                alertFeedback = "Local job alerts enabled and verified."
                            }
                        }
                    },
                    modifier = Modifier.testTag("daily_job_alerts_switch"),
                )
            }
            if (!alertFeedback.isNullOrBlank()) {
                Text(alertFeedback.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
            Button(
                onClick = {
                    onSavePrefs(
                        prefs.copy(
                            educationTier = eduTier,
                            skills = skills,
                            preferredLocations = locations,
                            preferredLanguage = selectedLang,
                            dailyAlertsEnabled = dailyAlerts,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_employment_prefs_button"),
            ) {
                Text("Save Alert Profile to Cloud")
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f), MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Indian-Language Job Notice Translator", style = MaterialTheme.typography.titleMedium)
            }
            OutlinedTextField(
                value = noticeToTranslate,
                onValueChange = { noticeToTranslate = it },
                label = { Text("Paste any job notification or procedure to explain in $selectedLang") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("indian_lang_notice_input"),
            )
            Button(
                onClick = { onTranslateNotice(noticeToTranslate, selectedLang) },
                enabled = noticeToTranslate.isNotBlank() && translationState !is UiState.Loading,
                modifier = Modifier.fillMaxWidth().testTag("translate_job_notice_button"),
            ) {
                Text("Explain Notification in $selectedLang")
            }
            val transText = when (translationState) {
                is UiState.Streaming -> translationState.partialText
                is UiState.Success -> translationState.data
                else -> null
            }
            when (translationState) {
                is UiState.Loading -> CircularProgressIndicator()
                is UiState.Error -> Text(translationState.message, color = MaterialTheme.colorScheme.error)
                else -> if (!transText.isNullOrBlank()) {
                    Text(transText, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))
    Text("Active Tracked Notices (${activeNotices.size})", style = MaterialTheme.typography.titleMedium)
    if (activeNotices.isEmpty()) {
        Text("No active saved job notices yet. Track an official portal or analyze a notice above.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        activeNotices.forEach { notice ->
            TrackedNoticeCard(
                notice = notice,
                expired = false,
                onToggleBookmark = onToggleBookmark,
                onUpdateStage = onUpdateStage,
                onDelete = onDeleteNotice,
                onExplainInLanguage = { item ->
                    val summary = "${item.postName} at ${item.companyOrDept}. Qualifications: ${item.qualifications}. Fee: ${item.applicationFee}. Last date: ${item.lastDate}. Process: ${item.selectionProcess}"
                    noticeToTranslate = summary
                    onTranslateNotice(summary, selectedLang)
                },
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    Spacer(modifier = Modifier.height(12.dp))
    Text(
        "Expired Job Notifications Archive (${expiredNotices.size})",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.error,
    )
    Text(
        "Kept strictly separate from active openings so candidates never apply to closed deadlines.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    expiredNotices.forEach { notice ->
        Spacer(modifier = Modifier.height(8.dp))
        TrackedNoticeCard(
            notice = notice,
            expired = true,
            onToggleBookmark = onToggleBookmark,
            onUpdateStage = onUpdateStage,
            onDelete = onDeleteNotice,
            onExplainInLanguage = { item ->
                val summary = "${item.postName} at ${item.companyOrDept} (Expired deadline: ${item.lastDate})."
                noticeToTranslate = summary
                onTranslateNotice(summary, selectedLang)
            },
        )
    }
}

@Composable
fun ScamVerificationContent(
    preferredLanguage: String,
    scamAuditState: UiState<String>,
    onAuditScam: (String, String) -> Unit,
) {
    val context = LocalContext.current
    var suspiciousInput by remember { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Employment Scam & Offer Verification Centre", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "Check suspicious recruitment messages, job offer letters, UPI security deposit demands, WhatsApp offers, or fake lookalike websites before paying or sharing Aadhaar/bank details.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedTextField(
                value = suspiciousInput,
                onValueChange = { suspiciousInput = it },
                label = { Text("Paste suspicious job offer, SMS, email header, fee link or website URL...") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth().testTag("scam_check_input"),
            )
            Button(
                onClick = { onAuditScam(suspiciousInput, preferredLanguage) },
                enabled = suspiciousInput.isNotBlank() && scamAuditState !is UiState.Loading,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_scam_audit_button"),
            ) {
                Icon(Icons.Default.WarningAmber, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Run AI Scam Risk Verification")
            }

            val auditText = when (scamAuditState) {
                is UiState.Streaming -> scamAuditState.partialText
                is UiState.Success -> scamAuditState.data
                else -> null
            }
            when (scamAuditState) {
                is UiState.Loading -> CircularProgressIndicator()
                is UiState.Error -> Text(scamAuditState.message, color = MaterialTheme.colorScheme.error)
                else -> if (!auditText.isNullOrBlank()) {
                    Text(auditText, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Critical Recruitment Fraud Red Flags", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
            EmploymentCatalog.scamRedFlags.forEach { flag ->
                Text("• $flag", style = MaterialTheme.typography.bodySmall)
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = { openExternalHttpsUrl(context, "https://cybercrime.gov.in") },
                modifier = Modifier.fillMaxWidth().testTag("open_cybercrime_portal_button"),
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Report Job Fraud on National Cyber Crime Portal (1930)")
            }
        }
    }
}
