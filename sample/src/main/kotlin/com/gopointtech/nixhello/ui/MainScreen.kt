package com.gopointtech.nixhello.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gopointtech.nixhello.BuildConfig
import com.gopointtech.nixhello.log.EventLogEntry
import com.gopointtech.nixhello.log.EventLogStore
import com.gopointtech.nixhello.monitor.BackgroundLocationReminder
import com.gopointtech.nixhello.monitor.NixMonitor
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun MainScreen(
    monitor: NixMonitor,
    uiEpoch: Int,
    eventLog: EventLogStore,
    onShareLog: () -> Unit,
    onClearLog: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRequestBackgroundLocation: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onDismissBackgroundReminder: () -> Unit,
) {
    @Suppress("UNUSED_VARIABLE")
    val epoch = uiEpoch
    val colors = nixColors()
    val showBgReminder = monitor.shouldShowBackgroundLocationReminder()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(colors.backgroundTop, colors.backgroundBottom),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
    ) {
        PermissionStatusCard(
            monitor = monitor,
            onOpenSettings = onOpenAppSettings,
            onOpenBackgroundLocationSettings = onOpenLocationSettings,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 0.dp).padding(top = 16.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (showBgReminder) {
            BackgroundLocationReminderCard(
                onAllow = {
                    onRequestBackgroundLocation()
                    onOpenLocationSettings()
                },
                onDismiss = onDismissBackgroundReminder,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        StatusCard(
            monitor = monitor,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))

        WorkSessionCard(
            monitor = monitor,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))

        Footer()

        if (BuildConfig.DEBUG) {
            DebugSection(
                monitor = monitor,
                eventLog = eventLog,
                onShareLog = onShareLog,
                onClearLog = onClearLog,
                onStart = onStart,
                onStop = onStop,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
    }
}

@Composable
private fun BackgroundLocationReminderCard(
    onAllow: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = nixColors()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadowCard(colors)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = BackgroundLocationReminder.BANNER_TITLE,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.primaryText,
        )
        Text(
            text = BackgroundLocationReminder.BANNER_BODY,
            fontSize = 12.sp,
            color = colors.secondaryText,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(
                onClick = onAllow,
                modifier = Modifier
                    .height(30.dp)
                    .background(colors.orange, RoundedCornerShape(50)),
                contentPadding = PaddingValues(horizontal = 12.dp),
            ) {
                Text(
                    text = "Allow all the time",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Not now",
                    color = NixPalette.NixCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun Footer() {
    val colors = nixColors()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "GPTNixDistraction SDK",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.primaryText,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Simple integration. Seamless monitoring.",
            fontSize = 11.sp,
            color = colors.secondaryText,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun DebugSection(
    monitor: NixMonitor,
    eventLog: EventLogStore,
    onShareLog: () -> Unit,
    onClearLog: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var logEntries by remember { mutableStateOf(eventLog.snapshot()) }
    DisposableEffect(eventLog) {
        val listener: (List<EventLogEntry>) -> Unit = { logEntries = it }
        eventLog.addListener(listener)
        onDispose { eventLog.removeListener(listener) }
    }
    val timeFmt = remember {
        DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneId.systemDefault())
    }
    val monitoring = monitor.isMonitoring()
    val colors = nixColors()

    Column(modifier = modifier.fillMaxWidth()) {
        TextButton(onClick = { expanded = !expanded }) {
            Text(
                text = if (expanded) "Developer tools ▾" else "Developer tools ▸",
                color = NixPalette.NixCyan,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onStart, enabled = !monitoring) { Text("Start monitoring") }
                    OutlinedButton(onClick = onStop, enabled = monitoring) { Text("Stop") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onShareLog) { Text("Share event log") }
                    TextButton(onClick = onClearLog) { Text("Clear log") }
                }
                Text(
                    text = "Live events (including Device UUID)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primaryText,
                )
                monitor.lastEvents.take(40).forEach { ev ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.tile)
                            .padding(10.dp),
                    ) {
                        Text(
                            text = "${timeFmt.format(ev.at)}  ${ev.title}",
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = colors.primaryText,
                        )
                        if (ev.detail.isNotBlank()) {
                            Text(
                                text = ev.detail,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = colors.secondaryText,
                            )
                        }
                    }
                }
                Text(
                    text = "Full host/SDK log (${logEntries.size})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primaryText,
                )
                logEntries.asReversed().take(80).forEach { entry ->
                    Text(
                        text = "${timeFmt.format(entry.at)} [${entry.source}] ${entry.message}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = colors.secondaryText,
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                }
            }
        }
    }
}

private fun Modifier.shadowCard(colors: NixPalette.Colors): Modifier =
    this
        .shadow(6.dp, RoundedCornerShape(14.dp), ambientColor = colors.cardShadow)
        .background(colors.card, RoundedCornerShape(14.dp))
