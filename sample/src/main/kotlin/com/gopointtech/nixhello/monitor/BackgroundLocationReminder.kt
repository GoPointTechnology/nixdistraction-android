package com.gopointtech.nixhello.monitor

import java.time.Clock
import java.time.Duration
import java.time.Instant

/**
 * Decides when NixHello should show a non-blocking “Allow all the time” reminder.
 * Pure JVM so it can be unit-tested without Android.
 */
class BackgroundLocationReminder(
    private val clock: Clock = Clock.systemUTC(),
    private val delay: Duration = DEFAULT_DELAY,
) {
    fun shouldShow(
        locationIsWhenInUse: Boolean,
        firstForegroundOnlyAt: Instant?,
        dismissedAt: Instant?,
        now: Instant = Instant.now(clock),
    ): Boolean {
        if (!locationIsWhenInUse) return false
        if (firstForegroundOnlyAt == null) return false
        if (Duration.between(firstForegroundOnlyAt, now) < delay) return false
        if (dismissedAt != null && !dismissedAt.isBefore(firstForegroundOnlyAt)) return false
        return true
    }

    companion object {
        val DEFAULT_DELAY: Duration = Duration.ofHours(24)

        const val BANNER_TITLE: String = "Allow location all the time?"

        /**
         * Verified on a physical Android phone (Dec 17, 2026): While using the app keeps monitoring through
         * screen-off and deep Doze; only restart after a phone reboot needs Always.
         */
        const val BANNER_BODY: String =
            "You’re using “While using the app.” Monitoring works now, including with the " +
                "screen off. To restart monitoring automatically after a phone reboot, choose " +
                "“Allow all the time.” You can do this later."
    }
}
