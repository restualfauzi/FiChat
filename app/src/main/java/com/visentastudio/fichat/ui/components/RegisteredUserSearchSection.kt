package com.visentastudio.fichat.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.domain.model.RegisteredUser
import com.visentastudio.fichat.ui.localization.LocalSocialExtraStrings
import com.visentastudio.fichat.ui.localization.LocalSocialStrings
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiMeshConnected
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography

enum class UserFriendStatus {
    NONE,
    PENDING_OUTGOING,
    PENDING_INCOMING,
    FRIEND
}

@Composable
fun RegisteredAccountsSection(
    users: List<RegisteredUser>,
    isCloudSignedIn: Boolean,
    searchQuery: String,
    resolveAvatar: (String, String, String?) -> String?,
    friendStatusFor: (RegisteredUser) -> UserFriendStatus = { UserFriendStatus.NONE },
    onStartChat: (RegisteredUser) -> Unit,
    onAddFriend: ((RegisteredUser) -> Unit)? = null,
    onSignInClick: (() -> Unit)? = null,
    onAddByIdClick: (() -> Unit)? = null,
    maxVisible: Int = 25,
    modifier: Modifier = Modifier
) {
    val socialExtra = LocalSocialExtraStrings.current
    val visibleUsers = if (maxVisible > 0 && users.size > maxVisible) users.take(maxVisible) else users

    Column(modifier = modifier.fillMaxWidth()) {
        // Monochrome section header with subtle count pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = socialExtra.registeredAccountsTitle,
                    tint = FiSecondaryText,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = socialExtra.registeredAccountsTitle.uppercase(),
                    style = FiTypography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = FiSecondaryText,
                    letterSpacing = 0.6.sp
                )
            }

            if (isCloudSignedIn) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(FiSurfaceVariant)
                        .border(0.6.dp, FiBorder.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${users.size}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FiPrimary
                    )
                }
            }
        }

        if (!isCloudSignedIn) {
            SignInToSearchCard(
                message = socialExtra.signInToSearchUsers,
                actionLabel = socialExtra.signInWithGoogleAction,
                onSignInClick = onSignInClick
            )
            return@Column
        }

        if (visibleUsers.isEmpty()) {
            EmptyUserSearchCard(
                title = socialExtra.noUsersFoundTitle,
                description = socialExtra.noUsersFoundDesc,
                actionLabel = if (onAddByIdClick != null) socialExtra.addByIdOrQrAction else null,
                onActionClick = onAddByIdClick
            )
            return@Column
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            color = FiSurface,
            border = BorderStroke(0.75.dp, FiBorder.copy(alpha = 0.65f))
        ) {
            Column {
                visibleUsers.forEachIndexed { index, user ->
                    val status = friendStatusFor(user)
                    RegisteredUserRow(
                        user = user,
                        avatarUrl = resolveAvatar(user.uid, user.name, user.photoUrl),
                        friendStatus = status,
                        onlineGreen = FiMeshConnected,
                        onStartChat = { onStartChat(user) },
                        onAddFriend = if (onAddFriend != null && status == UserFriendStatus.NONE) {
                            { onAddFriend(user) }
                        } else {
                            null
                        }
                    )
                    if (index < visibleUsers.size - 1) {
                        HorizontalDivider(
                            color = FiBorder.copy(alpha = 0.6f),
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(start = 70.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RegisteredUserRow(
    user: RegisteredUser,
    avatarUrl: String?,
    friendStatus: UserFriendStatus,
    onlineGreen: Color,
    onStartChat: () -> Unit,
    onAddFriend: (() -> Unit)?
) {
    val socialStrings = LocalSocialStrings.current
    val socialExtra = LocalSocialExtraStrings.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("registered_user_row_${user.uid}")
            .clickable { onStartChat() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            UserAvatar(
                name = user.name,
                avatarUrl = avatarUrl,
                identifier = user.uid,
                modifier = Modifier.size(44.dp),
                fontSize = 15.sp
            )
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(if (user.isOnline) onlineGreen else FiSecondaryText.copy(alpha = 0.45f))
                    .border(2.dp, FiSurface, CircleShape)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = user.name,
                    style = FiTypography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = FiPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (user.isOnline) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(onlineGreen.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = socialExtra.onlineNowLabel,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = onlineGreen,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "${user.username} • #${user.shortUid}",
                style = FiTypography.bodySmall,
                color = FiSecondaryText,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(2.dp))

        // Friend status / Add friend icon button (clean monochrome, no box)
        when {
            onAddFriend != null -> {
                IconButton(
                    onClick = onAddFriend,
                    modifier = Modifier.testTag("add_friend_user_${user.uid}")
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = socialStrings.addFriend,
                        tint = FiPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            friendStatus == UserFriendStatus.PENDING_OUTGOING || friendStatus == UserFriendStatus.PENDING_INCOMING -> {
                Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.HourglassTop,
                        contentDescription = socialStrings.friendRequestPending,
                        tint = FiSecondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            friendStatus == UserFriendStatus.FRIEND -> {
                Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = socialStrings.alreadyFriend,
                        tint = onlineGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Primary monochrome inverted Start Chat pill button (48.dp touch target)
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("start_chat_user_${user.uid}")
                .clip(RoundedCornerShape(12.dp))
                .background(FiButtonContainer)
                .bounceClick(scaleDown = 0.95f, showRipple = true) { onStartChat() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Chat,
                    contentDescription = socialExtra.startChatAction,
                    tint = FiButtonContent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = socialExtra.startChatAction,
                    color = FiButtonContent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SignInToSearchCard(
    message: String,
    actionLabel: String,
    onSignInClick: (() -> Unit)?
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = FiSurface,
        border = BorderStroke(0.75.dp, FiBorder.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = null,
                tint = FiPrimary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = message,
                style = FiTypography.bodySmall,
                color = FiSecondaryText,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                modifier = Modifier.weight(1f)
            )
            if (onSignInClick != null) {
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sign_in_to_search_button")
                        .clip(RoundedCornerShape(12.dp))
                        .background(FiButtonContainer)
                        .bounceClick(scaleDown = 0.95f, showRipple = true) { onSignInClick() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = actionLabel,
                        color = FiButtonContent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyUserSearchCard(
    title: String,
    description: String,
    actionLabel: String?,
    onActionClick: (() -> Unit)?
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = FiSurface,
        border = BorderStroke(0.75.dp, FiBorder.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.PersonSearch,
                contentDescription = title,
                tint = FiSecondaryText,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = FiTypography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = FiPrimary,
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = FiTypography.bodySmall,
                color = FiSecondaryText,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("empty_search_add_by_id_button")
                        .clip(RoundedCornerShape(12.dp))
                        .background(FiSurfaceVariant)
                        .border(0.7.dp, FiBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .bounceClick(scaleDown = 0.95f, showRipple = true) { onActionClick() }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = actionLabel,
                        color = FiPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
