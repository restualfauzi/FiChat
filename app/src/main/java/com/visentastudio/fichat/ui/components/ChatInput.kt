package com.visentastudio.fichat.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.R
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTextOnPrimary
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue

@Composable
fun ChatInput(
    onSendMessage: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    replyingToMessage: MeshMessage? = null,
    onCancelReply: () -> Unit = {},
    isRecordingVoiceNote: Boolean = false,
    recordingDurationMs: Long = 0L,
    recordingAmplitudes: List<Float> = emptyList(),
    onStartVoiceNote: () -> Unit = {},
    onStopVoiceNote: () -> Unit = {},
    onDiscardVoiceNote: () -> Unit = {},
    onMaxVoiceNoteReached: () -> Unit = {},
    selectedVoiceFilter: com.visentastudio.fichat.data.media.VoiceFilterType = com.visentastudio.fichat.data.media.VoiceFilterType.NORMAL,
    onSelectVoiceFilter: (com.visentastudio.fichat.data.media.VoiceFilterType) -> Unit = {},
    onSendImage: (String) -> Unit = {},
    onSendLocation: () -> Unit = {},
    onSendFile: () -> Unit = {},
    isCloud: Boolean = false,
    isPremium: Boolean = false,
    lockMediaForPro: Boolean = false,
    onRequirePremium: () -> Unit = {},
    languageCode: String = java.util.Locale.getDefault().language,
    onTextChanged: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val socialStrings = com.visentastudio.fichat.ui.localization.LocalSocialStrings.current
    val mediaRequiresPro = !isPremium && (isCloud || lockMediaForPro)
    var text by remember { mutableStateOf("") }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var showVoiceFilterBar by remember { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var isSelfDestructMode by remember { mutableStateOf(false) }
    val isSendEnabled = text.isNotBlank()

    var pendingCameraFile by remember { mutableStateOf<java.io.File?>(null) }
    var pendingCameraUri by remember { mutableStateOf<android.net.Uri?>(null) }

    fun handleSelectedImageUri(uri: android.net.Uri) {
        val base64 = if (isCloud) {
            com.visentastudio.fichat.ui.tools.ImageUtils.uriToCloudImageBase64(context, uri)
        } else {
            com.visentastudio.fichat.ui.tools.ImageUtils.uriToBase64(context, uri)
        }
        if (base64 != null) {
            if (isCloud) {
                android.widget.Toast.makeText(
                    context,
                    socialStrings.cloudImageCompressedHint,
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
            onSendImage(base64)
        }
    }

    val galleryPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            handleSelectedImageUri(uri)
        }
    }

    val cameraLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val capturedUri = pendingCameraUri
        val capturedFile = pendingCameraFile
        pendingCameraUri = null
        pendingCameraFile = null
        try {
            if (success && capturedUri != null) {
                handleSelectedImageUri(capturedUri)
            }
        } finally {
            runCatching { capturedFile?.delete() }
        }
    }

    fun launchSystemCamera() {
        try {
            val captureDir = java.io.File(context.cacheDir, "camera_captures").apply { mkdirs() }
            val photoFile = java.io.File(captureDir, "fichat_photo_${System.currentTimeMillis()}.jpg")
            val photoUri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            pendingCameraFile = photoFile
            pendingCameraUri = photoUri
            cameraLauncher.launch(photoUri)
        } catch (_: Exception) {
            pendingCameraFile?.let { runCatching { it.delete() } }
            pendingCameraFile = null
            pendingCameraUri = null
            val fallbackMsg = if (languageCode == "id") {
                "Kamera tidak tersedia di perangkat ini"
            } else {
                "Camera is unavailable on this device"
            }
            android.widget.Toast.makeText(context, fallbackMsg, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            launchSystemCamera()
        } else {
            val deniedMsg = if (languageCode == "id") {
                "Izin kamera diperlukan untuk mengambil foto langsung"
            } else {
                "Camera permission is required to take a photo"
            }
            android.widget.Toast.makeText(context, deniedMsg, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val fileLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            val base64 = if (isCloud) {
                com.visentastudio.fichat.ui.tools.ImageUtils.fileUriToCloudBase64(
                    context = context,
                    uri = uri,
                    maxCompressedBytes = 64 * 1024,
                    tooLargeMessage = socialStrings.cloudFileTooLarge(64)
                )
            } else {
                com.visentastudio.fichat.ui.tools.ImageUtils.fileUriToMeshPayload(context, uri)
            }
            if (base64 != null) {
                onSendImage(base64)
            }
        }
    }

    if (showAttachmentSheet) {
        IosAttachmentSheet(
            isSelfDestructActive = isSelfDestructMode,
            isCloud = isCloud,
            isPremium = isPremium,
            lockMedia = mediaRequiresPro,
            onDismissRequest = { showAttachmentSheet = false },
            onToggleSelfDestruct = {
                if (isPremium) {
                    isSelfDestructMode = !isSelfDestructMode
                } else {
                    onRequirePremium()
                }
            },
            onCameraClick = {
                if (mediaRequiresPro) {
                    onRequirePremium()
                } else {
                    val hasCameraPerm = androidx.core.content.ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.CAMERA
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                    if (hasCameraPerm) {
                        launchSystemCamera()
                    } else {
                        cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
                    }
                }
            },
            onGalleryClick = {
                if (mediaRequiresPro) {
                    onRequirePremium()
                } else {
                    galleryPickerLauncher.launch(
                        androidx.activity.result.PickVisualMediaRequest(
                            androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                        )
                    )
                }
            },
            onLocationClick = {
                onSendLocation()
            },
            onFileClick = {
                if (mediaRequiresPro) {
                    onRequirePremium()
                } else {
                    fileLauncher.launch("*/*")
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(FiSurface)
    ) {
        HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

        // Reply Banner (smooth spring reveal)
        AnimatedVisibility(
            visible = replyingToMessage != null,
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(140)) + fadeOut(tween(120))
        ) {
            val activeReply = replyingToMessage
            if (activeReply != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FiBorder.copy(alpha = 0.2f))
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(28.dp)
                                .background(FiPrimary, RoundedCornerShape(2.dp))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = "${strings.replyingTo} ${activeReply.senderName}",
                                style = FiTypography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = FiPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeReply.content,
                                style = FiTypography.bodySmall,
                                color = FiSecondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                            onCancelReply()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.cancel,
                            tint = FiSecondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Live Voice Effect Filter Bar (auto-opens during voice note recording, or toggled via FX button)
        AnimatedVisibility(
            visible = isRecordingVoiceNote || (showVoiceFilterBar && !isSendEnabled),
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(140)) + fadeOut(tween(120))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FiSurfaceVariant.copy(alpha = 0.35f))
                    .padding(top = 6.dp, bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isRecordingVoiceNote) "LIVE VOICE FX" else "VOICE NOTE FX",
                        style = FiTypography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = FiSecondaryText
                    )
                    if (selectedVoiceFilter != com.visentastudio.fichat.data.media.VoiceFilterType.NORMAL) {
                        VoiceFilterActivePill(
                            filter = selectedVoiceFilter,
                            showRogerHint = true
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                VoiceFilterChipBar(
                    selectedFilter = selectedVoiceFilter,
                    onSelectFilter = onSelectVoiceFilter,
                    isLiveActive = isRecordingVoiceNote
                )
            }
        }

        // Main Input Bar
        if (isRecordingVoiceNote) {
            val vnStrings = remember(languageCode) {
                com.visentastudio.fichat.ui.localization.voiceNoteFeedbackFor(languageCode)
            }
            val maxMs = com.visentastudio.fichat.data.media.VoiceNoteManager.MAX_DURATION_MS
            val nearLimit = recordingDurationMs >= maxMs - 10_000L
            val accentRed = Color(0xFFFF3B30)
            val warningAmber = Color(0xFFF59E0B)
            val indicatorColor = if (nearLimit) warningAmber else accentRed
            val pulseTransition = rememberInfiniteTransition(label = "voice_rec_pulse")
            val pulseAlpha by pulseTransition.animateFloat(
                initialValue = 1f,
                targetValue = 0.25f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 600),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "voice_rec_alpha"
            )

            LaunchedEffect(isRecordingVoiceNote, recordingDurationMs) {
                if (isRecordingVoiceNote && recordingDurationMs >= maxMs) {
                    onMaxVoiceNoteReached()
                    onStopVoiceNote()
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Discard Recording Button (48dp touch target)
                IconButton(
                    onClick = { onDiscardVoiceNote() },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("voice_note_discard_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = vnStrings.discardVoiceNoteDesc,
                        tint = accentRed,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Active Recording Pill: pulsing dot + live timer + real mic waveform bars
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(21.dp))
                        .background(indicatorColor.copy(alpha = 0.12f))
                        .border(1.dp, indicatorColor.copy(alpha = 0.35f), RoundedCornerShape(21.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .alpha(pulseAlpha)
                            .clip(CircleShape)
                            .background(indicatorColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${formatVoiceDuration(recordingDurationMs)} / ${formatVoiceDuration(maxMs)}",
                        style = FiTypography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = indicatorColor,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.End)
                    ) {
                        val barCount = 18
                        val displayBars = remember(recordingAmplitudes) {
                            val trimmed = recordingAmplitudes.takeLast(barCount)
                            if (trimmed.size < barCount) {
                                List(barCount - trimmed.size) { 0.14f } + trimmed
                            } else {
                                trimmed
                            }
                        }
                        displayBars.forEach { level ->
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height((4f + 18f * level.coerceIn(0.12f, 1f)).dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(indicatorColor.copy(alpha = if (level > 0.16f) 0.9f else 0.32f))
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Stop & Send Voice Note Button (48dp touch target)
                IconButton(
                    onClick = { onStopVoiceNote() },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("voice_note_send_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(accentRed),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.send),
                            contentDescription = vnStrings.sendVoiceNoteDesc,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Attachment Plus Button (+) — always accessible in both Mesh and Cloud, no idle background box
                IconButton(
                    onClick = {
                        com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                        showAttachmentSheet = true
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .then(
                            if (isSelfDestructMode) {
                                Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF3B30))
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = strings.shareAttachmentsTitle,
                        tint = if (isSelfDestructMode) Color.White else FiPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Text Input Field
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(FiSurface)
                        .border(1.dp, if (isSelfDestructMode) Color(0xFFFF3B30) else FiBorder, RoundedCornerShape(22.dp))
                        .padding(start = 14.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (text.isEmpty()) {
                                Text(
                                    text = if (isSelfDestructMode) strings.secretMessageHint else strings.typeMessageHint,
                                    style = FiTypography.bodyMedium,
                                    color = if (isSelfDestructMode) Color(0xFFFF3B30).copy(alpha = 0.7f) else FiSecondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val maxChatLength = 500
                            BasicTextField(
                                value = text,
                                onValueChange = { input ->
                                    if (input.length <= maxChatLength) {
                                        text = input
                                        onTextChanged(input)
                                    } else {
                                        android.widget.Toast.makeText(context, strings.messageLimitReached, android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                },
                                textStyle = FiTypography.bodyMedium.copy(color = FiPrimary),
                                cursorBrush = SolidColor(if (isSelfDestructMode) Color(0xFFFF3B30) else FiPrimary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        if (isSendEnabled) {
                                            onSendMessage(text, isSelfDestructMode)
                                            text = ""
                                            onTextChanged("")
                                            showEmojiPicker = false
                                            isSelfDestructMode = false
                                        }
                                    }
                                ),
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (text.length > 400) {
                            Text(
                                text = "${text.length}/500",
                                style = FiTypography.labelSmall,
                                fontSize = 10.sp,
                                color = if (text.length >= 500) Color(0xFFFF3B30) else FiSecondaryText,
                                modifier = Modifier.padding(end = 2.dp)
                            )
                        }

                        if (!isSendEnabled && !mediaRequiresPro) {
                            VoiceFilterToggleButton(
                                selectedFilter = selectedVoiceFilter,
                                isExpanded = showVoiceFilterBar,
                                onClick = {
                                    showVoiceFilterBar = !showVoiceFilterBar
                                    if (showVoiceFilterBar) showEmojiPicker = false
                                }
                            )
                        }

                        IconButton(
                            onClick = {
                                com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                                showEmojiPicker = !showEmojiPicker
                                if (showEmojiPicker) showVoiceFilterBar = false
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.SentimentSatisfiedAlt,
                                contentDescription = "Emoji",
                                tint = if (showEmojiPicker) FiPrimary else FiSecondaryText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(2.dp))

                // Send / Voice Note button — smooth spring morph + haptic feedback
                IconButton(
                    onClick = {
                        if (isSendEnabled) {
                            com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performClick(context)
                            onSendMessage(text, isSelfDestructMode)
                            text = ""
                            onTextChanged("")
                            showEmojiPicker = false
                            isSelfDestructMode = false
                        } else if (mediaRequiresPro) {
                            com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                            onRequirePremium()
                        } else {
                            com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performHeavyClick(context)
                            onStartVoiceNote()
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(if (isSendEnabled) "chat_send_button" else "chat_voice_note_button")
                ) {
                    AnimatedContent(
                        targetState = isSendEnabled,
                        transitionSpec = {
                            (scaleIn(
                                initialScale = 0.72f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            ) + fadeIn(tween(140))) togetherWith
                                (scaleOut(targetScale = 0.72f, animationSpec = tween(110)) + fadeOut(tween(110)))
                        },
                        label = "sendOrMicMorph"
                    ) { sendActive ->
                        if (sendActive) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelfDestructMode) Color(0xFFFF3B30) else FiButtonContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.send),
                                    contentDescription = "Send",
                                    tint = if (isSelfDestructMode) Color.White else FiButtonContent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier.size(30.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "Voice Note",
                                    tint = when {
                                        mediaRequiresPro -> FiSecondaryText
                                        selectedVoiceFilter != com.visentastudio.fichat.data.media.VoiceFilterType.NORMAL -> Color(selectedVoiceFilter.accentHex)
                                        else -> FiPrimary
                                    },
                                    modifier = Modifier.size(24.dp)
                                )
                                if (mediaRequiresPro) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(FiSurfaceVariant)
                                            .border(0.75.dp, FiBorder, CircleShape)
                                            .align(Alignment.TopEnd),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "PRO",
                                            tint = FiPrimary,
                                            modifier = Modifier.size(9.dp)
                                        )
                                    }
                                } else if (selectedVoiceFilter != com.visentastudio.fichat.data.media.VoiceFilterType.NORMAL) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(selectedVoiceFilter.accentHex))
                                            .align(Alignment.TopEnd)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // iOS Emoji Picker Panel (smooth spring reveal)
        AnimatedVisibility(
            visible = showEmojiPicker,
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(tween(160)),
            exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
        ) {
            IosEmojiPicker(
                onEmojiSelected = { emoji ->
                    com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                    text += emoji
                },
                onBackspace = {
                    if (text.isNotEmpty()) {
                        text = text.dropLast(1)
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IosAttachmentSheet(
    isSelfDestructActive: Boolean,
    isCloud: Boolean = false,
    isPremium: Boolean = false,
    lockMedia: Boolean = false,
    onDismissRequest: () -> Unit,
    onToggleSelfDestruct: () -> Unit,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onLocationClick: () -> Unit,
    onFileClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = FiSurface,
        contentColor = FiPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 4.dp)
        ) {
            Text(
                text = strings.shareAttachmentsTitle,
                style = FiTypography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = FiPrimary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .border(0.5.dp, FiBorder, RoundedCornerShape(20.dp)),
                color = FiSurfaceVariant.copy(alpha = 0.55f)
            ) {
                Column {
                    AttachmentSheetRow(
                        icon = Icons.Default.CameraAlt,
                        iconTint = IosSystemBlue,
                        label = strings.cameraAndPhotos,
                        locked = lockMedia,
                        onClick = {
                            onDismissRequest()
                            onCameraClick()
                        }
                    )
                    HorizontalDivider(color = FiBorder.copy(alpha = 0.6f), thickness = 0.5.dp)

                    AttachmentSheetRow(
                        icon = Icons.Default.Image,
                        iconTint = Color(0xFF10B981),
                        label = strings.photoGallery,
                        locked = lockMedia,
                        onClick = {
                            onDismissRequest()
                            onGalleryClick()
                        }
                    )
                    HorizontalDivider(color = FiBorder.copy(alpha = 0.6f), thickness = 0.5.dp)

                    AttachmentSheetRow(
                        icon = Icons.Default.LocationOn,
                        iconTint = Color(0xFFF59E0B),
                        label = strings.sharePreciseLocation,
                        locked = false,
                        onClick = {
                            onDismissRequest()
                            onLocationClick()
                        }
                    )
                    HorizontalDivider(color = FiBorder.copy(alpha = 0.6f), thickness = 0.5.dp)

                    AttachmentSheetRow(
                        icon = Icons.AutoMirrored.Filled.InsertDriveFile,
                        iconTint = FiPrimary,
                        label = strings.documentsAndFiles,
                        locked = lockMedia,
                        onClick = {
                            onDismissRequest()
                            onFileClick()
                        }
                    )

                    if (!isCloud) {
                        HorizontalDivider(color = FiBorder.copy(alpha = 0.6f), thickness = 0.5.dp)
                        AttachmentSheetRow(
                            icon = Icons.Default.LocalFireDepartment,
                            iconTint = Color(0xFFFF3B30),
                            label = if (isSelfDestructActive) strings.turnOffSecretMessage else strings.secretMessageAutoDelete,
                            labelColor = Color(0xFFFF3B30),
                            locked = !isPremium,
                            onClick = {
                                onDismissRequest()
                                onToggleSelfDestruct()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun AttachmentSheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    label: String,
    labelColor: Color = FiPrimary,
    locked: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(scaleDown = 0.98f, showRipple = true, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = FiTypography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = labelColor,
            modifier = Modifier.weight(1f)
        )
        if (locked) {
            com.visentastudio.fichat.ui.subscription.PremiumLockBadge(
                label = "PRO",
                compact = true
            )
        }
    }
}

@Composable
fun IosPremiumRequiredDialog(
    onDismissRequest: () -> Unit,
    onUpgradeClick: () -> Unit
) {
    val commonStrings = com.visentastudio.fichat.ui.localization.LocalCommonUiStrings.current
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismissRequest,
        properties = androidx.compose.ui.window.DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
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
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFD700).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Premium Feature",
                        tint = Color(0xFFFFB300),
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "🔒 ${commonStrings.premiumDialogTitle}",
                    style = FiTypography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FiPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = commonStrings.premiumDialogBody,
                    style = FiTypography.bodySmall,
                    color = FiSecondaryText,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Upgrade Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFFB300))
                        .clickable {
                            onDismissRequest()
                            onUpgradeClick()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "⚡ ${commonStrings.premiumDialogUpgrade}",
                        style = FiTypography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Cancel Button
                val strings = LocalAppStrings.current
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .clickable { onDismissRequest() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.later,
                        style = FiTypography.bodySmall,
                        color = FiSecondaryText
                    )
                }
            }
        }
    }
}
