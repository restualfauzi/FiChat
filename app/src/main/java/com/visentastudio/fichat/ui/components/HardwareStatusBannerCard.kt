 package com.visentastudio.fichat.ui.components

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.R
import com.visentastudio.fichat.domain.model.MeshHardwareStatus
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiTextOnPrimary
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue

@Composable
fun HardwareStatusBannerCard(
    status: MeshHardwareStatus,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!status.needsAttention) return

    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var showDisclosure by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    if (showDisclosure) {
        ProminentDisclosureDialog(
            onAgree = {
                showDisclosure = false
                onRequestPermissions()
            },
            onDismiss = {
                showDisclosure = false
            }
        )
    }

    val title = when {
        !status.hasPermissions -> strings.disclosureTitle
        !status.isBluetoothEnabled -> strings.bluetoothOffWarning
        !status.isLocationEnabled -> strings.locationOffWarning
        else -> ""
    }

    val description = when {
        !status.hasPermissions -> strings.disclosureBleDesc
        !status.isBluetoothEnabled -> strings.disclosureBleDesc
        !status.isLocationEnabled -> strings.disclosureLocationDesc
        else -> ""
    }

    val buttonText = when {
        !status.hasPermissions -> strings.disclosureAccept
        !status.isBluetoothEnabled -> strings.disclosureAccept
        !status.isLocationEnabled -> strings.disclosureAccept
        else -> ""
    }

    val commonStrings = com.visentastudio.fichat.ui.localization.LocalCommonUiStrings.current

    val onClickAction: () -> Unit = {
        when {
            !status.hasPermissions -> showDisclosure = true
            !status.isBluetoothEnabled -> {
                try {
                    val intent = Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE)
                    context.startActivity(intent)
                } catch (_: Exception) {
                    try {
                        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                    } catch (_: Exception) {
                        Toast.makeText(context, commonStrings.openBluetoothSettings, Toast.LENGTH_LONG).show()
                    }
                }
            }
            !status.isLocationEnabled -> {
                try {
                    context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                } catch (_: Exception) {
                    Toast.makeText(context, commonStrings.openLocationSettings, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp)),
        color = FiSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, FiBorder, RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(id = R.drawable.bluetooth),
                    contentDescription = null,
                    tint = IosSystemBlue,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = FiTypography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = FiPrimary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = description,
                style = FiTypography.bodyMedium,
                color = FiSecondaryText,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onClickAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IosSystemBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = buttonText,
                    style = FiTypography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = FiTextOnPrimary,
                    fontSize = 13.sp
                )
            }
        }
    }
}
