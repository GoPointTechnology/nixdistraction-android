package com.gopointtech.nixhello

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.core.app.ActivityCompat
import androidx.core.content.FileProvider
import com.gopointtech.nixdistraction.api.PermissionStatus
import com.gopointtech.nixdistraction.api.PermissionType
import com.gopointtech.nixhello.monitor.NixMonitor
import com.gopointtech.nixhello.ui.MainScreen
import com.gopointtech.nixhello.ui.NixHelloTheme
import com.gopointtech.nixhello.ui.PermissionScreen
import com.gopointtech.nixhello.ui.SplashScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as NixHelloApp
        val monitor = NixMonitor.shared

        setContent {
            var tick by remember { mutableStateOf(0) }
            DisposableEffect(monitor) {
                val listener: () -> Unit = { tick += 1 }
                monitor.addUiListener(listener)
                onDispose { monitor.removeUiListener(listener) }
            }
            @Suppress("UNUSED_EXPRESSION")
            tick
            val permsDone = monitor.hasCompletedPermissionFlow
            val epoch = monitor.uiEpoch

            var showingSplash by remember { mutableStateOf(true) }
            var splashFinished by remember { mutableStateOf(false) }

            val openAppSettings = {
                startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", packageName, null),
                    ),
                )
            }

            NixHelloTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        permsDone -> {
                            MainScreen(
                                monitor = monitor,
                                uiEpoch = epoch,
                                eventLog = app.eventLog,
                                onShareLog = { shareEventLog() },
                                onClearLog = { app.eventLog.clear() },
                                onStart = { monitor.tryStartMonitoring() },
                                onStop = { monitor.stopMonitoring() },
                                onRequestBackgroundLocation = {
                                    requestBackgroundLocationUpgrade(monitor)
                                },
                                onOpenLocationSettings = {
                                    val intent = monitor.createBackgroundLocationSettingsIntent()
                                        ?: Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", packageName, null),
                                        )
                                    startActivity(intent)
                                },
                                onOpenAppSettings = { openAppSettings() },
                                onDismissBackgroundReminder = {
                                    monitor.dismissBackgroundLocationReminder()
                                },
                            )
                        }
                        splashFinished -> {
                            PermissionFlow(
                                activity = this@MainActivity,
                                monitor = monitor,
                                uiEpoch = epoch,
                                onOpenSettings = { openAppSettings() },
                            )
                        }
                    }

                    if (showingSplash) {
                        SplashScreen(
                            onFinished = {
                                showingSplash = false
                                splashFinished = true
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(1f),
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Returning from Location Settings ("Allow all the time") must re-read grants and
        // recompose PermissionStatusCard / the background-location reminder immediately.
        NixMonitor.shared.refreshPermissionState()
    }

    private fun requestBackgroundLocationUpgrade(monitor: NixMonitor) {
        // Mark background as requested so status can move off NOT_DETERMINED after Settings.
        monitor.backgroundLocationPermission()?.let { monitor.notePermissionRequested(it) }
    }

    private fun shareEventLog() {
        val app = application as NixHelloApp
        val file = app.eventLog.exportToCacheFile()
        val uri = FileProvider.getUriForFile(
            this,
            "$packageName.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "NixHello event log")
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, app.eventLog.formatPlainText().take(8000))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Share event log"))
    }
}

@Composable
private fun PermissionFlow(
    activity: ComponentActivity,
    monitor: NixMonitor,
    uiEpoch: Int,
    onOpenSettings: () -> Unit,
) {
    @Suppress("UNUSED_VARIABLE")
    val epoch = uiEpoch
    val bluetoothStatus = monitor.permissionStatus(PermissionType.BLUETOOTH)
    val locationStatus = monitor.permissionStatus(PermissionType.LOCATION)
    val notificationStatus = monitor.permissionStatus(PermissionType.NOTIFICATIONS)

    val requestBluetooth = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { monitor.notePermissionRequested(PermissionType.BLUETOOTH) }

    val requestLocation = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        monitor.notePermissionRequested(PermissionType.LOCATION)
    }

    val requestNotifications = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { monitor.notePermissionRequested(PermissionType.NOTIFICATIONS) }

    val requestBackground = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        monitor.notePermissionRequested(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
    }

    PermissionScreen(
        bluetoothStatus = bluetoothStatus,
        locationStatus = locationStatus,
        notificationStatus = notificationStatus,
        canContinue = monitor.canContinueWithForegroundLocation(),
        onRequestBluetooth = {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@PermissionScreen
            when {
                bluetoothStatus == PermissionStatus.AUTHORIZED -> Unit
                shouldOpenSettings(activity, Manifest.permission.BLUETOOTH_SCAN, bluetoothStatus) ->
                    onOpenSettings()
                else -> {
                    monitor.notePermissionRequested(Manifest.permission.BLUETOOTH_SCAN)
                    requestBluetooth.launch(Manifest.permission.BLUETOOTH_SCAN)
                }
            }
        },
        onRequestLocation = {
            when (locationStatus) {
                PermissionStatus.AUTHORIZED_ALWAYS, PermissionStatus.AUTHORIZED -> Unit
                PermissionStatus.AUTHORIZED_WHEN_IN_USE, PermissionStatus.WHEN_IN_USE -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val bg = Manifest.permission.ACCESS_BACKGROUND_LOCATION
                        if (ActivityCompat.shouldShowRequestPermissionRationale(activity, bg)) {
                            monitor.notePermissionRequested(bg)
                            requestBackground.launch(bg)
                        } else {
                            onOpenSettings()
                        }
                    }
                }
                PermissionStatus.DENIED -> {
                    if (shouldOpenSettings(
                            activity,
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            locationStatus,
                        )
                    ) {
                        onOpenSettings()
                    } else {
                        monitor.notePermissionRequested(PermissionType.LOCATION)
                        requestLocation.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ),
                        )
                    }
                }
                PermissionStatus.NOT_DETERMINED, PermissionStatus.RESTRICTED -> {
                    monitor.notePermissionRequested(PermissionType.LOCATION)
                    requestLocation.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        ),
                    )
                }
            }
        },
        onRequestNotifications = {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@PermissionScreen
            when {
                notificationStatus == PermissionStatus.AUTHORIZED -> Unit
                shouldOpenSettings(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS,
                    notificationStatus,
                ) -> onOpenSettings()
                else -> {
                    monitor.notePermissionRequested(Manifest.permission.POST_NOTIFICATIONS)
                    requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        },
        onContinue = { monitor.completePermissionFlow() },
        onOpenSettings = onOpenSettings,
    )
}

private fun shouldOpenSettings(
    activity: ComponentActivity,
    permission: String,
    status: PermissionStatus,
): Boolean {
    if (status == PermissionStatus.NOT_DETERMINED) return false
    if (status != PermissionStatus.DENIED && status != PermissionStatus.RESTRICTED) return false
    val showRationale = ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
    return !showRationale && status == PermissionStatus.DENIED
}
