package com.gopointtech.nixhello.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gopointtech.nixdistraction.api.ExceptionType
import com.gopointtech.nixdistraction.api.LicenseStatus
import com.gopointtech.nixhello.monitor.NixMonitor
import kotlinx.coroutines.delay
import java.time.Instant

@Composable
fun StatusCard(
    monitor: NixMonitor,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(monitor) {
        while (true) {
            delay(60_000L)
            monitor.refreshLicense()
        }
    }
    val colors = nixColors()
    val connected = monitor.isConnected

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(20.dp), ambientColor = colors.cardShadow)
            .background(colors.card, RoundedCornerShape(20.dp))
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ConnectionDot(connected = connected, cardColor = colors.card)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (connected) "NIX Connected" else "Waiting for NIX",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryText,
                )
                Text(
                    text = if (connected) "Monitoring active" else "Searching for beacon...",
                    fontSize = 14.sp,
                    color = colors.secondaryText,
                )
            }
            val isGrace = monitor.licenseInfo?.status == LicenseStatus.GRACE
            if (isGrace) {
                GraceBadge()
                Spacer(modifier = Modifier.width(8.dp))
            } else if (monitor.isLicenseValid) {
                LicensedBadge()
                Spacer(modifier = Modifier.width(8.dp))
            }
            Icon(
                imageVector = Icons.Filled.SettingsInputAntenna,
                contentDescription = null,
                tint = if (connected) NixPalette.NixCyan else colors.grayDot,
                modifier = Modifier.size(28.dp),
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 10.dp),
            color = colors.separator,
        )

        if (!monitor.isLicenseValid || monitor.licenseInfo?.status == LicenseStatus.GRACE) {
            LicenseStatusSection(monitor = monitor)
            Spacer(modifier = Modifier.height(8.dp))
        }

        BeaconStatusSection(
            exception = monitor.currentException,
            connected = monitor.isConnected,
        )
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = colors.separator,
        )
        // No Location coordinates section: product decision — SDK does not expose
        // GPS to hosts (Play notes: location is only for BLE scanning). Permission
        // chips, setup Location step, and Always reminder remain elsewhere.
        LastEventSection(monitor = monitor)
    }
}

@Composable
private fun ConnectionDot(connected: Boolean, cardColor: Color) {
    val colors = nixColors()
    val fill = if (connected) NixPalette.NixCyan else colors.grayDot
    Box(
        modifier = Modifier.size(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (connected) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(NixPalette.NixCyan.copy(alpha = 0.40f), CircleShape),
            )
        }
        Box(
            modifier = Modifier
                .size(16.dp)
                .background(fill, CircleShape)
                .border(3.dp, cardColor, CircleShape),
        )
    }
}

@Composable
private fun LicensedBadge() {
    val colors = nixColors()
    Row(
        modifier = Modifier
            .background(colors.green.copy(alpha = 0.15f), RoundedCornerShape(50))
            .border(1.dp, colors.green.copy(alpha = 0.30f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Shield,
            contentDescription = null,
            tint = colors.green,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = "Licensed",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.green,
        )
    }
}

@Composable
private fun GraceBadge() {
    val colors = nixColors()
    Row(
        modifier = Modifier
            .background(colors.orange.copy(alpha = 0.15f), RoundedCornerShape(50))
            .border(1.dp, colors.orange.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = null,
            tint = colors.orange,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = "Grace period",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.orange,
        )
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(bottom = 8.dp),
    ) {
        Icon(icon, null, tint = NixPalette.NixCyan, modifier = Modifier.size(14.dp))
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = NixPalette.NixCyan,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
private fun InnerTile(content: @Composable () -> Unit) {
    val colors = nixColors()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.tile, RoundedCornerShape(10.dp))
            .padding(vertical = 10.dp, horizontal = 12.dp),
    ) {
        content()
    }
}

@Composable
private fun LicenseStatusSection(monitor: NixMonitor) {
    val colors = nixColors()
    SectionHeader(Icons.Filled.Key, "LICENSE STATUS")
    InnerTile {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = monitor.licenseStatusLabel,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primaryText,
                )
                if (monitor.licenseDetail.isNotBlank()) {
                    Text(
                        text = monitor.licenseDetail,
                        fontSize = 14.sp,
                        color = colors.secondaryText,
                    )
                }
            }
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = colors.orange,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

internal data class BeaconVisual(
    val displayName: String,
    val icon: ImageVector,
    val color: Color,
)

internal fun beaconVisual(type: ExceptionType, colors: NixPalette.Colors): BeaconVisual =
    when (type) {
        ExceptionType.BLUETOOTH_OFF ->
            BeaconVisual("Bluetooth Off", Icons.Filled.Warning, colors.orange)
        ExceptionType.NIX_PAUSED ->
            BeaconVisual("Monitoring Paused", Icons.Filled.PauseCircle, colors.yellow)
        ExceptionType.NIX_CONNECTED ->
            BeaconVisual("Connected", Icons.Filled.CheckCircle, NixPalette.NixCyan)
        ExceptionType.NIX_DISCONNECTED ->
            BeaconVisual("Disconnected", Icons.Filled.Error, colors.red)
        ExceptionType.LOCATION_SERVICES_OFF ->
            BeaconVisual("Location Services Off", Icons.Filled.Warning, colors.orange)
        ExceptionType.SCREEN_LOCKED ->
            BeaconVisual("Screen Locked", Icons.Filled.Lock, colors.blue)
        ExceptionType.SCREEN_UNLOCKED ->
            BeaconVisual("Screen Unlocked", Icons.Filled.LockOpen, NixPalette.NixCyan)
        ExceptionType.NONE ->
            BeaconVisual("Ready", Icons.Filled.CheckCircleOutline, colors.gray)
    }

@Composable
private fun BeaconStatusSection(exception: ExceptionType, connected: Boolean) {
    val colors = nixColors()
    // Title/icon follow currentException (iOS ContentView); subtitle uses connection.
    val visual = beaconVisual(exception, colors)
    SectionHeader(Icons.Filled.WifiTethering, "BEACON STATUS")
    InnerTile {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = visual.icon,
                contentDescription = null,
                tint = visual.color,
                modifier = Modifier
                    .width(24.dp)
                    .size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = visual.displayName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primaryText,
                )
                Text(
                    text = if (connected) "Signal strength: Good" else "Ensure beacon is in range",
                    fontSize = 13.sp,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LastEventSection(monitor: NixMonitor) {
    val colors = nixColors()
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = Instant.now()
        }
    }
    SectionHeader(Icons.Filled.Schedule, "LAST EVENT")
    val event = monitor.lastEvent
    InnerTile {
        if (event == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Schedule,
                    null,
                    tint = colors.secondaryText,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "No events yet",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.secondaryText,
                )
            }
        } else {
            val (icon, tint) = lastEventVisual(event.kind, colors)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier
                        .width(24.dp)
                        .size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = event.message,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formatRelativeTime(event.at, now),
                        fontSize = 12.sp,
                        color = colors.secondaryText,
                    )
                }
            }
        }
    }
}

private fun lastEventVisual(
    kind: NixMonitor.LastEventKind,
    colors: NixPalette.Colors,
): Pair<ImageVector, Color> = when (kind) {
    NixMonitor.LastEventKind.CONNECTION,
    NixMonitor.LastEventKind.NIX_CONNECTED,
    -> Icons.Filled.SettingsInputAntenna to NixPalette.NixCyan
    NixMonitor.LastEventKind.DEVICE_UUID ->
        Icons.Filled.SettingsInputAntenna to NixPalette.DeviceUuidPurple
    NixMonitor.LastEventKind.BLUETOOTH_OFF,
    NixMonitor.LastEventKind.LOCATION_SERVICES_OFF,
    NixMonitor.LastEventKind.NIX_PAUSED,
    -> Icons.Filled.Warning to colors.orange
    NixMonitor.LastEventKind.NIX_DISCONNECTED ->
        Icons.Filled.Error to colors.orange
    NixMonitor.LastEventKind.SCREEN_LOCKED ->
        Icons.Filled.Lock to colors.orange
    NixMonitor.LastEventKind.SCREEN_UNLOCKED ->
        Icons.Filled.LockOpen to colors.orange
    NixMonitor.LastEventKind.OTHER ->
        Icons.Filled.Schedule to colors.gray
}
