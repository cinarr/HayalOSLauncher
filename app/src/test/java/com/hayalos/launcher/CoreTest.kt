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

    @org.junit.Test
    fun m3uParsing() {
        val txt = "#EXTM3U\n#EXTINF:-1 tvg-id=\"trt1.tr\" tvg-logo=\"http://x/l.png\" group-title=\"Ulusal\",TRT 1\nhttp://h/a.m3u8\n#EXTINF:-1 group-title=\"Spor, Canlı\",Spor 1\nhttps://h/b.ts\n#EXTINF:-1,RTMP\nrtmp://h/c\n#EXTGRP:Film\n#EXTINF:-1,Sinema\nhttp://h/d\n"
        val l = parseM3u(txt)
        assertEquals(3, l.size)
        assertEquals("TRT 1", l[0].name); assertEquals("trt1.tr", l[0].tvgId); assertEquals("Ulusal", l[0].group); assertEquals("http://x/l.png", l[0].logo)
        assertEquals("Spor 1", l[1].name); assertEquals("Spor, Canlı", l[1].group)
        assertEquals("Film", l[2].group)
    }

    @org.junit.Test
    fun epgHelpers() {
        val a = xmltvTime("20261204120000 +0000"); val b = xmltvTime("20261204123000 +0000")
        assertEquals(1800_000L, b - a)
        val p = listOf(Programme(a, b, "A", ""), Programme(b, b + 3600_000L, "B", ""))
        val (cur, nxt) = nowNext(p, a + 1000)
        assertEquals("A", cur?.title); assertEquals("B", nxt?.title)
        assertEquals(null to null, nowNext(emptyList(), a))
        val chs = listOf(Channel("X", "u1", "", "G1", ""), Channel("Y", "u2", "", "G2", ""))
        assertEquals(listOf("u2"), filterChannels(chs, "G2", emptySet(), emptyList(), "").map { it.url })
        assertEquals(listOf("u1"), filterChannels(chs, "*fav", setOf("u1"), emptyList(), "x").map { it.url })
        assertEquals(listOf("u2", "u1"), filterChannels(chs, "*recent", emptySet(), listOf("u2", "u1"), "").map { it.url })
    }

    @org.junit.Test
    fun foldersRoundTrip() {
        val m = mapOf("Spor" to listOf("a.b", "c.d"), "Boş" to emptyList())
        assertEquals(m, parseFolders(encodeFolders(m)))
        assertEquals("Ad Soyad", cleanFolderName("  Ad\tSoyad \n"))
        assertEquals(24, cleanFolderName("x".repeat(40)).length)
        assertEquals(emptyMap<String, List<String>>(), parseFolders(""))
    }

    @org.junit.Test
    fun dimRules() {
        assertEquals(0f, dimAlpha(0, false, 12), 0.001f)
        assertEquals(0.45f, dimAlpha(3, false, 12), 0.001f)
        assertEquals(0.30f, dimAlpha(0, true, 23), 0.001f)
        assertEquals(0.30f, dimAlpha(0, true, 3), 0.001f)
        assertEquals(0f, dimAlpha(0, true, 12), 0.001f)
        assertEquals(0.45f, dimAlpha(3, true, 2), 0.001f)
    }

    @org.junit.Test
    fun keyHints() {
        assertEquals(true, keyHintFor("home").contains("Menü"))
        assertEquals(true, keyHintFor("iptv").contains("favori"))
        assertEquals(true, keyHintFor("settings").contains("Geri"))
    }

    @Test fun deviceInfoHelpers() {
        assertEquals("1.0 GB", humanBytes(1L shl 30))
        assertEquals("512 MB", humanBytes(512L shl 20))
        assertEquals("45 dk", uptimeText(45 * 60_000L))
        assertEquals("3 sa 12 dk", uptimeText((3 * 60 + 12) * 60_000L))
        assertEquals("2 gün 4 sa", uptimeText((2 * 24 + 4) * 3_600_000L))
    }

    @Test fun greetingName() {
        assertEquals("Günaydın", greetWith("Günaydın", "  "))
        assertEquals("Günaydın, Ali", greetWith("Günaydın", " Ali "))
        assertEquals("Ali Veli", cleanName("\tAli\nVeli "))
        assertEquals(20, cleanName("a".repeat(40)).length)
    }

    @Test fun focusRingWidths() {
        assertEquals(1f, ringWidth(3, false), 0f)
        assertEquals(2f, ringWidth(0, true), 0f)
        assertEquals(4f, ringWidth(1, true), 0f)
        assertEquals(3f, ringWidth(2, true), 0f)
    }

    @Test fun animSpeedScale() {
        assertEquals(60, animMs(120, 0)); assertEquals(120, animMs(120, 1))
        assertEquals(216, animMs(120, 2)); assertEquals(1, animMs(120, 3))
    }

    @Test fun themeMigration() {
        assertEquals(0, migrateThemeIndex(0, 5, 8))
        assertEquals(8 + 3, migrateThemeIndex(5 + 3, 5, 8))
        assertEquals(4 * 8 + 4, migrateThemeIndex(24, 5, 8))
        assertEquals(88, Themes.size)
        assertEquals(8, ColorSets.map { it.id }.toSet().size)
    }

    @Test fun shelvesSkipEmptyAndDuplicates() {
        val none = buildShelves(emptyList(), emptyList(), emptyList(), emptyList())
        assertEquals(0, none.size)
    }

    @Test fun clockFactors() {
        assertEquals(0.8f, clockFactor(0), 0f); assertEquals(1f, clockFactor(1), 0f); assertEquals(1.25f, clockFactor(2), 0f)
        assertEquals(1f, clockFactor(9), 0f)
    }

    @Test fun gridTabsAlwaysHaveAll() {
        val tabs = gridTabs(emptyList(), emptyList(), emptyList())
        assertEquals(listOf("Tümü"), tabs.map { it.first })
    }

    @Test fun confirmStepTwoTaps() {
        val (a, g1) = confirmStep("", "hist"); assertEquals("hist", a); assertEquals(false, g1)
        val (b, g2) = confirmStep(a, "hist"); assertEquals("", b); assertEquals(true, g2)
        val (c, g3) = confirmStep("hist", "fav"); assertEquals("fav", c); assertEquals(false, g3)
    }

    @Test fun hubShelvesAndChips() {
        val a = Channel("Grand Cinema", "u1", "", "Movies", "")
        val b = Channel("GEM Series +", "u2", "", "Series", "")
        val c = Channel("Haber TV", "u3", "", "News", "")
        assertEquals(0, hubCategory(a)); assertEquals(1, hubCategory(b)); assertEquals(-1, hubCategory(c))
        val s = hubShelves(listOf(a, b, c), setOf("u3"))
        assertEquals(listOf("FİL", "DİZİ", "KAN"), s.map { it.label })
        assertEquals(listOf("Haber TV"), s[2].channels.map { it.name })
        assertEquals(listOf("KAN"), hubShelves(emptyList(), emptySet()).map { it.label })
        assertEquals(listOf("Tümü", "Movies"), hubChips(listOf(a)))
        assertEquals(listOf("Grand Cinema"), hubFilter(listOf(a, b), "Movies").map { it.name })
    }

    @Test fun hubEntries() {
        assertEquals(0f, watchProgress(0, 100), 0f); assertEquals(0f, watchProgress(50, 0), 0f)
        assertEquals(0.5f, watchProgress(50, 100), 0f); assertEquals(1f, watchProgress(500, 100), 0f)
        val a = chEntry(Channel("A", "u1", "", "Haber", ""), "KANAL"); val b = chEntry(Channel("B", "u2", "", "Spor", ""), "KANAL")
        assertEquals(listOf("Tümü", "Haber", "Spor"), entryChips(listOf(a, b)))
        assertEquals(listOf("B"), entryFilter(listOf(a, b), "Spor").map { it.title })
    }

    @Test fun fxParse() {
        val r = parseFx("{\"result\":\"success\",\"rates\":{\"TRY\":40.0,\"EUR\":0.8}}", 1L)!!
        assertEquals(40.0, r.usd, 1e-9); assertEquals(50.0, r.eur, 1e-9)
        assertEquals(null, parseFx("{}", 1L)); assertEquals(null, parseFx("x", 1L))
        assertEquals(null, parseFx("{\"rates\":{\"TRY\":0,\"EUR\":0.8}}", 1L))
    }

    @Test fun providerDetection() {
        assertEquals(true, isVodApp("Netflix", "com.netflix.ninja")); assertEquals(true, isVodApp("Prime Video", "com.amazon.amazonvideo.livingroom"))
        assertEquals(true, isVodApp("Stremio", "com.stremio.one")); assertEquals(true, isVodApp("Nuvio", "x"))
        assertEquals(false, isVodApp("Hesap Makinesi", "com.calc")); assertEquals(true, isLiveApp("TV Heryerde", "tr.heryerde"))
        assertEquals(false, isLiveApp("Dosya Yöneticisi", "com.files"))
    }
    @Test fun cinemetaParse() {
        val j = "{\"metas\":[{\"id\":\"tt1\",\"name\":\"A\",\"poster\":\"https://x/p.jpg\",\"releaseInfo\":\"2024\",\"imdbRating\":\"8.1\",\"genres\":[\"Action\",\"Drama\"]},{\"id\":\"tt2\",\"name\":\"B\",\"poster\":\"http://x/q.jpg\"},{\"name\":\"C\"}]}"
        val l = parseCinemeta(j, "movie")
        assertEquals(1, l.size); assertEquals("Action", l[0].genre); assertEquals("2024", l[0].year); assertEquals(0, parseCinemeta("x", "movie").size)
        assertEquals("2024 • ★8.1", cmEntry(l[0]).sub)
    }

    @Test fun tmdbMatchAndParse() {
        val prov = mapOf("Netflix" to 8, "Amazon Prime Video" to 119, "Disney Plus" to 337, "Apple TV Plus" to 350, "Max" to 1899, "Exxen" to 1000)
        assertEquals(8, matchProvider("Netflix", prov)); assertEquals(119, matchProvider("Prime Video", prov))
        assertEquals(337, matchProvider("Disney+", prov)); assertEquals(350, matchProvider("Apple TV+", prov))
        assertEquals(1899, matchProvider("Max", prov)); assertEquals(null, matchProvider("MX Player", prov)); assertEquals(null, matchProvider("Hesap Makinesi", prov))
        val j = "{\"results\":[{\"id\":5,\"title\":\"Film\",\"poster_path\":\"/a.jpg\",\"release_date\":\"2024-05-01\",\"vote_average\":7.84,\"genre_ids\":[28]},{\"id\":6,\"title\":\"X\"}]}"
        val l = parseTmdb(j, "movie", mapOf(28 to "Aksiyon"), "Netflix", "com.netflix")
        assertEquals(1, l.size); assertEquals("https://image.tmdb.org/t/p/w342/a.jpg", l[0].poster); assertEquals("2024 • ★7.8 • Aksiyon", tmEntry(l[0]).sub)
        assertEquals("Aksiyon", parseGenres("{\"genres\":[{\"id\":28,\"name\":\"Aksiyon\"}]}")[28])
    }

    @Test fun iptvXtreamAndLists() {
        val u = xtreamUrls("sunucu.tv:8080/", " ali ", "p w")!!
        assertEquals("http://sunucu.tv:8080/get.php?username=ali&password=p+w&type=m3u_plus&output=ts", u.first)
        assertEquals("http://sunucu.tv:8080/xmltv.php?username=ali&password=p+w", u.second)
        assertEquals(null, xtreamUrls("", "a", "b")); assertEquals(null, parseXtreamInput("sadece iki"))
        assertEquals(Triple("http://s", "u", "p"), parseXtreamInput("http://s\nu  p"))
        assertEquals("sunucu.tv", listName("http://www.sunucu.tv:8080/x")); assertEquals("Liste", listName("x"))
        val l = addSaved(listOf(SavedList("a", "u1", ""), SavedList("b", "u2", "e")), SavedList("c", "u2", "z"))
        assertEquals(listOf("u2", "u1"), l.map { it.url }); assertEquals("z", l[0].epg)
        assertEquals(l, decodeLists(encodeLists(l)))
        assertEquals(12, addSaved((1..20).map { SavedList("n$it", "u$it", "") }, SavedList("x", "ux", "")).size)
        assertEquals(true, isAdultGroup("XXX Movies")); assertEquals(true, isAdultGroup("Yetişkin")); assertEquals(false, isAdultGroup("Sinema"))
        assertEquals(listOf(0, 15, 30, 60, 90), sleepOptions)
    }

    @Test fun hubScaleAndTint() {
        assertEquals(1f, hubScale(1120f, 630f), 0.0001f)
        assertEquals(0.857f, hubScale(960f, 540f), 0.001f)
        assertEquals(0.5f, hubScale(560f, 900f), 0.0001f)   // dar ekran: genişlik belirleyici
        assertEquals(0.4f, hubScale(100f, 100f), 0.0001f)   // alt sınır
        val red = IntArray(64) { 0xFFE02020.toInt() }
        val t = tintOf(red); assertEquals(0xE0, (t shr 16) and 255); assertEquals(0x20, t and 255)
        assertEquals(0xFFFFC21A.toInt(), tintOf(IntArray(64) { 0xFFFFFFFF.toInt() }))   // renksiz: altın
        assertEquals(0xFFFFC21A.toInt(), tintOf(IntArray(64) { 0x00FF0000 }))            // saydam: altın
    }

    @Test fun hubIsDefaultTheme() {
        val hub = LayoutStyles.indexOfFirst { it.id == "hub" }
        assertEquals(hub * PALETTE_COUNT, hubThemeIndex(0))
        assertEquals(hub * PALETTE_COUNT + 3, hubThemeIndex(3))
        assertEquals(hub * PALETTE_COUNT + 3, hubThemeIndex(1 * PALETTE_COUNT + 3))
        assertEquals("hub", Themes[hubThemeIndex(5)].layout)
    }

    @Test fun orbitIsDefaultTheme() {
        val orbit = LayoutStyles.indexOfFirst { it.id == "orbit" }
        assertEquals(orbit * PALETTE_COUNT, layoutThemeIndex("orbit", 0))
        assertEquals(orbit * PALETTE_COUNT + 3, layoutThemeIndex("orbit", 9 * PALETTE_COUNT + 3))   // VİTRİN PRO'daki renk korunur
        assertEquals("orbit", Themes[layoutThemeIndex("orbit", 77)].layout)
        assertEquals(hubThemeIndex(5), layoutThemeIndex("hub", 5))
    }

    @Test fun goldParse() {
        assertEquals(6206.24, parseGold("""{"xau":{"price":6206.24,"currency":"TRY","unit":"gram"},"spot_usd_oz":4300.5}""")!!, 0.0001)
        assertEquals(null, parseGold("""{"spot_usd_oz":4300.5}"""))
        assertEquals(null, parseGold("""{"xau":{"price":0}}"""))
        assertEquals("6206,24", goldText(6206.24))
    }

    private val sh = listOf(
        GhAsset("SmartTube_stable_32.80_arm64-v8a.apk", 1, "https://github.com/x/a.apk", ""),
        GhAsset("SmartTube_stable_32.80_armeabi-v7a.apk", 1, "https://github.com/x/b.apk", ""),
        GhAsset("SmartTube_stable_32.80_universal.apk", 1, "https://github.com/x/c.apk", ""),
        GhAsset("SmartTube_stable_32.80_x86.apk", 1, "https://github.com/x/d.apk", ""),
        GhAsset("SmartTube_beta_32.80_arm64-v8a.apk", 1, "https://github.com/x/e.apk", ""),
        GhAsset("app-debug.apk", 1, "https://github.com/x/f.apk", ""),
        GhAsset("notes.txt", 1, "https://github.com/x/g.txt", "")
    )

    @Test fun marketPickApk() {
        assertEquals("SmartTube_stable_32.80_arm64-v8a.apk", pickApk(sh, listOf("arm64-v8a", "armeabi-v7a"), "stable")!!.name)
        assertEquals("SmartTube_stable_32.80_armeabi-v7a.apk", pickApk(sh, listOf("armeabi-v7a"), "stable")!!.name)
        assertEquals("SmartTube_stable_32.80_x86.apk", pickApk(sh, listOf("x86_64", "x86"), "stable")!!.name)
        assertEquals("SmartTube_stable_32.80_universal.apk", pickApk(sh, listOf("mips"), "stable")!!.name)
        assertEquals(null, pickApk(listOf(GhAsset("a-debug.apk", 1, "https://github.com/a", ""), GhAsset("b.zip", 1, "https://github.com/b", "")), listOf("arm64-v8a")))
        assertEquals("tek.apk", pickApk(listOf(GhAsset("tek.apk", 1, "https://github.com/t", "")), listOf("arm64-v8a"))!!.name)
        assertEquals(null, pickApk(listOf(GhAsset("tek.apk", 1, "http://github.com/t", "")), listOf("arm64-v8a")))   // https değil
        assertEquals("arm64-v8a", nameAbi("x_arm64-v8a.apk")); assertEquals("x86_64", nameAbi("x_x86_64.apk")); assertEquals(null, nameAbi("latest-release.apk"))
    }

    @Test fun marketReleaseAndVersions() {
        val r = parseGhRelease("""{"tag_name":"32.80s","assets":[{"name":"a.apk","size":5,"browser_download_url":"https://github.com/a.apk","digest":null},{"name":"b.apk","size":6,"browser_download_url":"https://github.com/b.apk","digest":"sha256:ab12"}]}""")!!
        assertEquals("32.80s", r.tag); assertEquals(2, r.assets.size); assertEquals("", r.assets[0].digest); assertEquals("sha256:ab12", r.assets[1].digest)
        assertEquals(null, parseGhRelease("{}")); assertEquals(null, parseGhRelease("bozuk"))
        assertEquals("32.80", normVer("32.80s")); assertEquals("1.2.3", normVer("v1.2.3-beta")); assertEquals("", normVer("yok"))
        assertEquals(false, hasNewer("32.80s", "32.80")); assertEquals(true, hasNewer("32.81s", "32.80")); assertEquals(false, hasNewer("", "1.0")); assertEquals(false, hasNewer("v2", "bozuk"))
        assertEquals(true, digestOk("", "abc")); assertEquals(true, digestOk("sha256:ABC", "abc")); assertEquals(false, digestOk("sha256:abd", "abc"))
        assertEquals(true, trustedHost("github.com")); assertEquals(true, trustedHost("release-assets.githubusercontent.com")); assertEquals(false, trustedHost("evilgithub.com")); assertEquals(false, trustedHost("github.com.evil.io"))
    }

    @Test fun marketCatalogSane() {
        assertEquals(MarketCatalog.size, MarketCatalog.map { it.id }.toSet().size)
        assertEquals(MarketCatalog.size, MarketCatalog.map { it.pkg }.toSet().size)
        MarketCatalog.forEach { a ->
            assertEquals(a.id, true, a.cat in MarketCats)
            assertEquals(a.id, true, a.repo.isNotBlank() || a.play)
            assertEquals(a.id, true, a.repo.isBlank() || Regex("[\\w.-]+/[\\w.-]+").matches(a.repo))
            assertEquals(a.id, true, Regex("[a-z][a-z0-9_]*(\\.[a-zA-Z0-9_]+)+").matches(a.pkg))
        }
        // Her paket adı manifest <queries> içinde olmalı; yoksa "kurulu" durumu okunamaz.
        val mf = listOf("src/main/AndroidManifest.xml", "app/src/main/AndroidManifest.xml").map { java.io.File(it) }.first { it.exists() }.readText()
        MarketCatalog.forEach { a -> assertEquals(a.pkg, true, mf.contains("<package android:name=\"" + a.pkg + "\"")) }
    }

    @Test fun marketFilterAndStatus() {
        val all = MarketCatalog
        assertEquals(all.size, filterMarket(all, "Tümü", "", emptySet()).size)
        assertEquals(true, filterMarket(all, "Oyun", "", emptySet()).all { it.cat == "Oyun" })
        assertEquals(listOf("vlc"), filterMarket(all, "Tümü", "videolan", emptySet()).map { it.id })
        assertEquals(listOf("smarttube"), filterMarket(all, "Kurulu", "", setOf("org.smarttube.stable")).map { it.id })
        assertEquals(listOf("lemuroid"), filterMarket(all, "Tümü", "retro lemu", emptySet()).map { it.id })
        val a = all.first { it.id == "vlc" }
        assertEquals("Video • GPL-2.0 • TV uyumlu", marketStatus(a, null, null, MSt()))
        assertEquals("Kurulu • v3.6", marketStatus(a, 1L to "3.6", null, MSt()))
        assertEquals("Güncelleme var (3.7)", marketStatus(a, 1L to "3.6", "3.7", MSt()))
        assertEquals("İndiriliyor %42", marketStatus(a, null, null, MSt(MPhase.DOWNLOADING, 0.42f)))
        assertEquals("Başarısız: hata", marketStatus(a, null, null, MSt(MPhase.FAILED, 0f, "hata")))
    }

    @Test fun game2048() {
        assertEquals(listOf(4, 4, 0, 0), slideRow(intArrayOf(2, 2, 2, 2)).first.toList()); assertEquals(8, slideRow(intArrayOf(2, 2, 2, 2)).second)
        assertEquals(listOf(4, 4, 0, 0), slideRow(intArrayOf(2, 0, 2, 4)).first.toList())
        assertEquals(listOf(8, 8, 0, 0), slideRow(intArrayOf(4, 4, 8, 0)).first.toList())
        assertEquals(listOf(4, 2, 0, 0), slideRow(intArrayOf(2, 2, 2, 0)).first.toList())   // bir kez birleşir
        val b = IntArray(16); b[0] = 2; b[1] = 2; b[5] = 4
        assertEquals(listOf(4, 0, 0, 0), slide2048(b, 0).first.take(4)); assertEquals(4, slide2048(b, 0).second)
        assertEquals(listOf(0, 0, 0, 4), slide2048(b, 2).first.take(4))
        val up = slide2048(b, 1).first; assertEquals(2, up[0]); assertEquals(2, up[1]); assertEquals(4, up[5])
        val dn = slide2048(b, 3).first; assertEquals(2, dn[12]); assertEquals(4, dn[13])
        assertEquals(true, slide2048(IntArray(16), 0).first.contentEquals(IntArray(16)))
        val full = IntArray(16) { if ((it / 4 + it % 4) % 2 == 0) 2 else 4 }
        assertEquals(false, canMove2048(full)); assertEquals(true, canMove2048(b))
        val sp = spawn2048(IntArray(16), java.util.Random(1)); assertEquals(1, sp.count { it != 0 }); assertEquals(true, sp.first { it != 0 } in listOf(2, 4))
        assertEquals(full.toList(), spawn2048(full, java.util.Random(1)).toList())
    }

    @Test fun gameSnake() {
        val r = java.util.Random(7)
        var s = snakeNew(20, 12, r)
        assertEquals(3, s.body.size); assertEquals(2, s.dir); assertEquals(true, s.food !in s.body)
        val head = s.body[0]
        s = snakeStep(s.copy(food = 0), 2, r); assertEquals(head + 1, s.body[0]); assertEquals(3, s.body.size)
        assertEquals(s.dir, snakeTurn(s.dir, 0))   // ters yön yok sayılır
        assertEquals(1, snakeTurn(2, 1))
        // yem: uzar ve 10 puan
        val e = snakeStep(s.copy(food = s.body[0] + 1), 2, r); assertEquals(4, e.body.size); assertEquals(10, e.score); assertEquals(true, e.food !in e.body)
        // duvar
        val wall = SnakeState(5, 5, listOf(4, 3, 2), 2, 24, 0, true); assertEquals(false, snakeStep(wall, 2, r).alive)
        // kendine çarpma
        val self = SnakeState(5, 5, listOf(12, 13, 8, 7, 6, 11), 3, 24, 0, true)
        // baş 12 (2,2) aşağı → 17 boş; sola dön → 11 gövdede (kuyruk 11 ilerleyince boşalır, çarpmaz)
        assertEquals(true, snakeStep(self, 0, r).alive)
        val self2 = SnakeState(5, 5, listOf(12, 13, 8, 7, 11, 16, 15), 1, 24, 0, true)   // baş 12, yukarı=7 gövdede
        assertEquals(false, snakeStep(self2, 1, r).alive)
        assertEquals(170, snakeDelay(0)); assertEquals(160, snakeDelay(50)); assertEquals(70, snakeDelay(10_000))
        assertEquals(-1, snakeFood(4, listOf(0, 1, 2, 3), r))
    }

    @Test fun gameBlocks() {
        BLOCK_SHAPES.forEachIndexed { i, c ->
            assertEquals(4, c.size)
            var cur = c; repeat(4) { cur = rotateCells(cur) }
            assertEquals(c.sortedWith(compareBy({ it.second }, { it.first })), cur.sortedWith(compareBy({ it.second }, { it.first })))
            for (r in 0..3) { val p = pieceCells(i, r); assertEquals(4, p.size); assertEquals(0, p.minOf { it.first }); assertEquals(0, p.minOf { it.second }) }
        }
        assertEquals(4, pieceCells(0, 0).maxOf { it.first } + 1); assertEquals(4, pieceCells(0, 1).maxOf { it.second } + 1)   // I yatay/dikey
        val empty = IntArray(BW * BH)
        assertEquals(true, blockFits(empty, 0, 0, 0, 0)); assertEquals(false, blockFits(empty, 0, 0, -1, 0)); assertEquals(false, blockFits(empty, 0, 0, 7, 0))
        assertEquals(false, blockFits(empty, 0, 0, 0, BH))
        val r = java.util.Random(3)
        val s0 = BlockState(empty, 0, 0, 3, 0, 1, 0, 0, false)
        assertEquals(2, blockMove(s0, -1).px); assertEquals(0, blockMove(s0.copy(px = 0), -1).px)
        assertEquals(1, blockRotate(s0).rot)
        // sert bırakma: boş tahtada yatay I en alt satırı doldurur
        val hd = blockHardDrop(s0, r); assertEquals(4, hd.board.count { it != 0 }); assertEquals(true, (BH - 1) * BW + 3 in hd.board.indices.filter { hd.board[it] != 0 }); assertEquals(2 * (BH - 1), hd.score)
        // satır silme: alt satırda 0..3 boş, yatay I oraya oturur
        val b = IntArray(BW * BH); for (x in 4 until BW) b[(BH - 1) * BW + x] = 3
        val lk = blockLock(BlockState(b, 0, 0, 0, BH - 1, 2, 0, 0, false), r)
        assertEquals(1, lk.lines); assertEquals(100, lk.score); assertEquals(0, lk.board.count { it != 0 }); assertEquals(2, lk.shape)
        // üstte kalan bloklar aşağı kayar
        val b2 = b.copyOf(); b2[(BH - 2) * BW + 9] = 5
        val lk2 = blockLock(BlockState(b2, 0, 0, 0, BH - 1, 2, 0, 0, false), r); assertEquals(5, lk2.board[(BH - 1) * BW + 9])
        // doluyken yeni parça sığmıyorsa oyun biter
        val top = IntArray(BW * BH) { if (it < BW * 3 && it % BW != 9) 1 else 0 }   // satırlar tam dolu değil: silinmez
        assertEquals(true, blockLock(BlockState(top, 1, 0, 0, 5, 0, 0, 0, false), r).over)
        assertEquals(700, blockDelay(0)); assertEquals(640, blockDelay(10)); assertEquals(100, blockDelay(1000))
    }

    @Test fun orbitLogic() {
        assertEquals(1f, orbitScale(1120f, 630f), 0.0001f)
        assertEquals(1f, orbitScale(1400f, 630f), 0.0001f)   // geniş ekran: yükseklik belirler
        assertEquals(0.5f, orbitScale(560f, 900f), 0.0001f)  // dar ekran: genişlik belirler
        assertEquals(11, LayoutStyles.size); assertEquals("orbit", LayoutStyles.last().id)
        assertEquals("ORBIT • COSMIC", Themes[LayoutStyles.size.let { (it - 1) * PALETTE_COUNT }].title)
        fun e(t: String, k: String = t) = HubEntry(t, "", "", null, "", 0f, k)
        fun app(t: String, pkg: String) = HubEntry(t, "Son açılan", "Uygulamalar", null, "", 0f, "app:a:$pkg", pkg)
        assertEquals(listOf("Diziler", "Filmler", "Kanallar", "Uygulamalar"), OrbitSection.values().map { it.title })
        val cs = listOf(e("CS1")); val ser = listOf(e("CS1"), e("S2"), e("S3"))   // CS1 hem "devam" hem öneri listesinde: bir kez girer
        val cm = listOf(e("CM1")); val mov = listOf(e("M1"))
        val cc = listOf(e("CH0", "ch:0")); val ch = listOf(e("TRT", "ch:1"))
        val apps = listOf(app("Netflix", "com.netflix"), app("Netflix", "com.netflix"), app("YouTube", "com.yt"))
        val (a, fa) = orbitPool(OrbitSection.SERIES, cs, ser, cm, mov, cc, ch, apps)
        assertEquals(listOf("CS1", "S2", "S3"), a.map { it.title }); assertEquals(false, fa)
        assertEquals(listOf("CM1", "M1"), orbitPool(OrbitSection.MOVIES, cs, ser, cm, mov, cc, ch, apps).first.map { it.title })
        assertEquals(listOf("CH0", "TRT"), orbitPool(OrbitSection.CHANNELS, cs, ser, cm, mov, cc, ch, apps).first.map { it.title })
        assertEquals(listOf("Netflix", "YouTube"), orbitPool(OrbitSection.APPS, cs, ser, cm, mov, cc, ch, apps).first.map { it.title })   // aynı uygulama iki kez girmez
        // bölümde içerik yoksa tüm bölümlere düşer ve bunu bildirir
        val (f, ff) = orbitPool(OrbitSection.SERIES, emptyList(), emptyList(), cm, mov, cc, ch, apps)
        assertEquals(true, ff); assertEquals(listOf("CM1", "CH0", "M1", "TRT", "Netflix", "YouTube"), f.map { it.title })
        val (none, fn) = orbitPool(OrbitSection.MOVIES, emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        assertEquals(true, fn); assertEquals(0, none.size)
        // aynı uygulama hem film hem dizi rafında olsa da bir kez girer
        val app1 = HubEntry("Netflix", "Filmleri aç", "Uygulamalar", null, "", 0f, "app:m:com.netflix", "com.netflix")
        val app2 = HubEntry("Netflix", "Dizileri aç", "Uygulamalar", null, "", 0f, "app:s:com.netflix", "com.netflix")
        assertEquals(1, orbitInterleave(listOf(app1), listOf(app2)).size)
        assertEquals(listOf("C", "A", "B"), orbitPick(listOf(e("A"), e("B"), e("C")), 2, 4).map { it.title })
        assertEquals(listOf("B"), orbitPick(listOf(e("A"), e("B")), 3, 1).map { it.title })
        assertEquals(emptyList<HubEntry>(), orbitPick(emptyList(), 0, 4))
        assertEquals(listOf(1), orbitSlotIdx(1)); assertEquals(listOf(0, 2), orbitSlotIdx(2)); assertEquals(listOf(0, 1, 2, 3), orbitSlotIdx(9)); assertEquals(emptyList<Int>(), orbitSlotIdx(0))
        val noon = java.util.Calendar.getInstance().apply { set(2026, java.util.Calendar.JUNE, 1, 12, 0, 0); set(java.util.Calendar.MILLISECOND, 0) }.timeInMillis
        assertEquals(0.5f, dayFrac(noon, noon), 0.001f)
        assertEquals(0f, dayFrac(noon - 86_400_000L, noon), 0.0001f)   // dünün anı: 0'a kırpılır
    }

    @Test fun orbitIsDefaultTheme() {
        val orbit = LayoutStyles.indexOfFirst { it.id == "orbit" }
        assertEquals(orbit * PALETTE_COUNT, layoutThemeIndex("orbit", 0))
        assertEquals(orbit * PALETTE_COUNT + 3, layoutThemeIndex("orbit", 9 * PALETTE_COUNT + 3))   // VİTRİN PRO'daki renk korunur
        assertEquals("orbit", Themes[layoutThemeIndex("orbit", 77)].layout)
        assertEquals(hubThemeIndex(5), layoutThemeIndex("hub", 5))
    }

    @Test fun goldParse() {
        assertEquals(6206.24, parseGold("""{"xau":{"price":6206.24,"currency":"TRY","unit":"gram"},"spot_usd_oz":4300.5}""")!!, 0.0001)
        assertEquals(null, parseGold("""{"spot_usd_oz":4300.5}"""))
        assertEquals(null, parseGold("""{"xau":{"price":0}}"""))
        assertEquals("6206,24", goldText(6206.24))
    }

    private val sh = listOf(
        GhAsset("SmartTube_stable_32.80_arm64-v8a.apk", 1, "https://github.com/x/a.apk", ""),
        GhAsset("SmartTube_stable_32.80_armeabi-v7a.apk", 1, "https://github.com/x/b.apk", ""),
        GhAsset("SmartTube_stable_32.80_universal.apk", 1, "https://github.com/x/c.apk", ""),
        GhAsset("SmartTube_stable_32.80_x86.apk", 1, "https://github.com/x/d.apk", ""),
        GhAsset("SmartTube_beta_32.80_arm64-v8a.apk", 1, "https://github.com/x/e.apk", ""),
        GhAsset("app-debug.apk", 1, "https://github.com/x/f.apk", ""),
        GhAsset("notes.txt", 1, "https://github.com/x/g.txt", "")
    )

    @Test fun marketPickApk() {
        assertEquals("SmartTube_stable_32.80_arm64-v8a.apk", pickApk(sh, listOf("arm64-v8a", "armeabi-v7a"), "stable")!!.name)
        assertEquals("SmartTube_stable_32.80_armeabi-v7a.apk", pickApk(sh, listOf("armeabi-v7a"), "stable")!!.name)
        assertEquals("SmartTube_stable_32.80_x86.apk", pickApk(sh, listOf("x86_64", "x86"), "stable")!!.name)
        assertEquals("SmartTube_stable_32.80_universal.apk", pickApk(sh, listOf("mips"), "stable")!!.name)
        assertEquals(null, pickApk(listOf(GhAsset("a-debug.apk", 1, "https://github.com/a", ""), GhAsset("b.zip", 1, "https://github.com/b", "")), listOf("arm64-v8a")))
        assertEquals("tek.apk", pickApk(listOf(GhAsset("tek.apk", 1, "https://github.com/t", "")), listOf("arm64-v8a"))!!.name)
        assertEquals(null, pickApk(listOf(GhAsset("tek.apk", 1, "http://github.com/t", "")), listOf("arm64-v8a")))   // https değil
        assertEquals("arm64-v8a", nameAbi("x_arm64-v8a.apk")); assertEquals("x86_64", nameAbi("x_x86_64.apk")); assertEquals(null, nameAbi("latest-release.apk"))
    }

    @Test fun marketReleaseAndVersions() {
        val r = parseGhRelease("""{"tag_name":"32.80s","assets":[{"name":"a.apk","size":5,"browser_download_url":"https://github.com/a.apk","digest":null},{"name":"b.apk","size":6,"browser_download_url":"https://github.com/b.apk","digest":"sha256:ab12"}]}""")!!
        assertEquals("32.80s", r.tag); assertEquals(2, r.assets.size); assertEquals("", r.assets[0].digest); assertEquals("sha256:ab12", r.assets[1].digest)
        assertEquals(null, parseGhRelease("{}")); assertEquals(null, parseGhRelease("bozuk"))
        assertEquals("32.80", normVer("32.80s")); assertEquals("1.2.3", normVer("v1.2.3-beta")); assertEquals("", normVer("yok"))
        assertEquals(false, hasNewer("32.80s", "32.80")); assertEquals(true, hasNewer("32.81s", "32.80")); assertEquals(false, hasNewer("", "1.0")); assertEquals(false, hasNewer("v2", "bozuk"))
        assertEquals(true, digestOk("", "abc")); assertEquals(true, digestOk("sha256:ABC", "abc")); assertEquals(false, digestOk("sha256:abd", "abc"))
        assertEquals(true, trustedHost("github.com")); assertEquals(true, trustedHost("release-assets.githubusercontent.com")); assertEquals(false, trustedHost("evilgithub.com")); assertEquals(false, trustedHost("github.com.evil.io"))
    }

    @Test fun marketCatalogSane() {
        assertEquals(MarketCatalog.size, MarketCatalog.map { it.id }.toSet().size)
        assertEquals(MarketCatalog.size, MarketCatalog.map { it.pkg }.toSet().size)
        MarketCatalog.forEach { a ->
            assertEquals(a.id, true, a.cat in MarketCats)
            assertEquals(a.id, true, a.repo.isNotBlank() || a.play)
            assertEquals(a.id, true, a.repo.isBlank() || Regex("[\\w.-]+/[\\w.-]+").matches(a.repo))
            assertEquals(a.id, true, Regex("[a-z][a-z0-9_]*(\\.[a-zA-Z0-9_]+)+").matches(a.pkg))
        }
        // Her paket adı manifest <queries> içinde olmalı; yoksa "kurulu" durumu okunamaz.
        val mf = listOf("src/main/AndroidManifest.xml", "app/src/main/AndroidManifest.xml").map { java.io.File(it) }.first { it.exists() }.readText()
        MarketCatalog.forEach { a -> assertEquals(a.pkg, true, mf.contains("<package android:name=\"" + a.pkg + "\"")) }
    }

    @Test fun marketFilterAndStatus() {
        val all = MarketCatalog
        assertEquals(all.size, filterMarket(all, "Tümü", "", emptySet()).size)
        assertEquals(true, filterMarket(all, "Oyun", "", emptySet()).all { it.cat == "Oyun" })
        assertEquals(listOf("vlc"), filterMarket(all, "Tümü", "videolan", emptySet()).map { it.id })
        assertEquals(listOf("smarttube"), filterMarket(all, "Kurulu", "", setOf("org.smarttube.stable")).map { it.id })
        assertEquals(listOf("lemuroid"), filterMarket(all, "Tümü", "retro lemu", emptySet()).map { it.id })
        val a = all.first { it.id == "vlc" }
        assertEquals("Video • GPL-2.0 • TV uyumlu", marketStatus(a, null, null, MSt()))
        assertEquals("Kurulu • v3.6", marketStatus(a, 1L to "3.6", null, MSt()))
        assertEquals("Güncelleme var (3.7)", marketStatus(a, 1L to "3.6", "3.7", MSt()))
        assertEquals("İndiriliyor %42", marketStatus(a, null, null, MSt(MPhase.DOWNLOADING, 0.42f)))
        assertEquals("Başarısız: hata", marketStatus(a, null, null, MSt(MPhase.FAILED, 0f, "hata")))
    }

    @Test fun game2048() {
        assertEquals(listOf(4, 4, 0, 0), slideRow(intArrayOf(2, 2, 2, 2)).first.toList()); assertEquals(8, slideRow(intArrayOf(2, 2, 2, 2)).second)
        assertEquals(listOf(4, 4, 0, 0), slideRow(intArrayOf(2, 0, 2, 4)).first.toList())
        assertEquals(listOf(8, 8, 0, 0), slideRow(intArrayOf(4, 4, 8, 0)).first.toList())
        assertEquals(listOf(4, 2, 0, 0), slideRow(intArrayOf(2, 2, 2, 0)).first.toList())   // bir kez birleşir
        val b = IntArray(16); b[0] = 2; b[1] = 2; b[5] = 4
        assertEquals(listOf(4, 0, 0, 0), slide2048(b, 0).first.take(4)); assertEquals(4, slide2048(b, 0).second)
        assertEquals(listOf(0, 0, 0, 4), slide2048(b, 2).first.take(4))
        val up = slide2048(b, 1).first; assertEquals(2, up[0]); assertEquals(2, up[1]); assertEquals(4, up[5])
        val dn = slide2048(b, 3).first; assertEquals(2, dn[12]); assertEquals(4, dn[13])
        assertEquals(true, slide2048(IntArray(16), 0).first.contentEquals(IntArray(16)))
        val full = IntArray(16) { if ((it / 4 + it % 4) % 2 == 0) 2 else 4 }
        assertEquals(false, canMove2048(full)); assertEquals(true, canMove2048(b))
        val sp = spawn2048(IntArray(16), java.util.Random(1)); assertEquals(1, sp.count { it != 0 }); assertEquals(true, sp.first { it != 0 } in listOf(2, 4))
        assertEquals(full.toList(), spawn2048(full, java.util.Random(1)).toList())
    }

    @Test fun gameSnake() {
        val r = java.util.Random(7)
        var s = snakeNew(20, 12, r)
        assertEquals(3, s.body.size); assertEquals(2, s.dir); assertEquals(true, s.food !in s.body)
        val head = s.body[0]
        s = snakeStep(s.copy(food = 0), 2, r); assertEquals(head + 1, s.body[0]); assertEquals(3, s.body.size)
        assertEquals(s.dir, snakeTurn(s.dir, 0))   // ters yön yok sayılır
        assertEquals(1, snakeTurn(2, 1))
        // yem: uzar ve 10 puan
        val e = snakeStep(s.copy(food = s.body[0] + 1), 2, r); assertEquals(4, e.body.size); assertEquals(10, e.score); assertEquals(true, e.food !in e.body)
        // duvar
        val wall = SnakeState(5, 5, listOf(4, 3, 2), 2, 24, 0, true); assertEquals(false, snakeStep(wall, 2, r).alive)
        // kendine çarpma
        val self = SnakeState(5, 5, listOf(12, 13, 8, 7, 6, 11), 3, 24, 0, true)
        // baş 12 (2,2) aşağı → 17 boş; sola dön → 11 gövdede (kuyruk 11 ilerleyince boşalır, çarpmaz)
        assertEquals(true, snakeStep(self, 0, r).alive)
        val self2 = SnakeState(5, 5, listOf(12, 13, 8, 7, 11, 16, 15), 1, 24, 0, true)   // baş 12, yukarı=7 gövdede
        assertEquals(false, snakeStep(self2, 1, r).alive)
        assertEquals(170, snakeDelay(0)); assertEquals(160, snakeDelay(50)); assertEquals(70, snakeDelay(10_000))
        assertEquals(-1, snakeFood(4, listOf(0, 1, 2, 3), r))
    }

    @Test fun gameBlocks() {
        BLOCK_SHAPES.forEachIndexed { i, c ->
            assertEquals(4, c.size)
            var cur = c; repeat(4) { cur = rotateCells(cur) }
            assertEquals(c.sortedWith(compareBy({ it.second }, { it.first })), cur.sortedWith(compareBy({ it.second }, { it.first })))
            for (r in 0..3) { val p = pieceCells(i, r); assertEquals(4, p.size); assertEquals(0, p.minOf { it.first }); assertEquals(0, p.minOf { it.second }) }
        }
        assertEquals(4, pieceCells(0, 0).maxOf { it.first } + 1); assertEquals(4, pieceCells(0, 1).maxOf { it.second } + 1)   // I yatay/dikey
        val empty = IntArray(BW * BH)
        assertEquals(true, blockFits(empty, 0, 0, 0, 0)); assertEquals(false, blockFits(empty, 0, 0, -1, 0)); assertEquals(false, blockFits(empty, 0, 0, 7, 0))
        assertEquals(false, blockFits(empty, 0, 0, 0, BH))
        val r = java.util.Random(3)
        val s0 = BlockState(empty, 0, 0, 3, 0, 1, 0, 0, false)
        assertEquals(2, blockMove(s0, -1).px); assertEquals(0, blockMove(s0.copy(px = 0), -1).px)
        assertEquals(1, blockRotate(s0).rot)
        // sert bırakma: boş tahtada yatay I en alt satırı doldurur
        val hd = blockHardDrop(s0, r); assertEquals(4, hd.board.count { it != 0 }); assertEquals(true, (BH - 1) * BW + 3 in hd.board.indices.filter { hd.board[it] != 0 }); assertEquals(2 * (BH - 1), hd.score)
        // satır silme: alt satırda 0..3 boş, yatay I oraya oturur
        val b = IntArray(BW * BH); for (x in 4 until BW) b[(BH - 1) * BW + x] = 3
        val lk = blockLock(BlockState(b, 0, 0, 0, BH - 1, 2, 0, 0, false), r)
        assertEquals(1, lk.lines); assertEquals(100, lk.score); assertEquals(0, lk.board.count { it != 0 }); assertEquals(2, lk.shape)
        // üstte kalan bloklar aşağı kayar
        val b2 = b.copyOf(); b2[(BH - 2) * BW + 9] = 5
        val lk2 = blockLock(BlockState(b2, 0, 0, 0, BH - 1, 2, 0, 0, false), r); assertEquals(5, lk2.board[(BH - 1) * BW + 9])
        // doluyken yeni parça sığmıyorsa oyun biter
        val top = IntArray(BW * BH) { if (it < BW * 3 && it % BW != 9) 1 else 0 }   // satırlar tam dolu değil: silinmez
        assertEquals(true, blockLock(BlockState(top, 1, 0, 0, 5, 0, 0, 0, false), r).over)
        assertEquals(700, blockDelay(0)); assertEquals(640, blockDelay(10)); assertEquals(100, blockDelay(1000))
    }

    @Test fun orbitLogic() {
        assertEquals(1f, orbitScale(1120f, 630f), 0.0001f)
        assertEquals(1f, orbitScale(1400f, 630f), 0.0001f)   // geniş ekran: yükseklik belirler
        assertEquals(0.5f, orbitScale(560f, 900f), 0.0001f)  // dar ekran: genişlik belirler
        assertEquals(11, LayoutStyles.size); assertEquals("orbit", LayoutStyles.last().id)
        assertEquals("ORBIT • COSMIC", Themes[LayoutStyles.size.let { (it - 1) * PALETTE_COUNT }].title)
        fun e(t: String, sub: String = "", g: String = "", k: String = t) = HubEntry(t, sub, g, null, "", 0f, k)
        assertEquals(true, moodMatches(OrbitMood.SPORT, e("beIN SPORTS 1")))
        assertEquals(true, moodMatches(OrbitMood.FAMILY, e("Pamuk Prenses", g = "ÇOCUK")))
        assertEquals(true, moodMatches(OrbitMood.FOCUS, e("Dünya", g = "BELGESEL")))
        assertEquals(true, moodMatches(OrbitMood.FOCUS, e("Bir Film", sub = "BİLİM kurgu belgesel")))
        assertEquals(false, moodMatches(OrbitMood.SPORT, e("Gelin")))
        assertEquals(true, moodMatches(OrbitMood.TONIGHT, e("x")))
        assertEquals("Rahat Gece", orbitMoodLabel(OrbitMood.TONIGHT, 22)); assertEquals("Rahat Gece", orbitMoodLabel(OrbitMood.TONIGHT, 2))
        assertEquals("Cozy Night", orbitMoodLabel(OrbitMood.TONIGHT, 22, true)); assertEquals("Game Day", orbitMoodLabel(OrbitMood.SPORT, 3, true))
        assertEquals("Tonight", OrbitMood.TONIGHT.label(true)); assertEquals("Bu Akşam", OrbitMood.TONIGHT.label(false))
        assertEquals("Sakin Sabah", orbitMoodLabel(OrbitMood.TONIGHT, 8)); assertEquals("Maç Heyecanı", orbitMoodLabel(OrbitMood.SPORT, 3))
        val cont = listOf(e("A"), e("B")); val movies = listOf(e("M1"), e("M2", g = "Spor")); val series = listOf(e("S1"))
        val chans = listOf(e("TRT Spor", k = "ch:1"), e("Kanal", k = "ch:2"))
        val (tonight, fb) = orbitPool(OrbitMood.TONIGHT, cont, movies, series, chans)
        assertEquals(listOf("A", "B", "M1", "S1", "TRT Spor", "M2", "Kanal"), tonight.map { it.title }); assertEquals(false, fb)
        val (sport, fb2) = orbitPool(OrbitMood.SPORT, cont, movies, series, chans)
        assertEquals(listOf("M2", "TRT Spor"), sport.map { it.title }); assertEquals(false, fb2)
        val (fam, fb3) = orbitPool(OrbitMood.FAMILY, cont, movies, series, chans)   // uyan içerik yok: genel öneriye düşer ve bunu bildirir
        assertEquals(tonight, fam); assertEquals(true, fb3)
        // aynı uygulama hem film hem dizi rafında olsa da bir kez girer
        val app1 = HubEntry("Netflix", "Filmleri aç", "Uygulamalar", null, "", 0f, "app:m:com.netflix", "com.netflix")
        val app2 = HubEntry("Netflix", "Dizileri aç", "Uygulamalar", null, "", 0f, "app:s:com.netflix", "com.netflix")
        assertEquals(1, orbitInterleave(listOf(app1), listOf(app2)).size)
        assertEquals(listOf("C", "A", "B"), orbitPick(listOf(e("A"), e("B"), e("C")), 2, 4).map { it.title })
        assertEquals(listOf("B"), orbitPick(listOf(e("A"), e("B")), 3, 1).map { it.title })
        assertEquals(emptyList<HubEntry>(), orbitPick(emptyList(), 0, 4))
        assertEquals(listOf(1), orbitSlotIdx(1)); assertEquals(listOf(0, 2), orbitSlotIdx(2)); assertEquals(listOf(0, 1, 2, 3), orbitSlotIdx(9)); assertEquals(emptyList<Int>(), orbitSlotIdx(0))
        val noon = java.util.Calendar.getInstance().apply { set(2026, java.util.Calendar.JUNE, 1, 12, 0, 0); set(java.util.Calendar.MILLISECOND, 0) }.timeInMillis
        assertEquals(0.5f, dayFrac(noon, noon), 0.001f)
        assertEquals(0f, dayFrac(noon - 86_400_000L, noon), 0.0001f)   // dünün anı: 0'a kırpılır
    }
}
