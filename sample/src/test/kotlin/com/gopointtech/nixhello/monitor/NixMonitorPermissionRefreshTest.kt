package com.gopointtech.nixhello.monitor

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.common.truth.Truth.assertThat
import com.gopointtech.nixdistraction.NixDistraction
import com.gopointtech.nixdistraction.api.NixConfig
import com.gopointtech.nixdistraction.api.PermissionStatus
import com.gopointtech.nixdistraction.api.PermissionType
import com.gopointtech.nixhello.log.EventLogStore
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.Instant
import java.util.concurrent.atomic.AtomicInteger

/**
 * Galaxy S25 regression: after Settings grants ACCESS_BACKGROUND_LOCATION, returning to
 * NixHello must re-read live grants, clear the FG-only reminder episode, bump [NixMonitor.uiEpoch],
 * and notify Compose listeners (see [NixMonitor.refreshPermissionState] / MainActivity.onResume).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NixMonitorPermissionRefreshTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private lateinit var monitor: NixMonitor

    @Before
    fun setUp() {
        clearSdkInstance()
        NixMonitor.resetForTesting()
        app.getSharedPreferences(NixMonitor.PREFS, Context.MODE_PRIVATE).edit().clear().commit()

        val sdk = NixDistraction.initialize(app, NixConfig())
        monitor = NixMonitor.shared
        monitor.attach(app, sdk, EventLogStore(app))
    }

    @After
    fun tearDown() {
        NixMonitor.resetForTesting()
        clearSdkInstance()
    }

    @Test
    fun refreshPermissionState_afterBackgroundGrant_bumpsEpoch_notifies_andClearsReminder() {
        // Start as when-in-use only (the Settings path before "Allow all the time").
        grant(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.POST_NOTIFICATIONS,
        )
        deny(Manifest.permission.ACCESS_BACKGROUND_LOCATION)

        assertThat(monitor.permissionStatus(PermissionType.LOCATION))
            .isEqualTo(PermissionStatus.AUTHORIZED_WHEN_IN_USE)
        assertThat(monitor.hasBackgroundLocation()).isFalse()

        // Seed a foreground-only episode so the reminder banner would stay sticky without a refresh.
        val prefs = app.getSharedPreferences(NixMonitor.PREFS, Context.MODE_PRIVATE)
        prefs.edit()
            .putLong(NixMonitor.KEY_FG_ONLY_AT, Instant.parse("2026-01-01T00:00:00Z").toEpochMilli())
            .putLong(
                NixMonitor.KEY_BG_REMINDER_DISMISSED_AT,
                Instant.parse("2026-01-02T00:00:00Z").toEpochMilli(),
            )
            .commit()
        assertThat(monitor.isLocationWhenInUseOnly()).isTrue()

        val epochBefore = monitor.uiEpoch
        val notifications = AtomicInteger(0)
        val listener: () -> Unit = { notifications.incrementAndGet() }
        monitor.addUiListener(listener)
        // addUiListener invokes immediately once
        val notificationsBeforeRefresh = notifications.get()
        assertThat(notificationsBeforeRefresh).isAtLeast(1)

        // User grants "Allow all the time" in system Settings, then MainActivity.onResume runs.
        grant(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        monitor.refreshPermissionState()

        assertThat(monitor.uiEpoch).isGreaterThan(epochBefore)
        assertThat(notifications.get()).isGreaterThan(notificationsBeforeRefresh)
        assertThat(monitor.permissionStatus(PermissionType.LOCATION))
            .isEqualTo(PermissionStatus.AUTHORIZED_ALWAYS)
        assertThat(monitor.hasBackgroundLocation()).isTrue()
        assertThat(monitor.isLocationWhenInUseOnly()).isFalse()
        assertThat(monitor.shouldShowBackgroundLocationReminder()).isFalse()
        assertThat(prefs.getLong(NixMonitor.KEY_FG_ONLY_AT, 0L)).isEqualTo(0L)
        assertThat(prefs.getLong(NixMonitor.KEY_BG_REMINDER_DISMISSED_AT, 0L)).isEqualTo(0L)

        monitor.removeUiListener(listener)
    }

    private fun grant(vararg permissions: String) {
        Shadows.shadowOf(app).grantPermissions(*permissions)
        for (p in permissions) {
            assertThat(ContextCompat.checkSelfPermission(app, p))
                .isEqualTo(PackageManager.PERMISSION_GRANTED)
        }
    }

    private fun deny(vararg permissions: String) {
        Shadows.shadowOf(app).denyPermissions(*permissions)
    }

    private fun clearSdkInstance() {
        val field = NixDistraction::class.java.getDeclaredField("instanceRef")
        field.isAccessible = true
        field.set(null, null)
    }
}
