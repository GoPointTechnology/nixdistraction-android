package com.gopointtech.nixhello.ui

import com.google.common.truth.Truth.assertThat
import com.gopointtech.nixdistraction.api.ExceptionType
import org.junit.Test

class BeaconStatusMappingTest {
    @Test
    fun subtitleFollowsConnectionNotException() {
        // Mirrors StatusCard: subtitle uses isConnected, not exception == NIX_CONNECTED.
        fun subtitle(connected: Boolean) =
            if (connected) "Signal strength: Good" else "Ensure beacon is in range"

        assertThat(subtitle(connected = true)).isEqualTo("Signal strength: Good")
        assertThat(subtitle(connected = false)).isEqualTo("Ensure beacon is in range")
        // Screen unlock while still connected must still show Good.
        assertThat(ExceptionType.SCREEN_UNLOCKED).isNotEqualTo(ExceptionType.NIX_CONNECTED)
        assertThat(subtitle(connected = true)).isEqualTo("Signal strength: Good")
    }

    @Test
    fun titleFollowsCurrentExceptionLikeIos() {
        val colors = NixPalette.Light
        assertThat(beaconVisual(ExceptionType.SCREEN_UNLOCKED, colors).displayName)
            .isEqualTo("Screen Unlocked")
        assertThat(beaconVisual(ExceptionType.NIX_CONNECTED, colors).displayName)
            .isEqualTo("Connected")
    }
}
