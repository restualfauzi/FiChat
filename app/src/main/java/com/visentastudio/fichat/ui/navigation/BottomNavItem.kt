package com.visentastudio.fichat.ui.navigation

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.ui.graphics.vector.ImageVector
import com.visentastudio.fichat.R

sealed class BottomNavItem(
    val route: String,
    val title: String,
    @DrawableRes val iconResId: Int? = null,
    val iconVector: ImageVector? = null
) {
    data object Chat : BottomNavItem(
        route = "chat",
        title = "Chats",
        iconResId = R.drawable.message
    )

    data object ActiveUsers : BottomNavItem(
        route = "active_users",
        title = "Users",
        iconVector = Icons.Default.WifiTethering
    )

    data object Maps : BottomNavItem(
        route = "maps",
        title = "Map",
        iconResId = R.drawable.map
    )

    data object Tools : BottomNavItem(
        route = "tools",
        title = "Tools",
        iconVector = Icons.Default.Build
    )

    data object Profile : BottomNavItem(
        route = "profile",
        title = "Profile",
        iconResId = R.drawable.user
    )

    companion object {
        val items by lazy { listOf(Chat, ActiveUsers, Maps, Tools, Profile) }
    }
}
