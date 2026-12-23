package com.visentastudio.fichat.ui.tools

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.MeshAmber
import com.visentastudio.fichat.ui.theme.MeshCobalt
import com.visentastudio.fichat.ui.theme.SosCrimson
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val MORSE_MAP = mapOf(
    'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".",
    'F' to "..-.", 'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---",
    'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---",
    'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
    'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--",
    'Z' to "--..",
    '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--", '4' to "....-",
    '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----."
)

private val REVERSE_MORSE_MAP = MORSE_MAP.entries.associate { (k, v) -> v to k }

internal fun encodeToMorse(input: String): String {
    return input.uppercase().trim().split(Regex("\\s+")).joinToString(" / ") { word ->
        word.mapNotNull { MORSE_MAP[it] }.joinToString(" ")
    }
}

internal fun decodeFromMorse(morse: String): String {
    if (morse.isBlank()) return ""
    return morse.trim().split(Regex("\\s*/\\s*")).joinToString(" ") { word ->
        word.trim().split(Regex("\\s+")).mapNotNull { code ->
            REVERSE_MORSE_MAP[code]?.toString()
        }.joinToString("")
    }
}

private fun findTorchCameraId(cameraManager: CameraManager?): String? {
    cameraManager ?: return null
    return runCatching {
        cameraManager.cameraIdList.firstOrNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        } ?: cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()
}

private fun getDeviceVibrator(context: Context): Vibrator? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
}

@Composable
fun MorseToolDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
    val scope = rememberCoroutineScope()
    val cameraManager = remember(context) { context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager }
    var torchId by remember(cameraManager) { mutableStateOf<String?>(null) }
    val vibrator = remember(context) { getDeviceVibrator(context) }
    val toneGenerator = remember { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 80) }.getOrNull() }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Kirim, 1 = Terjemah & Tabel
    var textInput by remember { mutableStateOf("SOS") }
    var morseInput by remember { mutableStateOf("... --- ...") }
    var useTorch by remember { mutableStateOf(false) }
    var useSound by remember { mutableStateOf(true) }
    var useVibrate by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(false) }
    var isPulseOn by remember { mutableStateOf(false) }
    var playbackJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(cameraManager) {
        val found = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            findTorchCameraId(cameraManager)
        }
        torchId = found
        if (found != null) {
            useTorch = true
        }
    }

    val encoded = remember(textInput) { encodeToMorse(textInput) }
    val decoded = remember(morseInput) { decodeFromMorse(morseInput) }

    fun setTorchAsync(id: String?, enabled: Boolean) {
        if (id == null) return
        val mgr = cameraManager ?: return
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            runCatching { mgr.setTorchMode(id, enabled) }
        }
    }

    fun stopOutput() {
        playbackJob?.cancel()
        playbackJob = null
        isPlaying = false
        isPulseOn = false
        setTorchAsync(torchId, false)
        runCatching { toneGenerator?.stopTone() }
        runCatching { vibrator?.cancel() }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopOutput()
            runCatching { toneGenerator?.release() }
        }
    }

    fun startTransmission() {
        if (encoded.isBlank()) return
        stopOutput()
        isPlaying = true
        val unitMs = 150L
        val activeTorchId = torchId
        playbackJob = scope.launch {
            try {
                for (ch in encoded) {
                    when (ch) {
                        '.', '-' -> {
                            val dur = if (ch == '.') unitMs else unitMs * 3
                            isPulseOn = true
                            if (useTorch && activeTorchId != null) {
                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    runCatching { cameraManager?.setTorchMode(activeTorchId, true) }
                                }
                            }
                            if (useSound) runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, dur.toInt()) }
                            if (useVibrate) {
                                runCatching {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        vibrator?.vibrate(VibrationEffect.createOneShot(dur, VibrationEffect.DEFAULT_AMPLITUDE))
                                    } else {
                                        @Suppress("DEPRECATION")
                                        vibrator?.vibrate(dur)
                                    }
                                }
                            }
                            delay(dur)
                            isPulseOn = false
                            if (useTorch && activeTorchId != null) {
                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    runCatching { cameraManager?.setTorchMode(activeTorchId, false) }
                                }
                            }
                            delay(unitMs)
                        }
                        ' ' -> delay(unitMs * 2)
                        '/' -> delay(unitMs * 4)
                    }
                }
            } finally {
                stopOutput()
            }
        }
    }

    Dialog(
        onDismissRequest = {
            stopOutput()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("morse_tool_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = FiSurface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FlashlightOn,
                                contentDescription = null,
                                tint = if (isPulseOn) SosCrimson else MeshAmber,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = ts.morseDialogTitle,
                                style = FiTypography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FiPrimary
                            )
                            Text(
                                text = if (isPlaying) ts.morseTransmitting else ts.morseSubtitleIdle,
                                style = FiTypography.labelSmall,
                                color = if (isPlaying) SosCrimson else FiSecondaryText
                            )
                        }
                    }
                    IconButton(onClick = { stopOutput(); onDismiss() }) {
                        Icon(Icons.Default.Close, contentDescription = ts.close, tint = FiSecondaryText)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(FiSurfaceVariant)
                        .padding(3.dp)
                ) {
                    listOf(ts.morseTabTransmit, ts.morseTabDecode).forEachIndexed { idx, label ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selectedTab == idx) FiSurface else Color.Transparent)
                                .clickable { selectedTab = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == idx) FiPrimary else FiSecondaryText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (selectedTab == 0) {
                        OutlinedTextField(
                            value = textInput,
                            onValueChange = { if (it.length <= 24) textInput = it },
                            label = { Text(ts.morseTextInputLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("morse_text_input")
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                "SOS" to "SOS",
                                "HELP" to "HELP",
                                "OK" to "OK",
                                ts.morseWaterPreset to "WATER"
                            ).forEach { (display, ascii) ->
                                Surface(
                                    onClick = { textInput = ascii },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = FiSurfaceVariant,
                                    border = BorderStroke(0.5.dp, FiBorder)
                                ) {
                                    Text(
                                        text = display,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (ascii == "SOS") SosCrimson else FiPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = FiSurfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(0.5.dp, if (isPulseOn) MeshAmber else FiBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(if (isPulseOn) MeshAmber else FiBorder)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = encoded.ifBlank { "—" },
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FiPrimary,
                                    letterSpacing = 1.5.sp
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MorseOutputToggle(
                                icon = Icons.Rounded.FlashlightOn,
                                label = ts.morseToggleTorch,
                                selected = useTorch,
                                enabled = torchId != null,
                                onClick = { useTorch = !useTorch },
                                modifier = Modifier.weight(1f)
                            )
                            MorseOutputToggle(
                                icon = Icons.Rounded.VolumeUp,
                                label = ts.morseToggleSound,
                                selected = useSound,
                                onClick = { useSound = !useSound },
                                modifier = Modifier.weight(1f)
                            )
                            MorseOutputToggle(
                                icon = Icons.Rounded.Vibration,
                                label = ts.morseToggleVibrate,
                                selected = useVibrate,
                                onClick = { useVibrate = !useVibrate },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Button(
                            onClick = { if (isPlaying) stopOutput() else startTransmission() },
                            enabled = encoded.isNotBlank() && (useTorch || useSound || useVibrate),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("morse_play_stop_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPlaying) SosCrimson else FiButtonContainer,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isPlaying) ts.morseStopSignal else ts.morseTransmitButton,
                                fontWeight = FontWeight.Bold,
                                color = if (isPlaying) Color.White else FiButtonContent
                            )
                        }
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = FiSurfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(0.5.dp, FiBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = ts.morseInputLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FiSecondaryText
                                )
                                Text(
                                    text = morseInput.ifBlank { ts.morseInputPlaceholder },
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FiPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = ts.morseTranslationLabel(decoded.ifBlank { "—" }),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MeshCobalt
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("•" to ".", "—" to "-", ts.morseSpaceKey to " ", "/" to " / ").forEach { (label, token) ->
                                Surface(
                                    onClick = { morseInput += token },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = FiSurfaceVariant,
                                    border = BorderStroke(0.5.dp, FiBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(label, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = FiPrimary)
                                    }
                                }
                            }
                            IconButton(
                                onClick = { if (morseInput.isNotEmpty()) morseInput = morseInput.dropLast(1) }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = ts.delete, tint = SosCrimson)
                            }
                        }

                        Text(
                            text = ts.morseRefTitle,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = FiSecondaryText
                        )

                        val entries = remember { MORSE_MAP.entries.toList().chunked(3) }
                        entries.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                row.forEach { (ch, code) ->
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        color = FiSurfaceVariant.copy(alpha = 0.5f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(ch.toString(), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = FiPrimary)
                                            Text(code, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = FiSecondaryText)
                                        }
                                    }
                                }
                                repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MorseOutputToggle(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected && enabled) MeshCobalt.copy(alpha = 0.14f) else FiSurfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, if (selected && enabled) MeshCobalt else FiBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (!enabled) FiBorder else if (selected) MeshCobalt else FiSecondaryText,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (selected && enabled) FontWeight.Bold else FontWeight.Medium,
                color = if (!enabled) FiBorder else if (selected) MeshCobalt else FiSecondaryText
            )
        }
    }
}
