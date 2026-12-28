package com.gopointtech.nixhello.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Column
import com.gopointtech.nixdistraction.api.PermissionStatus
import com.gopointtech.nixdistraction.api.PermissionType
import com.gopointtech.nixhello.monitor.NixMonitor

internal enum class ChipStatus {
    GRANTED,
    DENIED,
    WHEN_IN_USE,
    RESTRICTED,
    NOT_DETERMINED,
}

internal fun mapBluetoothChip(status: PermissionStatus): ChipStatus =
    when (status) {
        PermissionStatus.AUTHORIZED -> ChipStatus.GRANTED
        PermissionStatus.DENIED -> ChipStatus.DENIED
        PermissionStatus.RESTRICTED -> ChipStatus.RESTRICTED
        PermissionStatus.NOT_DETERMINED -> ChipStatus.NOT_DETERMINED
        else -> ChipStatus.DENIED
    }

internal fun mapLocationChip(status: PermissionStatus): ChipStatus =
    when (status) {
        PermissionStatus.AUTHORIZED_ALWAYS -> ChipStatus.GRANTED
        PermissionStatus.AUTHORIZED ->
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) ChipStatus.GRANTED else ChipStatus.WHEN_IN_USE
        PermissionStatus.AUTHORIZED_WHEN_IN_USE,
        PermissionStatus.WHEN_IN_USE,
        -> ChipStatus.WHEN_IN_USE
        PermissionStatus.DENIED -> ChipStatus.DENIED
        PermissionStatus.RESTRICTED -> ChipStatus.RESTRICTED
        PermissionStatus.NOT_DETERMINED -> ChipStatus.NOT_DETERMINED
    }

internal fun permissionActionMessage(
    bluetooth: ChipStatus,
    location: ChipStatus,
): String? {
    val parts = mutableListOf<String>()
    if (bluetooth == ChipStatus.DENIED || bluetooth == ChipStatus.RESTRICTED) {
        parts += "Bluetooth is off"
    }
    when (location) {
        ChipStatus.DENIED, ChipStatus.RESTRICTED -> parts += "Location is off"
        ChipStatus.WHEN_IN_USE -> parts += "Location needs \"Allow all the time\""
        else -> Unit
    }
    if (parts.isEmpty()) return null
    return parts.joinToString(" · ") + " in Settings"
}

@Composable
fun PermissionStatusCard(
    monitor: NixMonitor,
    onOpenSettings: () -> Unit,
    onOpenBackgroundLocationSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = nixColors()
    val bt = mapBluetoothChip(monitor.permissionStatus(PermissionType.BLUETOOTH))
    val loc = mapLocationChip(monitor.permissionStatus(PermissionType.LOCATION))
    val actionMessage = permissionActionMessage(bt, loc)
    val onlyWhenInUse = actionMessage != null &&
        bt != ChipStatus.DENIED && bt != ChipStatus.RESTRICTED &&
        loc == ChipStatus.WHEN_IN_USE

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(14.dp), ambientColor = colors.cardShadow)
            .background(colors.card, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PermissionChip(
                title = "Bluetooth",
                leading = Icons.Filled.Bluetooth,
                status = bt,
                modifier = Modifier.weight(1f),
            )
            PermissionChip(
                title = "Location",
                // iOS uses SF Symbol location.fill (navigation arrow), not a map pin.
                leading = Icons.Filled.NearMe,
                status = loc,
                modifier = Modifier.weight(1f),
            )
        }
        if (actionMessage != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = colors.orange,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = actionMessage,
                    fontSize = 12.sp,
                    color = colors.secondaryText,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = {
                        if (onlyWhenInUse) onOpenBackgroundLocationSettings() else onOpenSettings()
                    },
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.orange),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 12.dp,
                        vertical = 0.dp,
                    ),
                ) {
                    Text(
                        text = "⚙ Settings",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionChip(
    title: String,
    leading: ImageVector,
    status: ChipStatus,
    modifier: Modifier = Modifier,
) {
    val colors = nixColors()
    val (statusColor, statusIcon, statusText) = when (status) {
        ChipStatus.GRANTED -> Triple(colors.green, Icons.Filled.CheckCircle, "granted")
        ChipStatus.DENIED, ChipStatus.RESTRICTED ->
            Triple(colors.red, Icons.Filled.Error, if (status == ChipStatus.RESTRICTED) "restricted" else "denied")
        ChipStatus.WHEN_IN_USE -> Triple(colors.orange, Icons.Filled.Warning, "when in use")
        ChipStatus.NOT_DETERMINED -> Triple(colors.gray, Icons.Filled.Help, "not determined")
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(statusColor.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .semantics { contentDescription = "$title: $statusText" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(leading, null, tint = statusColor, modifier = Modifier.size(12.dp))
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = statusColor,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(modifier = Modifier.width(2.dp))
        Icon(statusIcon, null, tint = statusColor, modifier = Modifier.size(14.dp))
    }
}
