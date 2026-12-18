package com.aero.travel.domain.media

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Loads and locally caches public HTTPS profile avatars without attaching AERO auth credentials.
 */
interface AvatarImageLoader {
    suspend fun loadAvatar(url: String): ImageBitmap?
    suspend fun clearCache() {}
}
