package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AvatarImageStore
import com.example.core.MotionMath
import com.example.data.AcademicCatalogs
import com.example.data.MentorConfig

@Composable
fun ActiveMentorBanner(
    mentorConfig: MentorConfig,
    contextLabel: String,
    onOpenMentorStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val preset = AcademicCatalogs.mentorAvatars.find { it.id == mentorConfig.avatarId }
        ?: AcademicCatalogs.mentorAvatars.first()
    val customKey = AvatarImageStore.mentorSlotPhotoKey(mentorConfig.userId, mentorConfig.avatarId)
    val hasCustomSlotPhoto = AvatarImageStore.rememberHasPhoto(customKey)
    val holoActive = MotionMath.isHolographicMode(mentorConfig.visualMode)
    val intenseFrame = mentorConfig.visualMode == "Classic Intense Vignette"
    val (auraPrimary, _, _) = outfitThemeColors(mentorConfig.outfitTheme)

    Card(
        onClick = onOpenMentorStudio,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = when {
                    intenseFrame -> Color(0xFFD93848).copy(alpha = 0.6f)
                    holoActive -> auraPrimary.copy(alpha = 0.55f)
                    else -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                },
                shape = MaterialTheme.shapes.medium,
            )
            .testTag("active_mentor_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            MaterialTheme.colorScheme.surface,
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HolographicMentorAvatar(
                customPhotoKey = customKey,
                fallbackResId = preset.drawableRes,
                contentDescription = "${mentorConfig.mentorName} (${preset.inspiredBadge})",
                visualMode = mentorConfig.visualMode,
                outfitTheme = mentorConfig.outfitTheme,
                compact = true,
                modifier = Modifier.size(40.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${mentorConfig.mentorName} • $contextLabel",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val badgeLabel = buildString {
                    append(if (hasCustomSlotPhoto) "Attached Photo" else preset.inspiredBadge)
                    append(" • ${mentorConfig.outfitTheme}")
                }
                Text(
                    text = "${mentorConfig.personality} • ${mentorConfig.teachingDepth} ($badgeLabel)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = "Customize mentor",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
