package com.gopointtech.nixhello.ui

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant

class UiFormatTest {
    @Test
    fun formatDurationMinutes_hoursAndMinutes() {
        assertThat(formatDurationMinutes(0.0)).isEqualTo("0m")
        assertThat(formatDurationMinutes(59.0)).isEqualTo("0m")
        assertThat(formatDurationMinutes(60.0)).isEqualTo("1m")
        assertThat(formatDurationMinutes(3661.0)).isEqualTo("1h 1m")
    }

    @Test
    fun formatRelativeTime_buckets() {
        val now = Instant.parse("2026-12-15T12:00:00Z")
        assertThat(formatRelativeTime(now.minusSeconds(2), now)).isEqualTo("now")
        assertThat(formatRelativeTime(now.minusSeconds(30), now)).isEqualTo("30 sec ago")
        assertThat(formatRelativeTime(now.minusSeconds(120), now)).isEqualTo("2 min ago")
        assertThat(formatRelativeTime(now.minusSeconds(7200), now)).isEqualTo("2 hr ago")
        assertThat(formatRelativeTime(now.minusSeconds(172_800), now)).isEqualTo("2 days ago")
    }
}
