package com.visentastudio.fichat.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.visentastudio.fichat.ui.localization.LanguageManager
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiMeshConnected
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.MeshAmber
import com.visentastudio.fichat.ui.theme.MeshCobalt
import java.security.MessageDigest

data class E2eeUiStrings(
    val badgeE2ee: String,
    val badgeNoKey: String,
    val badgeOfflineMesh: String,
    val badgeLocalNoCloud: String,
    val bannerVerifiedTitle: String,
    val bannerVerifiedDescMesh: String,
    val bannerVerifiedDescStandby: String,
    val bannerNoKeyTitle: String,
    val bannerNoKeyDesc: String,
    val tapToVerify: String,
    val publicRoomBannerTitle: String,
    val publicRoomBannerDesc: String,
    val dialogVerifiedTitle: String,
    val dialogNoKeyTitle: String,
    val dialogTransportLabel: String,
    val dialogTransportMesh: String,
    val dialogTransportStandby: String,
    val dialogAlgorithmLabel: String,
    val dialogAlgorithmValue: String,
    val dialogFingerprintLabel: String,
    val dialogFingerprintHint: String,
    val dialogFingerprintCopied: String,
    val dialogHonestyNote: String,
    val dialogNoKeyDesc: String,
    val dialogClose: String
)

fun e2eeUiStringsFor(languageCode: String): E2eeUiStrings {
    return com.visentastudio.fichat.ui.localization.e2eeStringsFor(languageCode)
}

fun computeE2eeSafetyFingerprint(myPublicKey: String, partnerPublicKey: String): String {
    if (myPublicKey.isBlank() || partnerPublicKey.isBlank()) return ""
    return try {
        val sorted = listOf(myPublicKey.trim(), partnerPublicKey.trim()).sorted()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((sorted[0] + "|" + sorted[1]).toByteArray(Charsets.UTF_8))
        val hex = digest.take(8).joinToString("") { "%02X".format(it) }
        hex.chunked(4).joinToString(" ")
    } catch (_: Throwable) {
        ""
    }
}

@Composable
fun E2eeHeaderBadge(
    isVerified: Boolean,
    strings: E2eeUiStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isVerified) FiMeshConnected else MeshAmber
    val label = if (isVerified) strings.badgeE2ee else strings.badgeNoKey

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag("e2ee_header_badge")
            .padding(horizontal = 2.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(accent.copy(alpha = 0.14f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = if (isVerified) Icons.Rounded.VerifiedUser else Icons.Outlined.LockOpen,
                contentDescription = if (isVerified) strings.bannerVerifiedTitle else strings.bannerNoKeyTitle,
                tint = accent,
                modifier = Modifier.size(10.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
fun OfflineMeshBadge(
    label: String,
    modifier: Modifier = Modifier,
    useBluetoothIcon: Boolean = true,
    tint: Color = MeshCobalt
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(tint.copy(alpha = 0.12f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Icon(
            imageVector = if (useBluetoothIcon) Icons.Rounded.Bluetooth else Icons.Rounded.WifiOff,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(10.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
fun E2eeEncryptionBanner(
    isVerified: Boolean,
    isConnectedOnMesh: Boolean,
    strings: E2eeUiStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isVerified) FiMeshConnected else MeshAmber
    val title = if (isVerified) strings.bannerVerifiedTitle else strings.bannerNoKeyTitle
    val description = when {
        isVerified && isConnectedOnMesh -> strings.bannerVerifiedDescMesh
        isVerified -> strings.bannerVerifiedDescStandby
        else -> strings.bannerNoKeyDesc
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("e2ee_banner_card"),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isVerified) Icons.Rounded.VerifiedUser else Icons.Outlined.LockOpen,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = FiTypography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isConnectedOnMesh) {
                        OfflineMeshBadge(
                            label = "MESH",
                            tint = FiMeshConnected
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = FiTypography.bodySmall,
                    color = FiSecondaryText,
                    fontSize = 11.sp,
                    lineHeight = 14.5.sp
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = strings.tapToVerify,
                tint = accent.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun PublicOfflineMeshBanner(
    strings: E2eeUiStrings,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("public_offline_mesh_banner"),
        shape = RoundedCornerShape(12.dp),
        color = FiSurfaceVariant.copy(alpha = 0.75f),
        border = BorderStroke(0.5.dp, FiBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Bluetooth,
                contentDescription = strings.publicRoomBannerTitle,
                tint = MeshCobalt,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.publicRoomBannerTitle,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = FiPrimary
                )
                Text(
                    text = strings.publicRoomBannerDesc,
                    fontSize = 10.5.sp,
                    color = FiSecondaryText,
                    lineHeight = 14.sp
                )
            }
        }
    }
}

@Composable
fun E2eeVerificationDialog(
    partnerName: String,
    isVerified: Boolean,
    isConnectedOnMesh: Boolean,
    myPublicKey: String,
    partnerPublicKey: String?,
    strings: E2eeUiStrings,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val accent = if (isVerified) FiMeshConnected else MeshAmber
    val fingerprint = remember(myPublicKey, partnerPublicKey) {
        if (!partnerPublicKey.isNullOrBlank()) {
            computeE2eeSafetyFingerprint(myPublicKey, partnerPublicKey)
        } else {
            ""
        }
    }

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("e2ee_verification_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = FiSurface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isVerified) Icons.Rounded.VerifiedUser else Icons.Outlined.LockOpen,
                        contentDescription = if (isVerified) strings.dialogVerifiedTitle else strings.dialogNoKeyTitle,
                        tint = accent,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (isVerified) strings.dialogVerifiedTitle else strings.dialogNoKeyTitle,
                    style = FiTypography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FiPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = partnerName,
                    style = FiTypography.bodySmall,
                    color = FiSecondaryText,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = FiSurfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(0.5.dp, FiBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column {
                            Text(
                                text = strings.dialogTransportLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = FiSecondaryText
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isConnectedOnMesh) FiMeshConnected else FiSecondaryText)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isConnectedOnMesh) strings.dialogTransportMesh else strings.dialogTransportStandby,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FiPrimary
                                )
                            }
                        }

                        if (isVerified) {
                            HorizontalDivider(color = FiBorder, thickness = 0.5.dp)
                            Column {
                                Text(
                                    text = strings.dialogAlgorithmLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FiSecondaryText
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = FiMeshConnected,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = strings.dialogAlgorithmValue,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = FiPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                if (isVerified && fingerprint.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = FiMeshConnected.copy(alpha = 0.08f),
                        border = BorderStroke(0.75.dp, FiMeshConnected.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = strings.dialogFingerprintLabel.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = FiMeshConnected
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = fingerprint,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FiPrimary,
                                    letterSpacing = 1.sp
                                )
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("E2EE Fingerprint", fingerprint))
                                        Toast.makeText(context, strings.dialogFingerprintCopied, Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.testTag("copy_e2ee_fingerprint_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = strings.dialogFingerprintCopied,
                                        tint = FiSecondaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = strings.dialogFingerprintHint,
                                fontSize = 10.5.sp,
                                color = FiSecondaryText,
                                textAlign = TextAlign.Center,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (isVerified) strings.dialogHonestyNote else strings.dialogNoKeyDesc,
                    style = FiTypography.bodySmall,
                    color = FiSecondaryText,
                    fontSize = 11.5.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismissRequest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("close_e2ee_dialog_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onBackground,
                        contentColor = MaterialTheme.colorScheme.background
                    )
                ) {
                    Text(
                        text = strings.dialogClose,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
