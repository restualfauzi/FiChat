package com.visentastudio.fichat.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.visentastudio.fichat.R
import com.visentastudio.fichat.domain.model.MeshStatus
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue
import com.visentastudio.fichat.ui.theme.IosSystemRed

@Composable
fun FiChatTopBar(
    title: String,
    meshStatus: MeshStatus,
    connectedCount: Int,
    subtitle: String? = null,
    onClearChat: () -> Unit = {},
    onConnectionInfoClick: () -> Unit = {},
    onNewPrivateChatClick: () -> Unit = {}
) {
    var showIosMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(FiSurfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = title,
                    style = FiTypography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = FiPrimary,
                    fontSize = 24.sp
                )
                val statusText = subtitle ?: when (meshStatus) {
                    MeshStatus.CONNECTED -> "Mesh Network Connected"
                    MeshStatus.CONNECTING -> "Connecting to Mesh..."
                    MeshStatus.SEARCHING -> "Searching Nearby Devices"
                    MeshStatus.DISCONNECTED -> "Mesh Offline"
                }
                Text(
                    text = statusText,
                    style = FiTypography.bodySmall,
                    color = FiSecondaryText,
                    fontSize = 12.sp
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // iOS Connection Status Badge Pill
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(FiSurfaceVariant)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        MeshStatusDot(status = meshStatus, size = 8.dp)
                        if (meshStatus == MeshStatus.CONNECTED) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$connectedCount Mesh",
                                style = FiTypography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = FiPrimary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = { showIosMenu = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ellipsis),
                        contentDescription = "Options",
                        tint = FiPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        HorizontalDivider(color = FiBorder, thickness = 0.5.dp)
    }

    if (showIosMenu) {
        IosTopBarActionMenu(
            connectedCount = connectedCount,
            onDismissRequest = { showIosMenu = false },
            onConnectionInfoClick = {
                showIosMenu = false
                onConnectionInfoClick()
            },
            onNewPrivateChatClick = {
                showIosMenu = false
                onNewPrivateChatClick()
            },
            onClearChat = {
                showIosMenu = false
                onClearChat()
            }
        )
    }
}

@Composable
private fun IosTopBarActionMenu(
    connectedCount: Int,
    onDismissRequest: () -> Unit,
    onConnectionInfoClick: () -> Unit,
    onNewPrivateChatClick: () -> Unit,
    onClearChat: () -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier
                .width(260.dp)
                .shadow(20.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .border(0.5.dp, FiBorder, RoundedCornerShape(18.dp)),
            color = FiSurface
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onConnectionInfoClick() }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Connected Devices ($connectedCount)",
                        style = FiTypography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = FiPrimary
                    )
                }

                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNewPrivateChatClick() }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "New Private Message",
                        style = FiTypography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = FiPrimary
                    )
                }

                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onClearChat() }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Clear All Chat History",
                        style = FiTypography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = IosSystemRed
                    )
                }

                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDismissRequest() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = com.visentastudio.fichat.ui.localization.LocalAppStrings.current.cancel,
                        style = FiTypography.bodyMedium,
                        color = FiSecondaryText
                    )
                }
            }
        }
    }
}
