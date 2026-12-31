package com.ridzx.grabnotifier

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookingMatcherTest {
    @Test
    fun detectsEnglishAdvanceBookingPhrases() {
        assertTrue(BookingMatcher.isAdvanceBooking("You have an advance booking"))
        assertTrue(BookingMatcher.isAdvanceBooking("Scheduled ride booked for tomorrow"))
        assertTrue(BookingMatcher.isAdvanceBooking("Pre-book reservation"))
    }

    @Test
    fun detectsMalayAdvanceBookingPhrases() {
        assertTrue(BookingMatcher.isAdvanceBooking("Tempahan berjadual diterima"))
        assertTrue(BookingMatcher.isAdvanceBooking("Tempahan awal"))
    }

    @Test
    fun ignoresOrdinaryBookingText() {
        assertFalse(BookingMatcher.isAdvanceBooking("New trip request nearby"))
        assertFalse(BookingMatcher.isAdvanceBooking("Passenger is waiting"))
        assertFalse(BookingMatcher.isAdvanceBooking(""))
    }

    @Test
    fun fingerprintNormalizesWhitespaceAndCase() {
        assertTrue(
            BookingMatcher.fingerprint("ADVANCE   BOOKING") ==
                BookingMatcher.fingerprint("advance booking")
        )
    }
}
