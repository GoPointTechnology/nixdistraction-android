package com.gopointtech.nixhello.ui

import com.gopointtech.nixdistraction.api.LicenseInfo
import com.gopointtech.nixdistraction.api.LicenseStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

const val GRACE_PERIOD_SECONDS: Long = 7L * 24L * 60L * 60L

data class LicenseDisplayCopy(
    val title: String,
    val detail: String,
)

fun formatLicenseDisplay(
    info: LicenseInfo,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): LicenseDisplayCopy = formatLicenseDisplay(
    status = info.status,
    expiryDate = info.expiryDate,
    invalidReason = info.invalidReason,
    zoneId = zoneId,
    locale = locale,
)

fun formatLicenseDisplay(
    status: LicenseStatus,
    expiryDate: Instant?,
    invalidReason: String?,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): LicenseDisplayCopy = when (status) {
    LicenseStatus.VALID -> LicenseDisplayCopy(
        title = "Valid",
        detail = "Detection enabled",
    )
    LicenseStatus.GRACE -> {
        val title = if (expiryDate != null) {
            val graceEnd = expiryDate.plusSeconds(GRACE_PERIOD_SECONDS)
            val formatter = DateTimeFormatter.ofPattern("MMM d, h:mm a z", locale).withZone(zoneId)
            "Licensed (grace period, ends ${formatter.format(graceEnd)})"
        } else {
            "Licensed (grace period)"
        }
        LicenseDisplayCopy(
            title = title,
            detail = "Detection continues until then. Renew and install a new license key before the grace period ends.",
        )
    }
    LicenseStatus.EXPIRED -> LicenseDisplayCopy(
        title = "Expired",
        detail = "License expired — detection disabled. Renew your license and rebuild the app.",
    )
    LicenseStatus.INVALID -> LicenseDisplayCopy(
        title = "Invalid",
        detail = invalidReason.orEmpty(),
    )
    LicenseStatus.MISSING -> LicenseDisplayCopy(
        title = "Missing",
        detail = invalidReason ?: "No license key provided",
    )
}
