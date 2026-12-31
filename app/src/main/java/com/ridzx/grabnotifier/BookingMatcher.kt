package com.ridzx.grabnotifier

import java.util.Locale

object BookingMatcher {
    private val advanceTerms = listOf(
        "advance booking", "advance bookings", "scheduled booking",
        "scheduled ride", "pre-book", "prebook", "reservation", "booked for",
        "tempahan berjadual", "tempahan awal", "tempahan dijadualkan"
    )

    fun isAdvanceBooking(text: String): Boolean {
        val normalized = text.lowercase(Locale.ROOT)
        return advanceTerms.any { normalized.contains(it) }
    }

    fun fingerprint(text: String): String =
        text.lowercase(Locale.ROOT).replace(Regex("\\s+"), " ").trim()
}
