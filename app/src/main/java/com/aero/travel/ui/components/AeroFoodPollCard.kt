package com.aero.travel.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.trips.FoodPoll
import com.aero.travel.domain.trips.FoodPollOption
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme

/**
 * Interactive Group Food Poll Card (`12:30 • GROUP POLL`, `TAP TO VOTE`, proportional option
 * vote bars >= 48dp target height, and option addition).
 */
@Composable
fun AeroFoodPollCard(
    eyebrow: String,
    poll: FoodPoll,
    isMutating: Boolean,
    onVoteOption: (String) -> Unit,
    onAddOptionClick: (() -> Unit)?,
    onDeleteClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    stopIdTagPrefix: String = "poll",
    deleteTestTag: String = "delete_poll_stop"
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current
    val winner = poll.leadingOption()

    AeroGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = AeroTheme.shapes.hero,
        borderColor = palette.warning.copy(alpha = 0.78f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = eyebrow,
                    style = AeroTextStyles.telemetryMono,
                    color = palette.warning,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "TAP TO VOTE",
                        style = AeroTextStyles.telemetryMono.copy(fontSize = 10.sp),
                        color = palette.mutedText
                    )
                    if (onDeleteClick != null) {
                        AeroStopDeleteIconButton(
                            contentDescription = "Remove poll",
                            enabled = !isMutating,
                            onClick = onDeleteClick,
                            testTag = deleteTestTag
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.HowToVote,
                    contentDescription = null,
                    tint = palette.warning,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = poll.question,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = palette.primaryText
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                poll.options.forEach { option ->
                    FoodPollOptionButton(
                        option = option,
                        percentage = poll.percentageFor(option),
                        isSelected = poll.selectedOptionId == option.id,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onVoteOption(option.id)
                        },
                        modifier = Modifier.testTag("${stopIdTagPrefix}_option_${option.id}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tallyText = buildString {
                    append("${poll.totalVotes} vote${if (poll.totalVotes == 1) "" else "s"}")
                    if (winner != null && poll.totalVotes > 0) {
                        append(" • Leading: ${winner.label}")
                    }
                }
                Text(
                    text = tallyText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = palette.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (onAddOptionClick != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = onAddOptionClick,
                        shape = RoundedCornerShape(10.dp),
                        color = palette.glow,
                        modifier = Modifier.testTag("${stopIdTagPrefix}_add_option")
                    ) {
                        Text(
                            text = "+ Option",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodPollOptionButton(
    option: FoodPollOption,
    percentage: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    val fillFraction = (percentage / 100f).coerceIn(0f, 1f)

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget)
            .semantics {
                selected = isSelected
            },
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) palette.glow else palette.cardSolid.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) palette.accent else palette.border
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (fillFraction > 0f) {
                Box(modifier = Modifier.matchParentSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillFraction)
                            .fillMaxHeight()
                            .background(
                                if (isSelected) palette.accent.copy(alpha = 0.14f)
                                else palette.mutedText.copy(alpha = 0.08f)
                            )
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${option.id}. ${option.label}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 13.sp
                    ),
                    color = palette.primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "$percentage%",
                    style = AeroTextStyles.telemetryMono.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isSelected) palette.accent else palette.mutedText
                )
            }
        }
    }
}
