package com.hayalos.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CoreTest {
    @Test fun newerVersionDetected() {
        assertTrue(isNewer("v5.3.0", "5.2.0"))
        assertTrue(isNewer("5.10.0", "5.9.9"))
        assertFalse(isNewer("5.3.0", "5.3.0"))
        assertFalse(isNewer("v4.0", "5.0.0"))
    }

    @Test fun relativeTimeText() {
        assertEquals("5 dk önce", agoText(System.currentTimeMillis() - 5 * 60_000L - 1000))
        assertEquals("2 sa önce", agoText(System.currentTimeMillis() - 2 * 3_600_000L - 1000))
        assertEquals("az önce", agoText(System.currentTimeMillis()))
    }

    @Test fun prayerTimesAreOrdered() {
        val t = Prayer.times(Cities[0], Calendar.getInstance())
        assertTrue(t.size >= 5)
        for (i in 1 until t.size) assertTrue(t[i].millis >= t[i - 1].millis)
    }

    @Test fun audioProfilesInRange() {
        assertTrue(AudioProfiles.all { it.second in 0..100 })
    }

    @org.junit.Test
    fun memoryDeckHasPairs() {
        val d = memDeck(java.util.Random(7))
        assertEquals(16, d.size)
        for (k in 0 until 8) assertEquals(2, d.count { it == k })
    }
}
