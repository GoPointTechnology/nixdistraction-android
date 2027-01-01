package com.gopointtech.nixhello.monitor

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.gopointtech.nixdistraction.NixDistraction
import com.gopointtech.nixdistraction.api.BtuuidListener
import com.gopointtech.nixdistraction.api.ConnectionListener
import com.gopointtech.nixdistraction.api.ExceptionListener
import com.gopointtech.nixdistraction.api.ExceptionType
import com.gopointtech.nixdistraction.api.LicenseInfo
import com.gopointtech.nixdistraction.api.LicenseStatus
import com.gopointtech.nixhello.ui.formatLicenseDisplay
import com.gopointtech.nixdistraction.api.PermissionStatus
import com.gopointtech.nixdistraction.api.PermissionType
import com.gopointtech.nixdistraction.api.worksessions.WorkSessionTracker
import com.gopointtech.nixhello.log.EventLogStore
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Host integration point mirroring iOS NixMonitor: license, listeners, event list,
 * and in-SDK [WorkSessionTracker] via [NixDistraction.workSessions].
 */
class NixMonitor private constructor() {
    private var app: Application? = null
    private var sdk: NixDistraction? = null
    private var eventLog: EventLogStore? = null
    private val started = AtomicBoolean(false)
    private val uiListeners = CopyOnWriteArrayList<() -> Unit>()

    var isConnected: Boolean by mutableStateOf(false)
        private set
    var currentException: ExceptionType by mutableStateOf(ExceptionType.NONE)
        private set
    var lastBtuuid: String? by mutableStateOf(null)
        private set
    var licenseInfo: LicenseInfo? by mutableStateOf(null)
        private set
    var licenseStatusLabel: String by mutableStateOf("Unknown")
        private set
    var licenseDetail: String by mutableStateOf("")
        private set
    var isLicenseValid: Boolean by mutableStateOf(false)
        private set
    var hasCompletedPermissionFlow: Boolean by mutableStateOf(false)
        private set
    var lastEvents: List<UiEvent> by mutableStateOf(emptyList())
        private set
    var lastEvent: LastEvent? by mutableStateOf(null)
        private set
    var uiEpoch: Int by mutableIntStateOf(0)
        private set
    var isMonitoringState: Boolean by mutableStateOf(false)
        private set

    /** In-SDK work session tracker (fed automatically by licensed SDK events). */
    val workSessions: WorkSessionTracker
        get() = requireNotNull(sdk) { "NixMonitor.attach must be called first" }.workSessions

    private var prefs: android.content.SharedPreferences? = null
    private val bgReminder = BackgroundLocationReminder()

    fun attach(application: Application, distraction: NixDistraction, log: EventLogStore) {
        if (!started.compareAndSet(false, true)) return
        app = application
        sdk = distraction
        eventLog = log
        prefs = application.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
        hasCompletedPermissionFlow = prefs?.getBoolean(KEY_PERMS_DONE, false) == true

        distraction.connectionListener = ConnectionListener { connected ->
            isConnected = connected
            isMonitoringState = distraction.isMonitoring
            log.appendEvent(if (connected) "Connection" else "Disconnection", "btConnected=$connected")
            lastEvent = LastEvent(
                message = if (connected) "NIX beacon connected" else "NIX beacon disconnected",
                at = Instant.now(),
                kind = LastEventKind.CONNECTION,
            )
            notifyUi()
        }
        distraction.btuuidListener = BtuuidListener { uuid ->
            lastBtuuid = uuid
            prependUiEvent(UiEvent(Instant.now(), "Device UUID", uuid))
            lastEvent = LastEvent(
                message = "Device UUID detected",
                at = Instant.now(),
                kind = LastEventKind.DEVICE_UUID,
            )
            log.appendEvent("Device UUID", uuid)
            notifyUi()
        }
        distraction.exceptionListener = ExceptionListener { type, at ->
            onException(type, at)
        }
        distraction.addEventObserver { event ->
            if (event.type != ExceptionType.NONE) {
                prependUiEvent(UiEvent(event.occurredAt, event.type.name, event.type.codeHex()))
                isMonitoringState = distraction.isMonitoring
                notifyUi()
            }
        }

        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivityCreated(a: Activity, b: Bundle?) = Unit
            override fun onActivityResumed(a: Activity) {
                // Also refreshed from MainActivity.onResume after Settings returns.
                refreshPermissionState()
            }

            override fun onActivityPaused(a: Activity) = Unit
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) = Unit
            override fun onActivityDestroyed(a: Activity) = Unit
        })

        refreshLicense()
        isMonitoringState = distraction.isMonitoring || distraction.isMonitoringDesired()
        isConnected = distraction.isConnected
        log.appendHost(
            "NixMonitor attached (monitoringDesired=${distraction.isMonitoringDesired()}, " +
                "sdkConnected=${distraction.isConnected})",
        )
        notifyUi()
    }

    fun addUiListener(listener: () -> Unit) {
        uiListeners.add(listener)
        listener()
    }

    fun removeUiListener(listener: () -> Unit) {
        uiListeners.remove(listener)
    }

    private var lastLoggedLicenseSummary: String? = null

    fun refreshLicense() {
        val distraction = sdk ?: return
        isLicenseValid = distraction.isLicenseValid
        val info = distraction.licenseInfo
        licenseInfo = info
        val display = formatLicenseDisplay(info)
        licenseStatusLabel = display.title
        licenseDetail = display.detail
        val summary = "${info.status}|${display.title}|${display.detail}"
        if (summary != lastLoggedLicenseSummary) {
            lastLoggedLicenseSummary = summary
            eventLog?.appendHost("License status: ${display.title} — ${display.detail}")
            android.util.Log.i("NixHello", "License status: ${display.title} — ${display.detail}")
        }
    }

    /**
     * Re-read live permission / license / monitoring state and force a Compose refresh.
     *
     * Call from [android.app.Activity.onResume] after returning from system Settings so
     * chips and the “Allow all the time” reminder clear as soon as
     * [android.Manifest.permission.ACCESS_BACKGROUND_LOCATION] is granted.
     */
    fun refreshPermissionState() {
        refreshLicense()
        // Clears KEY_FG_ONLY_AT / dismissed keys once location is no longer when-in-use-only.
        trackForegroundOnlyEpisode()
        if (hasBackgroundLocation()) {
            backgroundLocationPermission()?.let { notePermissionRequested(it) }
        }
        sdk?.let { s ->
            if (!s.isMonitoring && s.isMonitoringDesired() && s.isLicenseValid) {
                val resumed = s.resumeMonitoringIfDesired()
                eventLog?.appendHost(
                    "refreshPermissionState: monitoring desired but not running; " +
                        "resumeMonitoringIfDesired()=$resumed",
                )
            }
            isMonitoringState = s.isMonitoring || s.isMonitoringDesired()
            isConnected = s.isConnected
            currentException = s.currentException
        }
        notifyUi()
    }

    fun permissionStatus(type: PermissionType): PermissionStatus =
        sdk?.permissionStatus(type) ?: PermissionStatus.DENIED

    fun notePermissionRequested(type: PermissionType) {
        sdk?.notePermissionRequested(type)
    }

    fun notePermissionRequested(permission: String) {
        sdk?.notePermissionRequested(permission)
    }

    fun hasBackgroundLocation(): Boolean = sdk?.hasBackgroundLocation() == true

    fun backgroundLocationPermission(): String? = sdk?.backgroundLocationPermission()

    fun createBackgroundLocationSettingsIntent() = sdk?.createBackgroundLocationSettingsIntent()

    fun allRequiredPermissionsAuthorized(): Boolean =
        sdk?.allRequiredPermissionsAuthorized() == true

    fun requiredPermissions(): List<String> = sdk?.requiredPermissions().orEmpty()

    fun canContinueWithForegroundLocation(): Boolean {
        val bt = permissionStatus(PermissionType.BLUETOOTH)
        val loc = permissionStatus(PermissionType.LOCATION)
        val btOk = bt == PermissionStatus.AUTHORIZED
        val locOk = loc == PermissionStatus.AUTHORIZED_ALWAYS ||
            loc == PermissionStatus.AUTHORIZED_WHEN_IN_USE ||
            loc == PermissionStatus.WHEN_IN_USE ||
            loc == PermissionStatus.AUTHORIZED
        return btOk && locOk
    }

    fun isLocationWhenInUseOnly(): Boolean {
        val loc = permissionStatus(PermissionType.LOCATION)
        return loc == PermissionStatus.AUTHORIZED_WHEN_IN_USE ||
            loc == PermissionStatus.WHEN_IN_USE
    }

    fun shouldShowBackgroundLocationReminder(): Boolean {
        trackForegroundOnlyEpisode()
        val first = prefs?.getLong(KEY_FG_ONLY_AT, 0L)?.takeIf { it > 0 }?.let { Instant.ofEpochMilli(it) }
        val dismissed = prefs?.getLong(KEY_BG_REMINDER_DISMISSED_AT, 0L)?.takeIf { it > 0 }
            ?.let { Instant.ofEpochMilli(it) }
        return bgReminder.shouldShow(
            locationIsWhenInUse = isLocationWhenInUseOnly(),
            firstForegroundOnlyAt = first,
            dismissedAt = dismissed,
        )
    }

    fun dismissBackgroundLocationReminder() {
        prefs?.edit { putLong(KEY_BG_REMINDER_DISMISSED_AT, Instant.now().toEpochMilli()) }
        notifyUi()
    }

    private fun trackForegroundOnlyEpisode() {
        val p = prefs ?: return
        if (isLocationWhenInUseOnly()) {
            if (p.getLong(KEY_FG_ONLY_AT, 0L) <= 0L) {
                p.edit { putLong(KEY_FG_ONLY_AT, Instant.now().toEpochMilli()) }
            }
        } else {
            p.edit {
                remove(KEY_FG_ONLY_AT)
                remove(KEY_BG_REMINDER_DISMISSED_AT)
            }
        }
    }

    fun completePermissionFlow() {
        hasCompletedPermissionFlow = true
        prefs?.edit { putBoolean(KEY_PERMS_DONE, true) }
        trackForegroundOnlyEpisode()
        val distraction = sdk
        if (distraction != null) {
            isConnected = distraction.isConnected
            currentException = distraction.currentException
        }
        tryStartMonitoring()
        eventLog?.appendHost("Permission flow complete")
        notifyUi()
    }

    fun tryStartMonitoring() {
        val distraction = sdk ?: return
        refreshLicense()
        if (!distraction.isLicenseValid) {
            eventLog?.appendHost("startMonitoring skipped: license not valid")
            notifyUi()
            return
        }
        if (!distraction.canDetect()) {
            eventLog?.appendHost("startMonitoring skipped: canDetect()=false")
            notifyUi()
            return
        }
        distraction.startMonitoring()
        isMonitoringState = true
        eventLog?.appendHost("startMonitoring() called")
        notifyUi()
    }

    fun stopMonitoring() {
        sdk?.stopMonitoring()
        isMonitoringState = false
        eventLog?.appendHost("stopMonitoring() called")
        notifyUi()
    }

    fun isMonitoring(): Boolean = sdk?.isMonitoring == true || isMonitoringState

    private fun onException(type: ExceptionType, at: Instant) {
        currentException = type
        eventLog?.appendEvent(type.name, "occurredAt=$at", at)
        if (type != ExceptionType.NONE) {
            lastEvent = LastEvent(
                message = eventMessage(type),
                at = at,
                kind = LastEventKind.fromException(type),
            )
        }
        when (type) {
            ExceptionType.NIX_CONNECTED -> isConnected = true
            ExceptionType.NIX_DISCONNECTED -> isConnected = false
            else -> Unit
        }
        isMonitoringState = sdk?.isMonitoring == true
        notifyUi()
    }

    private fun prependUiEvent(event: UiEvent) {
        lastEvents = (listOf(event) + lastEvents).take(MAX_UI_EVENTS)
    }

    private fun notifyUi() {
        uiEpoch += 1
        uiListeners.forEach { it() }
    }

    data class UiEvent(
        val at: Instant,
        val title: String,
        val detail: String,
    )

    data class LastEvent(
        val message: String,
        val at: Instant,
        val kind: LastEventKind,
    )

    enum class LastEventKind {
        CONNECTION,
        DEVICE_UUID,
        BLUETOOTH_OFF,
        NIX_PAUSED,
        NIX_CONNECTED,
        NIX_DISCONNECTED,
        LOCATION_SERVICES_OFF,
        SCREEN_LOCKED,
        SCREEN_UNLOCKED,
        OTHER,
        ;

        companion object {
            fun fromException(type: ExceptionType): LastEventKind = when (type) {
                ExceptionType.BLUETOOTH_OFF -> BLUETOOTH_OFF
                ExceptionType.NIX_PAUSED -> NIX_PAUSED
                ExceptionType.NIX_CONNECTED -> NIX_CONNECTED
                ExceptionType.NIX_DISCONNECTED -> NIX_DISCONNECTED
                ExceptionType.LOCATION_SERVICES_OFF -> LOCATION_SERVICES_OFF
                ExceptionType.SCREEN_LOCKED -> SCREEN_LOCKED
                ExceptionType.SCREEN_UNLOCKED -> SCREEN_UNLOCKED
                ExceptionType.NONE -> OTHER
            }
        }
    }

    companion object {
        val shared = NixMonitor()
        internal const val PREFS = "nixhello"
        private const val KEY_PERMS_DONE = "permission_flow_done"
        internal const val KEY_FG_ONLY_AT = "foreground_only_location_at"
        internal const val KEY_BG_REMINDER_DISMISSED_AT = "bg_location_reminder_dismissed_at"
        private const val MAX_UI_EVENTS = 200

        /**
         * Resets the singleton so JVM unit tests can re-[attach] a fresh SDK.
         * Not for production use.
         */
        @JvmStatic
        fun resetForTesting() {
            with(shared) {
                started.set(false)
                app = null
                sdk = null
                eventLog = null
                prefs = null
                uiListeners.clear()
                uiEpoch = 0
                isConnected = false
                currentException = ExceptionType.NONE
                lastBtuuid = null
                licenseInfo = null
                lastLoggedLicenseSummary = null
                licenseStatusLabel = "Unknown"
                licenseDetail = ""
                isLicenseValid = false
                hasCompletedPermissionFlow = false
                lastEvents = emptyList()
                lastEvent = null
                isMonitoringState = false
            }
        }

        fun eventMessage(type: ExceptionType): String = when (type) {
            ExceptionType.BLUETOOTH_OFF -> "Bluetooth was turned off"
            ExceptionType.NIX_PAUSED -> "Monitoring paused by system"
            ExceptionType.NIX_CONNECTED -> "NIX beacon connected"
            ExceptionType.NIX_DISCONNECTED -> "NIX beacon disconnected"
            ExceptionType.LOCATION_SERVICES_OFF -> "Location services disabled"
            ExceptionType.SCREEN_LOCKED -> "Device screen locked"
            ExceptionType.SCREEN_UNLOCKED -> "Device screen unlocked"
            ExceptionType.NONE -> "Ready"
        }
    }
}

private fun ExceptionType.codeHex(): String = "0x%02X".format(code)