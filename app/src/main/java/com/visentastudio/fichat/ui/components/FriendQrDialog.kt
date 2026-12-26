package com.visentastudio.fichat.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.ContentCopy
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.visentastudio.fichat.domain.model.formatDisplayUid
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.localization.LocalCommonUiStrings
import com.visentastudio.fichat.ui.localization.LocalSocialExtraStrings
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiMeshConnected
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.tools.HapticFeedbackHelper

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
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val commonStrings = LocalCommonUiStrings.current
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
            modifier = Modifier.width(316.dp),
            shape = RoundedCornerShape(24.dp),
            color = FiSurface,
            border = BorderStroke(0.75.dp, FiBorder.copy(alpha = 0.7f))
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
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(0.75.dp, FiBorder.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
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

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = userName.ifBlank { "FiChat User" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = FiPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Quick Copy ID Pill
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("copy_my_uid_in_qr_dialog")
                        .clip(RoundedCornerShape(12.dp))
                        .background(FiSurfaceVariant)
                        .border(0.6.dp, FiBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .clickable {
                            HapticFeedbackHelper.performTick(context)
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("FiChat ID", userId.ifBlank { displayUid }))
                            Toast.makeText(context, commonStrings.idCopied(displayUid), Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!publicKey.isNullOrBlank()) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = socialStrings.e2eeVerified,
                            tint = FiMeshConnected,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = displayUid,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        color = FiPrimary
                    )
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = strings.copyText,
                        tint = FiSecondaryText,
                        modifier = Modifier.size(13.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("qr_scan_button_in_dialog")
                            .clip(RoundedCornerShape(12.dp))
                            .background(FiButtonContainer)
                            .bounceClick(scaleDown = 0.96f, showRipple = true) {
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

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(FiSurfaceVariant)
                            .border(0.7.dp, FiBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .bounceClick(scaleDown = 0.96f, showRipple = true) { onDismissRequest() }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.close,
                            color = FiPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
