package com.gopointtech.nixhello

import android.app.Application
import android.util.Log
import com.gopointtech.nixdistraction.NixDistraction
import com.gopointtech.nixdistraction.api.ForegroundNotificationSpec
import com.gopointtech.nixdistraction.api.LogLevel
import com.gopointtech.nixdistraction.api.LogSink
import com.gopointtech.nixdistraction.api.NixConfig
import com.gopointtech.nixdistraction.api.PermissionRequestMode
import com.gopointtech.nixhello.log.EventLogStore
import com.gopointtech.nixhello.monitor.NixMonitor

/**
 * Application entry: initialize the SDK early so BootReceiver / ScanResultReceiver
 * can resume monitoring after process death.
 */
class NixHelloApp : Application() {
    lateinit var eventLog: EventLogStore
        private set

    override fun onCreate() {
        super.onCreate()
        eventLog = EventLogStore(this)

        val verbose = BuildConfig.VERBOSE_SDK_LOGS
        val config = NixConfig(
            permissionRequestMode = PermissionRequestMode.MANUAL,
            logLevel = if (verbose) LogLevel.VERBOSE else LogLevel.WARNING,
            logSink = if (verbose) {
                LogSink { level, message ->
                    Log.println(level.toAndroidPriority(), "NixDistraction", message)
                    // Keep the in-app shareable log readable: skip chatty DEBUG/VERBOSE
                    // sighting lines (SDK already rate-limits them; still too noisy for UI).
                    if (level.ordinal <= LogLevel.INFO.ordinal &&
                        !message.contains("NIX sighting")
                    ) {
                        eventLog.appendSdk("[$level] $message")
                    }
                }
            } else {
                null
            },
            foregroundNotification = ForegroundNotificationSpec(
                channelId = "nixhello_monitoring",
                channelName = getString(R.string.fgs_channel_name),
                notificationId = 1001,
                contentTitle = getString(R.string.fgs_title),
                contentText = getString(R.string.fgs_text),
                smallIconResId = R.drawable.ic_nixhello,
            ),
        )

        val sdk = NixDistraction.initialize(this, config)
        val license = BuildConfig.NIX_LICENSE_KEY
        if (license.isNotBlank()) {
            sdk.licenseKey = license
        } else {
            Log.w(
                "NixHello",
                "No license key. Add NIX_LICENSE_KEY to local.properties (gitignored) and rebuild.",
            )
            eventLog.appendHost("No license key at build time — detection disabled until configured")
        }

        NixMonitor.shared.attach(this, sdk, eventLog)
        if (verbose) {
            eventLog.appendHost("Debug build: SDK logLevel=VERBOSE")
        }
    }
}

private fun LogLevel.toAndroidPriority(): Int = when (this) {
    LogLevel.OFF -> Log.ASSERT
    LogLevel.ERROR -> Log.ERROR
    LogLevel.WARNING -> Log.WARN
    LogLevel.INFO -> Log.INFO
    LogLevel.DEBUG -> Log.DEBUG
    LogLevel.VERBOSE -> Log.VERBOSE
}
