package com.gopointtech.nixhello.ui

import com.google.common.truth.Truth.assertThat
import com.gopointtech.nixdistraction.api.LicenseStatus
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

class LicenseDisplayTest {
    @Test
    fun valid_showsValidCopy() {
        val copy = formatLicenseDisplay(
            status = LicenseStatus.VALID,
            expiryDate = Instant.ofEpochSecond(1_800_000_000L),
            invalidReason = null,
        )
        assertThat(copy.title).isEqualTo("Valid")
        assertThat(copy.detail).isEqualTo("Detection enabled")
    }

    @Test
    fun grace_withExpiryDate_formatsEndInLocalTimeZone() {
        // Sun Dec 27, 2026 10:08:24 AM EST -> grace ends Sun Jan 3, 2027 10:08:24 AM EST
        val copy = formatLicenseDisplay(
            status = LicenseStatus.GRACE,
            expiryDate = Instant.ofEpochSecond(1_798_384_104L),
            invalidReason = null,
            zoneId = ZoneId.of("America/New_York"),
            locale = Locale.US,
        )
        assertThat(copy.title).isEqualTo("Licensed (grace period, ends Jan 3, 10:08 AM EST)")
        assertThat(copy.detail).isEqualTo(
            "Detection continues until then. Renew and install a new license key before the grace period ends.",
        )
    }

    @Test
    fun grace_withoutExpiryDate_fallsBack() {
        val copy = formatLicenseDisplay(
            status = LicenseStatus.GRACE,
            expiryDate = null,
            invalidReason = null,
        )
        assertThat(copy.title).isEqualTo("Licensed (grace period)")
        assertThat(copy.detail).isEqualTo(
            "Detection continues until then. Renew and install a new license key before the grace period ends.",
        )
    }

    @Test
    fun expired_showsRenewalInstructions() {
        val copy = formatLicenseDisplay(
            status = LicenseStatus.EXPIRED,
            expiryDate = Instant.ofEpochSecond(1_798_384_104L),
            invalidReason = "License expired",
        )
        assertThat(copy.title).isEqualTo("Expired")
        assertThat(copy.detail).isEqualTo(
            "License expired — detection disabled. Renew your license and rebuild the app.",
        )
    }
}
