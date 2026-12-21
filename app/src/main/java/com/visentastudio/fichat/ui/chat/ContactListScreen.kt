package com.visentastudio.fichat.ui.chat

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.visentastudio.fichat.data.local.entity.ContactEntity
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.domain.model.MeshStatus
import com.visentastudio.fichat.domain.model.UserProfile
import com.visentastudio.fichat.ui.components.GradientAvatar
import com.visentastudio.fichat.ui.components.UserAvatar
import com.visentastudio.fichat.ui.components.MeshStatusDot
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue
import com.visentastudio.fichat.ui.theme.IosSystemRed

@Composable
fun ContactListScreen(
    viewModel: ContactListViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToPrivateChat: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val currentUser by viewModel.currentUser.collectAsState()
    val localContacts by viewModel.contacts.collectAsState()
    val blockedContacts by viewModel.blockedContacts.collectAsState()
    val connectedDevices by viewModel.connectedDevices.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val displayContacts = remember(localContacts, currentUser) {
        localContacts.filter { it.id != currentUser.id }
    }

    val filteredContacts = remember(displayContacts, searchQuery) {
        if (searchQuery.isBlank()) {
            displayContacts
        } else {
            val query = searchQuery.trim().lowercase()
            displayContacts.filter { contact ->
                contact.name.lowercase().contains(query) ||
                contact.username.lowercase().contains(query) ||
                contact.id.lowercase().contains(query)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FiBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
        // iOS Style Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(FiSurfaceVariant)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.back,
                        tint = IosSystemBlue
                    )
                }
                Text(
                    text = strings.dmAndContactsTitle,
                    style = FiTypography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = FiPrimary,
                    fontSize = 20.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(color = FiBorder, thickness = 0.5.dp)
        }

        // Search Bar & Manual Add Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFE5E5EA).copy(alpha = 0.6f))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = strings.search,
                        tint = FiSecondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = strings.searchContactsHint,
                                style = FiTypography.bodyMedium,
                                color = FiSecondaryText,
                                fontSize = 13.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            textStyle = FiTypography.bodyMedium.copy(color = FiPrimary, fontSize = 13.sp),
                            singleLine = true,
                            cursorBrush = SolidColor(IosSystemBlue),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear",
                            tint = FiSecondaryText,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { searchQuery = "" }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // + Manual Add Button
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(FiButtonContainer)
                    .clickable { showAddDialog = true }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "+ ID",
                    color = FiButtonContent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // SECTION: ALL SAVED CONTACTS LIST
            item {
                Text(
                    text = "${strings.contactListSection} (${filteredContacts.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = FiSecondaryText,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )

                if (filteredContacts.isEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(1.dp, RoundedCornerShape(18.dp))
                            .clip(RoundedCornerShape(18.dp)),
                        color = FiSurface
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) strings.noFriendsFound else strings.noSavedContacts,
                                style = FiTypography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FiPrimary,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.contactsEmptyDesc,
                                style = FiTypography.bodySmall,
                                color = FiSecondaryText,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp
                            )
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(18.dp))
                            .clip(RoundedCornerShape(18.dp)),
                        color = FiSurface
                    ) {
                        Column {
                            filteredContacts.forEachIndexed { index, contact ->
                                SavedContactItem(
                                    contact = contact,
                                    connectedDevices = connectedDevices,
                                    onClick = { onNavigateToPrivateChat(contact.id, contact.name) },
                                    onDeleteContact = { viewModel.deleteContact(contact.id) },
                                    onBlockContact = { viewModel.blockContact(contact.id) }
                                )
                                if (index < filteredContacts.size - 1) {
                                    HorizontalDivider(color = FiBorder, thickness = 0.5.dp, modifier = Modifier.padding(start = 64.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 3. SECTION: PENGGUNA DIBLOKIR
            if (blockedContacts.isNotEmpty()) {
                item {
                    Text(
                        text = "${strings.blockedUsersSection} (${blockedContacts.size})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = IosSystemRed,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(18.dp))
                            .clip(RoundedCornerShape(18.dp)),
                        color = FiSurface
                    ) {
                        Column {
                            blockedContacts.forEachIndexed { index, contact ->
                                BlockedContactItem(
                                    contact = contact,
                                    onUnblock = { viewModel.unblockContact(contact.id) }
                                )
                                if (index < blockedContacts.size - 1) {
                                    HorizontalDivider(color = FiBorder, thickness = 0.5.dp, modifier = Modifier.padding(start = 64.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Add Contact By ID Dialog
    if (showAddDialog) {
        AddContactManualDialog(
            onDismissRequest = { showAddDialog = false },
            onAdd = { id, name, username ->
                viewModel.addContactByUid(id, name, username)
                showAddDialog = false
            }
        )
    }
    }
}

@Composable
private fun SavedContactItem(
    contact: ContactEntity,
    connectedDevices: List<com.visentastudio.fichat.domain.model.MeshDevice>,
    onClick: () -> Unit,
    onDeleteContact: () -> Unit,
    onBlockContact: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showMenu by remember { mutableStateOf(false) }

    val isConnected = remember(connectedDevices, contact.id, contact.name) {
        connectedDevices.any { dev ->
            if (!dev.isConnected) return@any false
            val devId = dev.id.trim()
            val cId = contact.id.trim()
            val cName = contact.name.trim().lowercase()
            val dName = dev.name.trim().lowercase()

            devId == cId ||
            (devId.length >= 8 && cId.length >= 8 && (devId.startsWith(cId) || cId.startsWith(devId))) ||
            com.visentastudio.fichat.domain.model.formatDisplayUid(devId) == com.visentastudio.fichat.domain.model.formatDisplayUid(cId) ||
            (dName.isNotBlank() && !dName.startsWith("fichat node") && cName.isNotBlank() && dName == cName)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            UserAvatar(
                name = contact.name,
                avatarUrl = contact.photoUrl,
                identifier = contact.id,
                modifier = Modifier.size(44.dp),
                fontSize = 16.sp
            )
            MeshStatusDot(
                status = if (isConnected) MeshStatus.CONNECTED else MeshStatus.DISCONNECTED,
                size = 12.dp,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = FiTypography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = FiPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (isConnected) "${contact.username} • ${strings.activeConnected}" else "${contact.username} • ${strings.offline}",
                style = FiTypography.bodySmall,
                color = if (isConnected) Color(0xFF34C759) else FiSecondaryText,
                fontSize = 12.sp
            )
        }

        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = strings.editProfile,
                    tint = FiSecondaryText
                )
            }

            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text(strings.removeFriend, color = IosSystemRed, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = IosSystemRed, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        showMenu = false
                        onDeleteContact()
                    }
                )

                DropdownMenuItem(
                    text = { Text(strings.blockUser, color = IosSystemRed, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, tint = IosSystemRed, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        showMenu = false
                        onBlockContact()
                    }
                )
            }
        }
    }
}

@Composable
private fun BlockedContactItem(
    contact: ContactEntity,
    onUnblock: () -> Unit
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UserAvatar(
            name = contact.name,
            avatarUrl = contact.photoUrl,
            identifier = contact.id,
            modifier = Modifier.size(44.dp),
            fontSize = 16.sp
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = FiTypography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = FiPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${contact.username} • ${strings.blockedLabel}",
                style = FiTypography.bodySmall,
                color = IosSystemRed,
                fontSize = 12.sp
            )
        }

        // Unblock Button
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(FiButtonContainer)
                .clickable { onUnblock() }
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = strings.unblock,
                color = FiButtonContent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AddContactManualDialog(
    onDismissRequest: () -> Unit,
    onAdd: (id: String, name: String, username: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var idInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier
                .width(300.dp)
                .shadow(24.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .border(0.5.dp, FiBorder, RoundedCornerShape(20.dp)),
            color = FiSurface
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = strings.startDirectChatById,
                    style = FiTypography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FiPrimary,
                    fontSize = 17.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = idInput,
                    onValueChange = { idInput = it },
                    label = { Text(strings.nodeIdLabel) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = IosSystemBlue),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(strings.friendNameLabel) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = IosSystemBlue),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = strings.cancel,
                        color = IosSystemRed,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clickable { onDismissRequest() }
                            .padding(8.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = strings.save,
                        color = IosSystemBlue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable(enabled = idInput.isNotBlank() && nameInput.isNotBlank()) {
                                onAdd(idInput.trim(), nameInput.trim(), "@${nameInput.lowercase().replace(" ", "_")}")
                            }
                            .padding(8.dp)
                    )
                }
            }
        }
    }
}
