package com.aero.travel.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.media.AvatarImageLoader

/**
 * Optional avatar loader provided at app root so any composable can display remote user avatars
 * while previews and tests seamlessly fall back to crisp monogram badges.
 */
val LocalAeroAvatarLoader = staticCompositionLocalOf<AvatarImageLoader?> { null }

/**
 * Reusable Traveler Avatar badge displaying Google/provider profile photo when available,
 * gracefully falling back to the monogram initial while loading or offline.
 */
@Composable
fun AeroAvatarBadge(
    displayName: String,
    avatarUrl: String?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    shape: Shape = RoundedCornerShape(15.dp)
) {
    val avatarInitial = displayName.trim().take(1).ifBlank { "A" }.uppercase()
    val loader = LocalAeroAvatarLoader.current
    val reduceMotion = rememberReduceMotion()

    val loadedBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = avatarUrl,
        key2 = loader
    ) {
        value = if (!avatarUrl.isNullOrBlank() && loader != null) {
            loader.loadAvatar(avatarUrl)
        } else {
            null
        }
    }

    Surface(
        modifier = modifier
            .size(size)
            .testTag("passport_avatar_badge"),
        shape = shape,
        color = Color.White.copy(alpha = 0.20f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f))
    ) {
        if (reduceMotion) {
            AvatarContent(
                bitmap = loadedBitmap,
                displayName = displayName,
                avatarInitial = avatarInitial
            )
        } else {
            Crossfade(
                targetState = loadedBitmap,
                label = "aero_avatar_fade"
            ) { bitmap ->
                AvatarContent(
                    bitmap = bitmap,
                    displayName = displayName,
                    avatarInitial = avatarInitial
                )
            }
        }
    }
}

@Composable
private fun AvatarContent(
    bitmap: ImageBitmap?,
    displayName: String,
    avatarInitial: String
) {
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "$displayName profile photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .testTag("passport_avatar_photo")
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .semantics(mergeDescendants = true) {
                    contentDescription = "$displayName avatar initial $avatarInitial"
                }
                .testTag("passport_avatar_initial"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = avatarInitial,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                ),
                color = Color.White
            )
        }
    }
}
