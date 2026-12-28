package com.gopointtech.nixhello.monitor

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Duration
import java.time.Instant

class BackgroundLocationReminderTest {
    private val reminder = BackgroundLocationReminder(delay = Duration.ofHours(24))
    private val t0 = Instant.parse("2026-01-01T12:00:00Z")

    @Test
    fun hiddenWhenAlwaysOrNotForegroundOnly() {
        assertThat(
            reminder.shouldShow(
                locationIsWhenInUse = false,
                firstForegroundOnlyAt = t0,
                dismissedAt = null,
                now = t0.plus(Duration.ofHours(48)),
            ),
        ).isFalse()
    }

    @Test
    fun hiddenUntilDelayElapsed() {
        assertThat(
            reminder.shouldShow(
                locationIsWhenInUse = true,
                firstForegroundOnlyAt = t0,
                dismissedAt = null,
                now = t0.plus(Duration.ofHours(23)),
            ),
        ).isFalse()
    }

    @Test
    fun shownAfterDelay() {
        assertThat(
            reminder.shouldShow(
                locationIsWhenInUse = true,
                firstForegroundOnlyAt = t0,
                dismissedAt = null,
                now = t0.plus(Duration.ofHours(24)),
            ),
        ).isTrue()
    }

    @Test
    fun bannerCopy_explainsRebootRestart_notDoze() {
        val body = BackgroundLocationReminder.BANNER_BODY
        assertThat(body).contains("reboot")
        assertThat(body).contains("Allow all the time")
        assertThat(body).doesNotContain("Doze")
        assertThat(BackgroundLocationReminder.BANNER_TITLE).contains("all the time")
    }

    @Test
    fun hiddenAfterDismissForSameEpisode() {
        assertThat(
            reminder.shouldShow(
                locationIsWhenInUse = true,
                firstForegroundOnlyAt = t0,
                dismissedAt = t0.plus(Duration.ofHours(25)),
                now = t0.plus(Duration.ofHours(48)),
            ),
        ).isFalse()
    }
}
