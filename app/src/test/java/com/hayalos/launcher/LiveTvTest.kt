package com.hayalos.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveTvTest {
    private fun ch(name: String, group: String, url: String = "http://s/$name.ts") = Channel(name, url, "", group, "")

    @Test fun modesClassifyChannels() {
        val tv = ch("TRT 1", "Ulusal")
        val filmLive = ch("Sinema TV", "Film")
        val radio = ch("Power FM", "Müzik")
        val radio2 = ch("Kral", "Radyo")
        val vodMovie = ch("Matrix", "Filmler", "http://s:80/movie/u/p/12.mp4")
        val vodSeries = ch("Dizi X S01E04", "Diziler", "http://s:80/series/u/p/77.mkv")
        val showTv = ch("Show TV", "Ulusal")
        assertTrue(inMode(tv, ChKind.TV)); assertTrue(inMode(filmLive, ChKind.TV))        // film kanalı TV'de de görünür (görseldeki Film çipi)
        assertFalse(inMode(radio, ChKind.TV)); assertTrue(inMode(radio, ChKind.RADIO)); assertTrue(inMode(radio2, ChKind.RADIO))
        assertFalse(inMode(vodMovie, ChKind.TV)); assertTrue(inMode(vodMovie, ChKind.MOVIE))
        assertFalse(inMode(vodSeries, ChKind.TV)); assertTrue(inMode(vodSeries, ChKind.SERIES))
        assertTrue(inMode(filmLive, ChKind.MOVIE)); assertFalse(inMode(showTv, ChKind.SERIES))   // "Show TV" dizi sayılmaz
        assertFalse(inMode(ch("Filmcilik", "Ulusal"), ChKind.RADIO))                              // "FM" yalnızca kelime olarak
        assertEquals(ChKind.RADIO, kindOf(radio)); assertEquals(ChKind.MOVIE, kindOf(vodMovie)); assertEquals(ChKind.SERIES, kindOf(vodSeries)); assertEquals(ChKind.TV, kindOf(filmLive))
        assertTrue(isVodUrl(vodMovie)); assertFalse(isVodUrl(tv)); assertTrue(isVodUrl(ch("x", "g", "http://a/b/c.mp4?token=1")))
    }

    @Test fun chipsAndListsAreRealCounts() {
        val all = listOf(
            ch("A", "Ulusal"), ch("B", "Ulusal"), ch("C", "Haber"), ch("D", "Spor"), ch("E", "Spor"), ch("F", "Spor"),
            ch("Rad", "Radyo"), ch("Vod", "Filmler", "http://s/movie/u/p/1.mp4")
        )
        val chips = playerChips(all, ChKind.TV)
        assertEquals(listOf("Tümü", "Favori TV", "Favori Radyo", "Spor", "Ulusal", "Haber"), chips.map { it.label })   // çok olandan aza
        assertEquals(6, chips[0].count); assertEquals(-1, chips[1].count); assertEquals(3, chips[3].count); assertEquals(2, chips[4].count)
        assertEquals(listOf("Rad"), playerList(all, ChKind.RADIO, CAT_ALL, emptySet()).map { it.name })
        assertEquals(listOf("D", "E", "F"), playerList(all, ChKind.TV, "Spor", emptySet()).map { it.name })
        assertEquals(emptyList<String>(), playerList(all, ChKind.RADIO, "Spor", emptySet()).map { it.name })
        val favs = setOf(all[0].url, all[6].url)
        assertEquals(listOf("A"), playerList(all, ChKind.TV, CAT_FAV_TV, favs).map { it.name })
        assertEquals(listOf("Rad"), playerList(all, ChKind.TV, CAT_FAV_RADIO, favs).map { it.name })
        assertEquals(CAT_FAV_RADIO, initialCat("*fav", all[6])); assertEquals(CAT_FAV_TV, initialCat("*fav", all[0]))
        assertEquals(CAT_ALL, initialCat("*recent", all[0])); assertEquals("Spor", initialCat("Spor", all[3]))
        assertEquals(4, channelNumber(all, all[3])); assertEquals(0, channelNumber(all, ch("yok", "g")))
        assertEquals("4 CANLI", cardSub(4, all[3])); assertEquals("8 VOD", cardSub(8, all[7]))
    }

    @Test fun epgRowUsesOnlyRealProgrammes() {
        val t0 = 1_000_000L
        val ps = listOf(Programme(t0, t0 + 600, "A", ""), Programme(t0 + 600, t0 + 1200, "B", ""), Programme(t0 + 1200, t0 + 1800, "C", ""), Programme(t0 + 1800, t0 + 2400, "D", ""), Programme(t0 + 2400, t0 + 3000, "E", ""))
        assertEquals(listOf("B", "C", "D"), upcoming(ps, t0 + 100, 3).map { it.title })       // şu anki hariç
        assertEquals(listOf("A", "B"), upcoming(ps, t0 - 50, 2).map { it.title })             // henüz başlamadıysa ilk programlar
        assertEquals(emptyList<Programme>(), upcoming(null, t0, 3)); assertEquals(emptyList<Programme>(), upcoming(emptyList(), t0, 3))
        assertEquals(0.5f, progressOf(ps[0], t0 + 300), 0.001f); assertEquals(0f, progressOf(ps[0], t0 - 10), 0f); assertEquals(1f, progressOf(ps[0], t0 + 9999), 0f)
    }

    @Test fun statsTextsOnlyShowKnownValues() {
        assertEquals("733 KB/s · 1080p · 50 FPS", statsLine(5_864_000L, 1080, 50f))
        assertEquals("1080p", statsLine(0L, 1080, 0f)); assertEquals("", statsLine(0L, 0, 0f))
        assertEquals("30 FPS", statsLine(0L, 0, 29.97f))
        assertEquals("1.4 MB/s", rateLabel(11_200_000L)); assertEquals("", rateLabel(-5L))
        assertEquals("16:9", aspectLabel(1920, 1080)); assertEquals("4:3", aspectLabel(1440, 1080)); assertEquals("21:9", aspectLabel(2520, 1080))
        assertEquals("16:9", aspectLabel(1440, 1080, 16f / 12f)); assertEquals("", aspectLabel(0, 0))
        assertEquals("4K", qualityBadge(2160)); assertEquals("HD", qualityBadge(1080)); assertEquals("HD", qualityBadge(720)); assertEquals("SD", qualityBadge(480)); assertEquals("", qualityBadge(0))
    }

    @Test fun controlsMath() {
        assertEquals(0.75f, nextSpeed(0.5f), 0f); assertEquals(1.25f, nextSpeed(1f), 0f); assertEquals(0.5f, nextSpeed(2f), 0f)
        assertEquals("1.0x", speedLabel(1f)); assertEquals("0.75x", speedLabel(0.75f)); assertEquals("1.5x", speedLabel(1.5f))
        assertEquals(0.6f, stepVolume(0.5f, 1), 0.0001f); assertEquals(1f, stepVolume(1f, 1), 0f); assertEquals(0f, stepVolume(0.05f, -1), 0.0001f)
        assertEquals(1, groupTone("Ulusal")); assertEquals(2, groupTone("TR | Haber")); assertEquals(3, groupTone("SPOR")); assertEquals(4, groupTone("Sinema"))
        assertEquals(5, groupTone("Diziler")); assertEquals(6, groupTone("Belgesel")); assertEquals(7, groupTone("Müzik")); assertEquals(8, groupTone("Çocuk")); assertEquals(0, groupTone("Diğer"))
        assertEquals(1f, liveScale(1344f, 756f), 0.0001f); assertEquals(1.5f, liveScale(2016f, 1134f), 0.0001f); assertEquals(0.5f, liveScale(1344f, 378f), 0.0001f)
        assertEquals(1f, liveScale(1920f, 756f), 0.0001f)   // geniş ekranda yükseklik değil, sığan taraf belirler
    }
}
