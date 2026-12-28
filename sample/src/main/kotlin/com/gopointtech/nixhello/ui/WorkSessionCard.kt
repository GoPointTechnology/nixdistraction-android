package com.gopointtech.nixhello.ui

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gopointtech.nixdistraction.api.worksessions.WorkSessionSummary
import com.gopointtech.nixhello.monitor.NixMonitor
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant

@Composable
fun WorkSessionCard(
    monitor: NixMonitor,
    modifier: Modifier = Modifier,
) {
    val colors = nixColors()
    @Suppress("UNUSED_VARIABLE")
    val epoch = monitor.uiEpoch
    val tracker = monitor.workSessions
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            tick = System.currentTimeMillis()
        }
    }
    @Suppress("UNUSED_VARIABLE")
    val forceRecompose = tick

    val onSite = tracker.isOnSite
    val last = tracker.lastSession

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(20.dp), ambientColor = colors.cardShadow)
            .background(colors.card, RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Work,
                contentDescription = null,
                tint = colors.primaryText,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Work Session",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.primaryText,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        if (onSite) NixPalette.NixCyan else colors.offSiteDot,
                        CircleShape,
                    ),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (onSite) "On-Site" else "Off-Site",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = colors.secondaryText,
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(top = 12.dp, bottom = 14.dp),
            color = colors.separator,
        )

        when {
            onSite -> {
                val start = tracker.currentSessionStart
                val durationSec = if (start != null) {
                    Duration.between(start, Instant.now()).seconds.toDouble()
                } else {
                    0.0
                }
                SessionMetricsGrid(
                    durationSec = durationSec,
                    pickups = tracker.currentPickups,
                    inAppSec = tracker.liveInAppTime,
                    distractionSec = tracker.liveDistractionTime,
                )
            }
            last != null -> {
                Text(
                    text = "Last Session",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.secondaryText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    textAlign = TextAlign.Start,
                )
                SessionMetricsGrid(summary = last)
            }
            else -> EmptySessionState()
        }
    }
}

@Composable
private fun SessionMetricsGrid(
    durationSec: Double,
    pickups: Int,
    inAppSec: Double,
    distractionSec: Double,
) {
    val colors = nixColors()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(
                icon = Icons.Filled.Schedule,
                label = "Duration",
                value = formatDurationMinutes(durationSec),
                iconTint = NixPalette.NixCyan,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                icon = Icons.Filled.TouchApp,
                label = "Pickups",
                value = pickups.toString(),
                iconTint = NixPalette.NixCyan,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(
                icon = Icons.Filled.CheckCircle,
                label = "In-App",
                value = formatDurationMinutes(inAppSec),
                iconTint = colors.green,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                icon = Icons.Filled.Warning,
                label = "Distraction",
                value = formatDurationMinutes(distractionSec),
                iconTint = colors.orange,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SessionMetricsGrid(summary: WorkSessionSummary) {
    SessionMetricsGrid(
        durationSec = summary.duration,
        pickups = summary.pickups,
        inAppSec = summary.inAppTime,
        distractionSec = summary.distractionTime,
    )
}

@Composable
private fun MetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    iconTint: Color,
    modifier: Modifier = Modifier,
) {
    val colors = nixColors()
    Column(
        modifier = modifier
            .background(colors.tile, RoundedCornerShape(8.dp))
            .padding(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(12.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = colors.secondaryText,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = colors.primaryText,
        )
    }
}

@Composable
private fun EmptySessionState() {
    val colors = nixColors()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Outlined.WorkOutline,
            contentDescription = null,
            tint = colors.secondaryText.copy(alpha = 0.5f),
            modifier = Modifier.size(28.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "No work session active",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = colors.secondaryText,
        )
        Text(
            text = "Session starts when NIX is detected",
            fontSize = 11.sp,
            color = colors.secondaryText.copy(alpha = 0.7f),
        )
    }
}
