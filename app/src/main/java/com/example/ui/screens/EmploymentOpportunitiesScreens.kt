package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.core.UiState
import com.example.data.EmploymentCatalog
import com.example.data.OfficialPortalEntry
import com.example.data.ParsedJobNoticeResult
import com.example.data.TrackedJobNotice

internal fun openExternalHttpsUrl(context: Context, url: String) {
    val clean = url.trim()
    if (!clean.startsWith("https://") && !clean.startsWith("http://")) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(clean)))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OfficialPortalCard(
    portal: OfficialPortalEntry,
    onBookmarkPortal: (OfficialPortalEntry) -> Unit,
) {
    val context = LocalContext.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f), MaterialTheme.shapes.medium)
            .testTag("portal_card_${portal.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Default.Verified,
                            contentDescription = "Verified Official Portal",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Official Recruitment Portal", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Text(portal.sectorTag, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Text(portal.title, style = MaterialTheme.typography.titleMedium)
            Text(portal.departmentOrOrg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            Text(portal.description, style = MaterialTheme.typography.bodySmall)
            Text("Source: ${portal.sourceAuthority}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                portal.educationTiers.take(5).forEach { tier ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(tier, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
                portal.workModes.take(3).forEach { mode ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(mode, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { openExternalHttpsUrl(context, portal.officialUrl) },
                    modifier = Modifier.weight(1f).testTag("open_portal_${portal.id}"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Official Portal")
                }
                Button(
                    onClick = { onBookmarkPortal(portal) },
                    modifier = Modifier.testTag("save_portal_${portal.id}"),
                ) {
                    Icon(Icons.Default.BookmarkBorder, contentDescription = "Save to tracker", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Track")
                }
            }
        }
    }
}

@Composable
fun TrackedNoticeCard(
    notice: TrackedJobNotice,
    expired: Boolean,
    onToggleBookmark: (TrackedJobNotice) -> Unit,
    onUpdateStage: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onExplainInLanguage: (TrackedJobNotice) -> Unit,
) {
    val context = LocalContext.current
    val isOfficial = notice.verificationStatus == "OFFICIAL_PORTAL"
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (expired) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                else if (isOfficial) MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.medium,
            )
            .testTag("tracked_notice_${notice.id.ifBlank { notice.postName }}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = if (isOfficial) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (isOfficial) Icons.Default.Verified else Icons.Default.GppMaybe,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            if (isOfficial) "Verified Official Portal" else "Unverified User Notice",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (expired) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(
                                "EXPIRED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    IconButton(onClick = { onToggleBookmark(notice) }) {
                        Icon(
                            if (notice.bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Toggle bookmark",
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    if (notice.id.isNotBlank()) {
                        IconButton(onClick = { onDelete(notice.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove tracked notice", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            Text(notice.postName, style = MaterialTheme.typography.titleMedium)
            Text("${notice.companyOrDept} • ${notice.sector}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            Text("Qualifications: ${notice.qualifications} | Mode: ${notice.workMode}", style = MaterialTheme.typography.bodySmall)
            Text("Location: ${notice.location} | Age Limit: ${notice.ageLimit ?: "Refer official notice"}", style = MaterialTheme.typography.bodySmall)
            Text("Salary: ${notice.salary ?: "Not stated"} | Vacancies: ${notice.vacancies ?: "Not stated"}", style = MaterialTheme.typography.bodySmall)
            Text("Fee: ${notice.applicationFee ?: "Refer notice"} | Start: ${notice.startDate ?: "-"} | Last Date: ${notice.lastDate ?: "Ongoing"}", style = MaterialTheme.typography.bodySmall)
            if (!notice.selectionProcess.isNullOrBlank()) {
                Text("Selection: ${notice.selectionProcess}", style = MaterialTheme.typography.bodySmall)
            }
            Text("Source: ${notice.sourceName} (${notice.publishedDate ?: "Date not stated"})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("SAVED", "APPLIED", "SHORTLISTED", "INTERVIEW", "OFFER", "ARCHIVED")) { st ->
                    FilterChip(
                        selected = notice.stage == st,
                        onClick = { if (notice.id.isNotBlank()) onUpdateStage(notice.id, st) },
                        label = { Text(st) },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (!notice.officialLink.isNullOrBlank() && notice.officialLink.startsWith("http")) {
                    OutlinedButton(
                        onClick = { openExternalHttpsUrl(context, notice.officialLink) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Apply / Verify")
                    }
                }
                AssistChip(
                    onClick = { onExplainInLanguage(notice) },
                    label = { Text("Indian Language Guide") },
                    leadingIcon = { Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(16.dp)) },
                )
            }
        }
    }
}

@Composable
fun EmploymentNoticeAnalyzerCard(
    parsedState: UiState<ParsedJobNoticeResult>,
    preferredLanguage: String,
    onParseNotice: (String, String) -> Unit,
    onSaveParsedNotice: (ParsedJobNoticeResult) -> Unit,
) {
    var rawNotice by remember { mutableStateOf("") }
    var targetLanguage by remember(preferredLanguage) { mutableStateOf(preferredLanguage.ifBlank { "English" }) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), MaterialTheme.shapes.medium)
            .testTag("notice_analyzer_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("AI Employment Notice Parser & Extractor", style = MaterialTheme.typography.titleMedium)
            Text(
                "Paste any official recruitment notification text (SSC, RRB, IBPS, State Govt, Startup, or MNC). AI extracts post, eligibility, age, salary, dates, selection stages & flags missing info without inventing data.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(EmploymentCatalog.indianNoticeLanguages) { lang ->
                    FilterChip(
                        selected = targetLanguage == lang,
                        onClick = { targetLanguage = lang },
                        label = { Text(lang) },
                    )
                }
            }
            OutlinedTextField(
                value = rawNotice,
                onValueChange = { rawNotice = it },
                label = { Text("Paste real job notification / advertisement text...") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth().testTag("notice_paste_input"),
            )
            Button(
                onClick = { onParseNotice(rawNotice, targetLanguage) },
                enabled = rawNotice.isNotBlank() && parsedState !is UiState.Loading,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("analyze_notice_button"),
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Extract & Structure Job Notice")
            }

            when (parsedState) {
                is UiState.Loading -> CircularProgressIndicator()
                is UiState.Error -> Text(parsedState.message, color = MaterialTheme.colorScheme.error)
                is UiState.Success -> {
                    val p = parsedState.data
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${p.postName} — ${p.companyOrDept}", style = MaterialTheme.typography.titleSmall)
                            Text("Sector: ${p.sector} | Mode: ${p.workMode} | Location: ${p.location}", style = MaterialTheme.typography.bodySmall)
                            Text("Qualifications: ${p.qualifications} | Age: ${p.ageLimit}", style = MaterialTheme.typography.bodySmall)
                            Text("Salary: ${p.salary} | Vacancies: ${p.vacancies} | Fee: ${p.applicationFee}", style = MaterialTheme.typography.bodySmall)
                            Text("Dates: Start ${p.startDate} • Last Date ${p.lastDate} • Published ${p.publishedDate}", style = MaterialTheme.typography.bodySmall)
                            Text("Selection: ${p.selectionProcess}", style = MaterialTheme.typography.bodySmall)
                            Text(p.verificationAdvisory, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = { onSaveParsedNotice(p) },
                                modifier = Modifier.fillMaxWidth().testTag("save_parsed_notice_button"),
                            ) {
                                Text("Save to Cloud Tracker (Unverified User Notice)")
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}
