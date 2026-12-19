package com.aero.travel.ui.trips

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aero.travel.domain.trips.ShareLinkInfo
import com.aero.travel.domain.trips.TripDetail
import com.aero.travel.domain.trips.TripRole
import com.aero.travel.domain.trips.TripStop
import com.aero.travel.ui.components.AeroFeedbackBanner
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroGradientButton
import com.aero.travel.ui.components.AeroModalSheetScaffold
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.AeroSelectableChip
import com.aero.travel.ui.components.AeroTelemetryTag
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme
import kotlin.math.abs

/**
 * Offline QR / Boarding & Rail Pass modal opened from `✓ Show QR`.
 */
@Composable
fun QrPassSheet(
    stop: TripStop,
    onDismiss: () -> Unit
) {
    val palette = AeroTheme.colors
    val code = stop.confirmationCode ?: "AERO-PASS"
    val transit = stop.transitMeta

    AeroModalSheetScaffold(
        eyebrow = "OFFLINE BOARDING / RAIL PASS",
        eyebrowColor = palette.success,
        title = stop.title,
        isDismissLocked = false,
        onDismiss = onDismiss,
        sheetTestTag = "qr_pass_sheet"
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (transit != null) {
                Text(
                    text = "${transit.originCode} → ${transit.destinationCode} • ${transit.carrierLine}",
                    style = AeroTextStyles.telemetryMono,
                    color = palette.accent
                )
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = BorderStroke(1.dp, palette.border)
            ) {
                DeterministicQrMatrix(
                    seed = code + stop.title,
                    modifier = Modifier
                        .padding(16.dp)
                        .size(164.dp)
                )
            }
            AeroTelemetryTag(text = "#$code")
            val seatLine = transit?.seatInfo?.ifBlank { null } ?: stop.notes
            if (!seatLine.isNullOrBlank()) {
                Text(
                    text = seatLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText
                )
            }
            AeroGradientButton(onClick = onDismiss) {
                Text("Done", color = palette.ctaText, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DeterministicQrMatrix(seed: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val grid = 15
        val cell = size.width / grid
        val hash = abs(seed.hashCode())
        fun isFinder(r: Int, c: Int): Boolean {
            val inTopLeft = r in 0..4 && c in 0..4
            val inTopRight = r in 0..4 && c in (grid - 5) until grid
            val inBottomLeft = r in (grid - 5) until grid && c in 0..4
            return inTopLeft || inTopRight || inBottomLeft
        }
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val filled = if (isFinder(r, c)) {
                    val lr = if (r >= grid - 5) r - (grid - 5) else r
                    val lc = if (c >= grid - 5) c - (grid - 5) else c
                    lr == 0 || lr == 4 || lc == 0 || lc == 4 || (lr == 2 && lc == 2)
                } else {
                    ((hash + r * 31 + c * 17) % 3) != 0
                }
                if (filled) {
                    drawRect(
                        color = Color(0xFF0F172A),
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell * 0.92f, cell * 0.92f)
                    )
                }
            }
        }
    }
}

/**
 * Signed HMAC Share sheet matching PRD §3.6 (`Share 🔒`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShareTripSheet(
    trip: TripDetail,
    isGenerating: Boolean,
    shareLinkInfo: ShareLinkInfo?,
    shareError: String?,
    onGenerateLink: (TripRole) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = AeroTheme.colors
    val context = LocalContext.current
    var selectedRole by remember { mutableStateOf(TripRole.VIEWER) }
    var copiedNotice by remember { mutableStateOf(false) }

    AeroModalSheetScaffold(
        eyebrow = "RBAC COLLABORATION • HMAC LINK",
        title = "Share ${trip.title}",
        isDismissLocked = isGenerating,
        onDismiss = onDismiss,
        sheetTestTag = "share_trip_sheet",
        errorMessage = shareError
    ) {
        Text(
            text = "Viewers see schedules & polls cleanly with private PNR confirmation codes automatically masked.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.mutedText
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(TripRole.VIEWER, TripRole.COMMENTER, TripRole.EDITOR).forEach { role ->
                AeroSelectableChip(
                    label = role.name,
                    isSelected = selectedRole == role,
                    onClick = { selectedRole = role; copiedNotice = false }
                )
            }
        }

        if (copiedNotice) {
            AeroFeedbackBanner(
                message = "Share link copied to clipboard",
                isError = false,
                onDismiss = { copiedNotice = false }
            )
        }

        if (shareLinkInfo != null) {
            AeroGlassCard(shape = AeroTheme.shapes.card) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${shareLinkInfo.role.name} SIGNED LINK",
                        style = AeroTextStyles.telemetryMono,
                        color = palette.success
                    )
                    Text(
                        text = shareLinkInfo.fullShareUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.primaryText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AeroSecondaryButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("AERO Share Link", shareLinkInfo.fullShareUrl))
                                copiedNotice = true
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy", color = palette.primaryText)
                        }
                        AeroGradientButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Join my AERO trip \"${trip.title}\": ${shareLinkInfo.fullShareUrl}")
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share trip link"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = palette.ctaText, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share", color = palette.ctaText)
                        }
                    }
                }
            }
        }

        AeroGradientButton(
            onClick = { onGenerateLink(selectedRole) },
            isLoading = isGenerating,
            modifier = Modifier.testTag("generate_share_link_button")
        ) {
            Text(
                text = "Generate Signed Share Link",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.ctaText
            )
        }
    }
}
