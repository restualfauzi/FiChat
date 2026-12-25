package com.visentastudio.fichat.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import kotlin.math.abs

object AvatarUtils {

    private val avatarGradientPairs = listOf(
        listOf(Color(0xFFFF9500), Color(0xFFFF2D55)), // Sunset Orange
        listOf(Color(0xFF007AFF), Color(0xFF5856D6)), // Ocean Blue
        listOf(Color(0xFF34C759), Color(0xFF00C7BE)), // Emerald Mint
        listOf(Color(0xFFAF52DE), Color(0xFF5856D6)), // Purple Glow
        listOf(Color(0xFFFF3B30), Color(0xFFFF9500)), // Coral Peach
        listOf(Color(0xFF30B0C7), Color(0xFF007AFF)), // Electric Cyan
        listOf(Color(0xFFFF2D55), Color(0xFFAF52DE)), // Berry Pink
        listOf(Color(0xFF30B0C7), Color(0xFF34C759))  // Forest Teal
    )

    fun getAvatarGradient(identifier: String): Brush {
        val index = abs(identifier.hashCode()) % avatarGradientPairs.size
        return Brush.linearGradient(avatarGradientPairs[index])
    }
}

@Composable
fun UserAvatar(
    name: String,
    modifier: Modifier = Modifier,
    avatarUrl: String? = null,
    identifier: String = name,
    fontSize: TextUnit = 20.sp
) {
    val cleanUrl = avatarUrl?.trim()?.takeIf { it.isNotBlank() }
    var isError by remember(cleanUrl) { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current

    Box(
        modifier = modifier.clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        GradientAvatar(
            name = name,
            modifier = Modifier.matchParentSize(),
            identifier = identifier,
            fontSize = fontSize
        )

        if (cleanUrl != null && !isError) {
            if (cleanUrl.startsWith("data:image/", ignoreCase = true) && cleanUrl.contains(",")) {
                val decodedBitmap = remember(cleanUrl) {
                    runCatching {
                        val b64 = cleanUrl.substringAfter(",")
                        val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
                        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                    }.getOrNull()
                }
                if (decodedBitmap != null) {
                    androidx.compose.foundation.Image(
                        bitmap = decodedBitmap,
                        contentDescription = name,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .clip(CircleShape)
                    )
                }
            } else {
                val imageRequest = remember(cleanUrl, context) {
                    coil.request.ImageRequest.Builder(context)
                        .data(cleanUrl)
                        .crossfade(true)
                        .diskCacheKey(cleanUrl)
                        .memoryCacheKey(cleanUrl)
                        .build()
                }
                coil.compose.AsyncImage(
                    model = imageRequest,
                    contentDescription = name,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    onError = { isError = true },
                    modifier = Modifier
                        .matchParentSize()
                        .clip(CircleShape)
                )
            }
        }
    }
}

@Composable
fun GradientAvatar(
    name: String,
    modifier: Modifier = Modifier,
    identifier: String = name,
    fontSize: TextUnit = 20.sp
) {
    val initial = name.trim().take(1).uppercase().ifBlank { "U" }
    val gradientBrush = AvatarUtils.getAvatarGradient(identifier)

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(gradientBrush),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize
        )
    }
}
