package com.gopointtech.nixhello.ui

import com.google.common.truth.Truth.assertThat
import com.gopointtech.nixdistraction.api.PermissionStatus
import com.gopointtech.nixhello.monitor.NixMonitor
import org.junit.Test

class PermissionChipMappingTest {
    @Test
    fun bluetoothAuthorized_isGranted() {
        assertThat(mapBluetoothChip(PermissionStatus.AUTHORIZED)).isEqualTo(ChipStatus.GRANTED)
    }

    @Test
    fun locationAlways_isGranted() {
        assertThat(mapLocationChip(PermissionStatus.AUTHORIZED_ALWAYS)).isEqualTo(ChipStatus.GRANTED)
    }

    @Test
    fun locationWhenInUse_isWhenInUse() {
        assertThat(mapLocationChip(PermissionStatus.AUTHORIZED_WHEN_IN_USE))
            .isEqualTo(ChipStatus.WHEN_IN_USE)
        assertThat(mapLocationChip(PermissionStatus.WHEN_IN_USE))
            .isEqualTo(ChipStatus.WHEN_IN_USE)
    }

    @Test
    fun actionMessage_joinsIssues() {
        val msg = permissionActionMessage(ChipStatus.DENIED, ChipStatus.WHEN_IN_USE)
        assertThat(msg).isEqualTo(
            "Bluetooth is off · Location needs \"Allow all the time\" in Settings",
        )
    }

    @Test
    fun actionMessage_nullWhenOk() {
        assertThat(permissionActionMessage(ChipStatus.GRANTED, ChipStatus.GRANTED)).isNull()
    }

    @Test
    fun eventMessage_matchesIosWording() {
        assertThat(NixMonitor.eventMessage(com.gopointtech.nixdistraction.api.ExceptionType.NIX_CONNECTED))
            .isEqualTo("NIX beacon connected")
        assertThat(NixMonitor.eventMessage(com.gopointtech.nixdistraction.api.ExceptionType.BLUETOOTH_OFF))
            .isEqualTo("Bluetooth was turned off")
    }
}
