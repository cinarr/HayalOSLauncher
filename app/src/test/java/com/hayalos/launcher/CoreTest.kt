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

    @org.junit.Test
    fun mangalaRules() {
        val b = mgNew()
        assertEquals(true, mgSow(b, 2, 1))      // 4 taş: 3,4,5,hazine
        assertEquals(1, b[6])
        assertEquals(48, b.sum())
    }

    @org.junit.Test
    fun mangalaCaptureAndSkip() {
        val c = IntArray(14); c[0] = 1; c[11] = 3
        mgSow(c, 0, 1)
        assertEquals(0, c[1])                          // 1'in karşısı 11: ikisi de hazineye alınır
        assertEquals(4, c[6])
        val d = IntArray(14); d[5] = 9
        mgSow(d, 5, 1)
        assertEquals(0, d[13])                         // rakip hazinesi atlanır
    }

    @org.junit.Test
    fun dailyIndexCycles() {
        assertEquals(-1, dailyIndex(0, 100))
        assertEquals(0, dailyIndex(3, 3))
        assertEquals(1, dailyIndex(3, 4))
    }

    @org.junit.Test
    fun releaseNotesParsing() {
        val md = "## 2.0.0 — 2026-01-01\n### Yenilikler\n- A\n- B\n### Düzeltmeler\n- C\n\n## 1.9.0 — x\n### Yenilikler\n- Z\n"
        val sec = versionSection(md, "2.0.0")
        val n = parseNotes(sec)
        assertEquals(2, n.size)
        assertEquals(listOf("A", "B"), n[0].items)
        assertEquals("Düzeltmeler", n[1].title)
        assertEquals("", versionSection(md, "3.0.0"))
        assertEquals("• A\n• B", noteSummary("- A\n- B\n", 5))
    }

    @org.junit.Test
    fun idleRules() {
        assertEquals(false, idleDue(1_000_000L, 0L, 0))
        assertEquals(false, idleDue(100_000L, 0L, 3))
        assertEquals(true, idleDue(181_000L, 0L, 3))
        assertEquals(false, bootLaunchOk(10_000L, "", false))
        assertEquals(false, bootLaunchOk(900_000L, "x.y", false))
        assertEquals(true, bootLaunchOk(60_000L, "x.y", false))
        assertEquals(false, bootLaunchOk(60_000L, "x.y", true))
    }

    @org.junit.Test
    fun providersAndShelves() {
        assertEquals(true, isProvider("Netflix")); assertEquals(true, isProvider("Disney+")); assertEquals(true, isProvider("Stremio"))
        assertEquals(false, isProvider("Hesap Makinesi"))
        val a = TvItem("X", "", null, null, "p", true)
        assertEquals("Sıradaki", shelfTitle(a, ""))
        assertEquals("Netflix • Sıradaki", shelfTitle(a, "Netflix"))
        assertEquals("Popüler Dizi", shelfTitle(TvItem("X", "", null, null, "p", false, channel = "Popüler Dizi"), "Popüler Dizi"))
    }
}
