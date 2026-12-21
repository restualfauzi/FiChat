package com.visentastudio.fichat.ui.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant

@Composable
fun OfflineAiHistoryDrawer(
    uiState: OfflineAiUiState,
    strings: OfflineAiStrings,
    onCloseDrawer: () -> Unit,
    onNewChat: () -> Unit,
    onSearchModels: () -> Unit,
    onSelectSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    isPremium: Boolean = false,
    onRequirePremium: (String?) -> Unit = {}
) {
    val isHistoryLimitReached = !isPremium && uiState.sessions.size >= FREE_MAX_OFFLINE_AI_SESSIONS && uiState.messages.isNotEmpty()
    ModalDrawerSheet(
        drawerContainerColor = FiBackground,
        modifier = Modifier.widthIn(max = 304.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // Brand Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OfflineAiBrandIcon(
                    contentDescription = strings.title,
                    modifier = Modifier.size(28.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.title,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = FiPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.badgeOffline,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FiSecondaryText
                    )
                }
                IconButton(
                    onClick = onCloseDrawer,
                    modifier = Modifier.testTag("offline_ai_drawer_close")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.cancel,
                        tint = FiSecondaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // New Chat Action (ChatGPT sidebar primary button)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, FiBorder, RoundedCornerShape(14.dp))
                    .clickable {
                        onCloseDrawer()
                        if (isHistoryLimitReached) {
                            onRequirePremium(null)
                        } else {
                            onNewChat()
                        }
                    }
                    .testTag("offline_ai_drawer_new_chat"),
                color = FiSurface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = strings.newChat,
                            tint = FiPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.newChat,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FiPrimary
                        )
                    }
                    if (isHistoryLimitReached) {
                        com.visentastudio.fichat.ui.subscription.PremiumLockBadge(
                            label = "PRO",
                            compact = true
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Search & Browse Models shortcut
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onCloseDrawer()
                        onSearchModels()
                    }
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("offline_ai_drawer_search_models"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = strings.searchModelsAction,
                    tint = FiSecondaryText,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = "${strings.searchModelsAction} (${uiState.catalog.size})",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = FiPrimary
                )
            }

            HorizontalDivider(
                color = FiBorder.copy(alpha = 0.7f),
                modifier = Modifier.padding(vertical = 10.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.chatHistoryTitle,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FiSecondaryText
                )
                if (!isPremium) {
                    Text(
                        text = "${uiState.sessions.size}/$FREE_MAX_OFFLINE_AI_SESSIONS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FiSecondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (uiState.sessions.isEmpty()) {
                Text(
                    text = strings.noChatHistory,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = FiSecondaryText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(uiState.sessions, key = { it.id }) { session ->
                        val isSelected = session.id == uiState.currentSessionId && uiState.messages.isNotEmpty()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) FiSurfaceVariant else Color.Transparent)
                                .clickable {
                                    onSelectSession(session.id)
                                    onCloseDrawer()
                                }
                                .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp)
                                .testTag("offline_ai_session_${session.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.title,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = FiPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!session.modelName.isNullOrBlank()) {
                                    Text(
                                        text = session.modelName,
                                        fontSize = 11.sp,
                                        color = FiSecondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onDeleteSession(session.id) },
                                modifier = Modifier.testTag("offline_ai_delete_session_${session.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = strings.delete,
                                    tint = FiSecondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                color = FiBorder.copy(alpha = 0.7f),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            // Active Model Status Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onCloseDrawer()
                        onSearchModels()
                    }
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .testTag("offline_ai_drawer_model_footer"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (uiState.activeModel != null) {
                    OfflineAiModelIcon(
                        model = uiState.activeModel,
                        containerSize = 26.dp,
                        iconSize = 22.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = strings.manageModels,
                        tint = FiSecondaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.activeModel?.name ?: strings.modelsTitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FiPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (uiState.isModelReady) strings.statusReady else strings.statusNoModel,
                        fontSize = 11.sp,
                        color = FiSecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
