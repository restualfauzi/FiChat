package com.visentastudio.fichat.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.visentastudio.fichat.domain.model.formatDisplayUid
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.localization.LocalSocialExtraStrings
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue

data class ScannedFriendPayload(
    val id: String,
    val name: String,
    val publicKey: String? = null
)

object FriendQrHelper {
    private const val SCHEME = "fichat"
    private const val HOST = "friend"

    fun encode(id: String, name: String, publicKey: String?): String {
        val builder = Uri.Builder()
            .scheme(SCHEME)
            .authority(HOST)
            .appendQueryParameter("id", id.trim())
            .appendQueryParameter("name", name.trim().ifBlank { "FiChat User" })
        if (!publicKey.isNullOrBlank()) {
            builder.appendQueryParameter("pub", publicKey.trim())
        }
        return builder.build().toString()
    }

    fun parse(raw: String): ScannedFriendPayload? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        return try {
            val uri = Uri.parse(trimmed)
            if (uri.scheme == SCHEME && uri.host == HOST) {
                val id = uri.getQueryParameter("id")?.trim().orEmpty()
                if (id.isBlank()) return null
                val name = uri.getQueryParameter("name")?.trim().orEmpty().ifBlank { "User_${id.takeLast(4)}" }
                val pub = uri.getQueryParameter("pub")?.trim()?.takeIf { it.isNotBlank() }
                ScannedFriendPayload(id = id, name = name, publicKey = pub)
            } else if (trimmed.length >= 6 && !trimmed.contains(" ") && !trimmed.contains("\n")) {
                // Fallback: raw node ID text QR
                ScannedFriendPayload(id = trimmed, name = "User_${trimmed.takeLast(4)}", publicKey = null)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        return try {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bitmap.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
                }
            }
            bitmap
        } catch (_: Throwable) {
            null
        }
    }
}

@Composable
fun MyFriendQrDialog(
    userId: String,
    userName: String,
    publicKey: String?,
    onDismissRequest: () -> Unit,
    onScanQrClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val socialStrings = LocalSocialExtraStrings.current

    val qrPayload = remember(userId, userName, publicKey) {
        FriendQrHelper.encode(userId, userName, publicKey)
    }
    val qrBitmap = remember(qrPayload) {
        FriendQrHelper.generateQrBitmap(qrPayload, 512)
    }
    val displayUid = remember(userId) { formatDisplayUid(userId) }

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier
                .width(310.dp)
                .shadow(24.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .border(0.5.dp, FiBorder, RoundedCornerShape(24.dp)),
            color = FiSurface
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = socialStrings.myQrCode,
                    style = FiTypography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FiPrimary,
                    fontSize = 18.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = socialStrings.qrCodeSubtitle,
                    style = FiTypography.bodySmall,
                    color = FiSecondaryText,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.dp, FiBorder, RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = socialStrings.myQrCode,
                            modifier = Modifier.size(186.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = userName.ifBlank { "FiChat User" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = FiPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "ID: $displayUid",
                        fontSize = 12.sp,
                        color = FiSecondaryText
                    )
                    if (!publicKey.isNullOrBlank()) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = socialStrings.e2eeVerified,
                            tint = Color(0xFF34C759),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("qr_scan_button_in_dialog")
                            .clip(RoundedCornerShape(12.dp))
                            .background(FiButtonContainer)
                            .clickable {
                                onDismissRequest()
                                onScanQrClick()
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = socialStrings.scanQrCode,
                                tint = FiButtonContent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = socialStrings.scanQrCode,
                                color = FiButtonContent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Text(
                        text = strings.close,
                        color = IosSystemBlue,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onDismissRequest() }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
