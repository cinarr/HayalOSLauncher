package com.hayalos.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.hayalos.launcher.service.HayalNotificationListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val homeSignal = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(5, 6, 9)
        window.navigationBarColor = android.graphics.Color.rgb(5, 6, 9)
        Remap.init(applicationContext)
        Idle.load(applicationContext)
        Crash.install(applicationContext)
        if (savedInstanceState == null && bootLaunchOk(android.os.SystemClock.elapsedRealtime(), Idle.bootApp, Idle.bootDone)) {
            Idle.bootDone = true
            val pkg = Idle.bootApp
            android.os.Handler(mainLooper).postDelayed({
                try { packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } } catch (_: Exception) {}
            }, 2500)
        }
        setContent { HayalApp(homeSignal.intValue) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) homeSignal.intValue++
    }

    /** Açılış animasyonunu herhangi bir tuşla atlama ve Kumanda eşleştirici. */
    override fun onResume() { super.onResume(); Idle.touch() }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        Idle.touch()
        if (Idle.saverOn) { Idle.saverOn = false; return true }
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(ev: KeyEvent): Boolean {
        Idle.touch()
        if (Idle.saverOn) { if (ev.action == KeyEvent.ACTION_DOWN) Idle.saverOn = false; return true }
        if (ev.action == KeyEvent.ACTION_DOWN) { Perf.skipBoot?.let { it(); return true } }
        if (Remap.dispatch(ev)) return true
        return super.dispatchKeyEvent(ev)
    }
}

internal val FONT_SCALE = floatArrayOf(0.9f, 1f, 1.15f, 1.3f)
internal val UI_SCALE = floatArrayOf(0.85f, 1f, 1.15f, 1.3f)
internal val CORNER_SCALE = floatArrayOf(0.4f, 1f, 1.5f, 2f)

private val lockedPages = setOf("settings", "control", "widgets", "keytest", "notif", "remap", "cards", "perf", "tvinput", "update", "wallpaper", "icons", "audio", "frame", "phone", "iptv", "market")

@Composable
fun HayalApp(homeSignal: Int) {
    val ctx = LocalContext.current
    val prof = remember { Profiles(ctx) }
    val profId = prof.current.value
    val isChild = profId == ProfileIds.CHILD
    val prefs = remember(profId) { ctx.getSharedPreferences(ProfileIds.prefsName(profId), Context.MODE_PRIVATE) }
    val cfg = remember(prefs) { Cfg(prefs) }
    val store = remember(prefs) { Store(prefs) }
    val live = remember { Live() }
    val theme0 = Themes[cfg.theme.intValue.coerceIn(0, Themes.size - 1)]
    val theme = theme0.copy(corner = theme0.corner * CORNER_SCALE[cfg.cornerLvl.intValue.coerceIn(0, 3)])

    LaunchedEffect(Unit) { withFrameNanos { }; Perf.recordFirstFrame(ctx) }

    // Uygulama listesi: arayüz hemen açılır, liste arka planda yüklenir.
    var tick by remember { mutableIntStateOf(0) }
    val rawApps by produceState(initialValue = emptyList<TvApp>(), tick) {
        val t0 = SystemClock.elapsedRealtime()
        value = withContext(Dispatchers.Default) { loadApps(ctx) }
        Perf.appsMs = SystemClock.elapsedRealtime() - t0
    }
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() { override fun onReceive(c: Context?, i: Intent?) { tick++ } }
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED); addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ctx.registerReceiver(receiver, f)
        onDispose { try { ctx.unregisterReceiver(receiver) } catch (_: Exception) {} }
    }

    // Uygulama arka plandayken ağ ve sensör yoklaması durdurulur (hız ve pil tasarrufu)
    val fg = remember { mutableStateOf(true) }
    DisposableEffect(Unit) {
        val lc = (ctx as? ComponentActivity)?.lifecycle
        val ob = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_START) fg.value = true
            else if (e == androidx.lifecycle.Lifecycle.Event.ON_STOP) fg.value = false
        }
        lc?.addObserver(ob)
        onDispose { lc?.removeObserver(ob) }
    }
    suspend fun awaitFg() { if (!fg.value) snapshotFlow { fg.value }.first { it } }

    // Güncelleme denetimi: açılışta ve 6 saatte bir (kapatılabilir)
    LaunchedEffect(cfg.autoUpdate.value) {
        delay(8_000)
        while (cfg.autoUpdate.value) {
            awaitFg()
            Updates.check()
            val r = Updates.latest
            if (Updates.hasNew() && r != null && cfg.updSeen != r.tag) {
                cfg.updSeen = r.tag
                Toast.makeText(ctx, "HayalOS " + r.tag + " yayınlandı • durum çubuğundaki güncelleme simgesine bas", Toast.LENGTH_LONG).show()
                Updates.notify(ctx, r)
            }
            delay(6 * 3_600_000L)
        }
    }

    // Günlük duvar kâğıdı: gün değişince çerçeve fotoğraflarından sıradaki uygulanır
    LaunchedEffect(cfg.wpDaily.value, profId) {
        while (cfg.wpDaily.value) {
            awaitFg()
            val day = System.currentTimeMillis() / 86_400_000L
            if (cfg.wpDailyDay != day) {
                val key = wpKey(cfg, profId, Themes[cfg.theme.intValue.coerceIn(0, Themes.size - 1)].id)
                withContext(Dispatchers.IO) { Wp.applyDaily(ctx, key, day) }
                cfg.wpDailyDay = day
            }
            delay(30 * 60_000L)
        }
    }

    // Canlı veriler (tasarruf profilinde daha seyrek yoklanır)
    val pollMs = if (cfg.perf.intValue == 1) 15_000L else 5_000L
    LaunchedEffect(pollMs) {
        while (true) {
            awaitFg()
            live.stats = withContext(Dispatchers.Default) { readStats(ctx) }
            val b = readBattery(ctx); live.battery = b.first; live.charging = b.second
            live.usb = readUsb(ctx); live.bluetooth = readBluetooth(ctx)
            readVolume(ctx).let { live.volumePct = it.first; live.muted = it.second }
            live.notifCount = HayalNotificationListener.items.size
            delay(pollMs)
        }
    }
    LaunchedEffect(cfg.wMedia.value, pollMs) {
        while (cfg.wMedia.value) {
            awaitFg()
            val r = withContext(Dispatchers.Default) { readMedia(ctx) }
            live.mediaPermission = r.first; live.media = r.second
            delay(if (pollMs > 5_000L) 4_000L else 2_000L)
        }
    }
    LaunchedEffect(cfg.city.intValue, cfg.wWeather.value) {
        live.weather = null; live.weatherFailed = false
        while (cfg.wWeather.value) {
            awaitFg()
            val w = withContext(Dispatchers.IO) { fetchWeather(Cities[cfg.city.intValue.coerceIn(0, Cities.size - 1)]) }
            if (w != null) { live.weather = w; live.weatherFailed = false } else live.weatherFailed = true
            delay(if (w == null) 60_000L else 1_800_000L)
        }
    }

    LaunchedEffect(cfg.wNews.value, cfg.wFx.value, cfg.newsSrc.intValue, cfg.customRss.value, profId) {
        // Haber ve döviz yalnızca ilgili kart açıkken ve yalnızca HTTPS kaynaklardan alınır.
        live.news = emptyList(); live.newsFailed = false
        while (cfg.wNews.value || cfg.wFx.value) {
            awaitFg()
            if (cfg.wNews.value) {
                val srcs = newsSources(cfg); val src = srcs[cfg.newsSrc.intValue.coerceIn(0, srcs.size - 1)]
                val n = withContext(Dispatchers.IO) { fetchRss(src.first, src.second) }
                if (n != null) { live.news = n; live.newsFailed = false } else live.newsFailed = true
            }
            if (cfg.wFx.value) {
                val f = withContext(Dispatchers.IO) { fetchFx() }
                if (f != null) { live.fx = f; live.fxFailed = false } else live.fxFailed = true
            }
            delay(if (live.newsFailed || live.fxFailed) 60_000L else 900_000L)
        }
    }

    var rssEdit by remember { mutableStateOf(false) }
    // Duvar kâğıdı (profil başına) ve dosya seçici
    val wpVer = Wp.version
    val wpK = wpKey(cfg, profId, theme.id)
    val wpBmp by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, wpK, wpVer) {
        value = withContext(Dispatchers.IO) {
            try { Wp.file(ctx, wpK).takeIf { it.exists() }?.let { android.graphics.BitmapFactory.decodeFile(it.absolutePath)?.asImageBitmap() } } catch (_: Throwable) { null }
        }
    }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) Toast.makeText(ctx, if (Wp.importUri(ctx, wpK, uri)) "Duvar kâğıdı uygulandı" else "Görsel okunamadı", Toast.LENGTH_LONG).show()
    }
    val scopeVid = androidx.compose.runtime.rememberCoroutineScope()
    val framePicker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) Toast.makeText(ctx, if (Frame.add(ctx, uri)) "Fotoğraf eklendi" else "Görsel okunamadı", Toast.LENGTH_LONG).show()
    }
    val videoPicker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            Toast.makeText(ctx, "Video kopyalanıyor…", Toast.LENGTH_SHORT).show()
            scopeVid.launch {
                val ok = withContext(Dispatchers.IO) { Frame.addVideo(ctx, uri) }
                Toast.makeText(ctx, if (ok) "Video eklendi" else "Video eklenemedi (300 MB üstü veya okunamadı)", Toast.LENGTH_LONG).show()
            }
        }
    }
    SideEffect { Frame.videoLaunch = { videoPicker.launch(arrayOf("video/*")) } }
    SideEffect { Frame.launch = { framePicker.launch(arrayOf("image/*")) } }
    LaunchedEffect(Unit) { if (cfg.bootSound.value && cfg.boot.value) playBootSound(ctx) }
    SideEffect { Dlg.rss = { rssEdit = true } }
    val iconPicker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        val pkg = IconOv.pending
        if (uri != null && pkg != null) Toast.makeText(ctx, if (IconOv.save(ctx, profId, pkg, uri)) "Özel simge uygulandı" else "Görsel okunamadı", Toast.LENGTH_LONG).show()
    }
    SideEffect { IconOv.pick = { p -> IconOv.pending = p; try { iconPicker.launch(arrayOf("image/*")) } catch (_: Exception) { Toast.makeText(ctx, "Bu cihazda dosya seçici yok", Toast.LENGTH_LONG).show() } } }
    LaunchedEffect(profId, IconOv.version) {
        val m = withContext(Dispatchers.IO) { IconOv.load(ctx, profId) }
        IconOv.map.clear(); IconOv.map.putAll(m)
    }
    SideEffect { Wp.launch = { picker.launch(arrayOf("image/*")) } }

    LaunchedEffect(cfg.wSports.value, cfg.sportsLeague.intValue, profId) {
        live.matches = emptyList(); live.matchesFailed = false
        while (cfg.wSports.value) {
            awaitFg()
            val r = withContext(Dispatchers.IO) { fetchMatches(SportsLeagues[cfg.sportsLeague.intValue.coerceIn(0, SportsLeagues.size - 1)].second) }
            if (r != null) { live.matches = r; live.matchesFailed = false } else live.matchesFailed = true
            delay(if (live.matchesFailed) 120_000L else 1_800_000L)
        }
    }

    // Gezinme durumu
    var page by remember { mutableStateOf("home") }
    var appsTab by remember { mutableStateOf("Tümü") }
    var scene by remember { mutableStateOf(Scene.values().getOrElse(prefs.getInt("scene", 0)) { Scene.ALL }) }
    var turn by remember { mutableIntStateOf(0) }
    var booting by remember { mutableStateOf(cfg.boot.value) }
    var sheet by remember { mutableStateOf<TvApp?>(null) }
    var renaming by remember { mutableStateOf<TvApp?>(null) }
    var quick by remember { mutableStateOf(false) }
    var folderFor by remember { mutableStateOf<TvApp?>(null) }
    var noteEdit by remember { mutableStateOf(false) }
    var pinReq by remember { mutableStateOf<PinReq?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(5000); awaitFg()
            if (page == "home" && !Idle.saverOn && idleDue(android.os.SystemClock.elapsedRealtime(), Idle.last, Idle.saverMin) && Frame.count(ctx) > 0) Idle.saverOn = true
        }
    }
    var whatsNew by remember { mutableStateOf<List<NoteSection>?>(null) }
    LaunchedEffect(Unit) {
        val g = ctx.getSharedPreferences("hayalos_global", android.content.Context.MODE_PRIVATE)
        val last = g.getString("lastRunVer", null)
        if (last != BuildConfig.VERSION_NAME) {
            g.edit().putString("lastRunVer", BuildConfig.VERSION_NAME).apply()
            if (last != null) {
                val n = parseNotes(versionSection(readChangelog(ctx), baseVersion()))
                if (n.isNotEmpty()) whatsNew = n
            }
        }
    }
    var unlocked by remember { mutableStateOf(false) }

    var prevTheme by remember { mutableIntStateOf(cfg.theme.intValue) }
    LaunchedEffect(cfg.theme.intValue) {
        val cur = cfg.theme.intValue
        if (cur != prevTheme) {
            if (cfg.themeMem.value) { cfg.saveThemeMem(Themes[prevTheme.coerceIn(0, Themes.size - 1)].id); cfg.loadThemeMem(Themes[cur.coerceIn(0, Themes.size - 1)].id) }
            prevTheme = cur
        }
    }
    LaunchedEffect(booting) { if (booting) { delay(2200); booting = false } }
    DisposableEffect(booting) {
        Perf.skipBoot = if (booting) ({ booting = false }) else null
        onDispose { Perf.skipBoot = null }
    }
    LaunchedEffect(homeSignal) { if (homeSignal > 0) { page = "home"; sheet = null; renaming = null } }
    LaunchedEffect(page) { if (page == "home") unlocked = false }
    BackHandler(enabled = true) {
        if (page == "keytest" || page == "remap" || page == "perf" || page == "tvinput" || page == "update" || page == "wallpaper" || page == "icons" || page == "audio" || page == "frame" || page == "games" || page == "phone") page = "settings" else if (page != "home") page = "home"
    }

    val named = rawApps.map { a -> store.names[a.pkg]?.let { a.copy(label = it) } ?: a }
    val profApps = if (isChild) named.filter { it.pkg in store.allowed } else named
    val visibleApps = orderApps(profApps.filter { it.pkg !in store.hidden }, cfg, store)

    var kidsLock by remember { mutableStateOf(false) }
    remember { Kids.load(ctx); 0 }
    LaunchedEffect(isChild) { while (isChild) { awaitFg(); Kids.used = withContext(Dispatchers.IO) { Kids.usedMinutes(ctx) }; delay(30_000) } }
    val open: (TvApp) -> Unit = { a ->
        if (isChild && Kids.exceeded(ctx)) kidsLock = true
        else if (launchPkg(ctx, a.pkg)) store.recordLaunch(a.pkg)
        else Toast.makeText(ctx, "Uygulama açılamadı", Toast.LENGTH_SHORT).show()
    }

    // Çocuk profilinde ayar sayfaları PIN ister
    val askPin: (PinReq) -> Unit = { pinReq = it }
    val go: (String) -> Unit = { p ->
        if (isChild && !unlocked && p in lockedPages)
            pinReq = PinReq("Ebeveyn PIN'i") { pin -> prof.verify(pin) ?: run { unlocked = true; page = p; null } }
        else page = p
    }
    val showQuick: () -> Unit = {
        if (isChild && !unlocked) pinReq = PinReq("Ebeveyn PIN'i") { pin -> prof.verify(pin) ?: run { quick = true; null } }
        else quick = true
    }
    val doSwitch: (String) -> Unit = { t ->
        prof.switchTo(t); page = "home"; unlocked = false; sheet = null; renaming = null; quick = false
    }
    val switchProfile: (String) -> Unit = { t ->
        when {
            t == profId -> {}
            t != ProfileIds.MAIN && !prof.hasPin -> Toast.makeText(ctx, "Önce Ayarlar > Profiller bölümünden PIN belirle", Toast.LENGTH_LONG).show()
            profId != ProfileIds.MAIN -> pinReq = PinReq("Profil değiştirmek için PIN") { pin -> prof.verify(pin) ?: run { doSwitch(t); null } }
            else -> doSwitch(t)
        }
    }

    val ui = UiCtx(
        cfg, store, live, visibleApps, open, { if (!isChild) sheet = it },
        go, { tab -> appsTab = tab; page = "apps" }, { action -> openSys(ctx, action) },
        showQuick, { noteEdit = true }, prof, askPin, switchProfile
    )

    // Kumanda eşleştirici eylemleri
    val remapAction = rememberUpdatedState<(String) -> Unit> { a ->
        when {
            a.startsWith("app:") -> { if (!launchPkg(ctx, a.substring(4))) Toast.makeText(ctx, "Uygulama açılamadı", Toast.LENGTH_SHORT).show() }
            a == "quick" -> showQuick()
            a == "go:fav" -> { appsTab = "Favoriler"; page = "apps" }
            a == "go:apps" -> { appsTab = "Tümü"; page = "apps" }
            a.startsWith("go:") -> go(a.substring(3))
        }
    }
    DisposableEffect(Unit) {
        Remap.handler = { a -> remapAction.value(a) }
        onDispose { Remap.handler = null }
    }

    val dens = LocalDensity.current
    val fs = FONT_SCALE[cfg.fontLvl.intValue.coerceIn(0, 3)] * (if (cfg.bigText.value) 1.2f else 1f)
    val us = UI_SCALE[cfg.uiScale.intValue.coerceIn(0, 3)]
    val density = if (fs != 1f || us != 1f) Density(dens.density * us, dens.fontScale * fs / us) else dens
    val glass = floatArrayOf(0.6f, 1f, 1.35f)[cfg.glass.intValue.coerceIn(0, 2)]
    val grow = floatArrayOf(1.03f, 1.06f, 1.10f)[cfg.focusGrow.intValue.coerceIn(0, 2)]

    CompositionLocalProvider(
        LocalDensity provides density, LocalTheme provides theme, LocalHues provides theme.hues,
        LocalGlass provides glass, LocalFocusGrow provides grow, LocalFocusRing provides cfg.focusRing.intValue, LocalAnimSpeed provides cfg.animSpeed.intValue
    ) {
        Box(
            Modifier.fillMaxSize().onKeyEvent { e ->
                val kc = e.nativeKeyEvent.keyCode
                if (e.type == KeyEventType.KeyDown && e.key == Key.Menu && page != "keytest" && page != "remap") { go("control"); true }
                else if (e.type == KeyEventType.KeyDown && page == "home" && sheet == null && !quick &&
                    (kc == android.view.KeyEvent.KEYCODE_CHANNEL_UP || kc == android.view.KeyEvent.KEYCODE_CHANNEL_DOWN || kc == android.view.KeyEvent.KEYCODE_PAGE_UP || kc == android.view.KeyEvent.KEYCODE_PAGE_DOWN)) {
                    val up = kc == android.view.KeyEvent.KEYCODE_CHANNEL_UP || kc == android.view.KeyEvent.KEYCODE_PAGE_UP
                    if (up) cfg.nextLayout() else repeat(LayoutStyles.size - 1) { cfg.nextLayout() }
                    Toast.makeText(ctx, Themes[cfg.theme.intValue.coerceIn(0, Themes.size - 1)].title, Toast.LENGTH_SHORT).show(); true
                } else false
            }
        ) {
            ThemeBackground(theme, cfg.anim.value)
            if (cfg.wpOn.value && wpBmp != null) {
                androidx.compose.foundation.Image(
                    wpBmp!!, null,
                    Modifier.fillMaxSize().then(if (cfg.wpBlurLvl.intValue > 0) Modifier.blur(intArrayOf(0, 6, 14, 26)[cfg.wpBlurLvl.intValue.coerceIn(0, 3)].dp) else Modifier),
                    contentScale = if (cfg.wpFit.value) androidx.compose.ui.layout.ContentScale.Fit else androidx.compose.ui.layout.ContentScale.Crop
                )
                Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = floatArrayOf(0.2f, 0.4f, 0.6f, 0.78f)[cfg.wpDim.intValue.coerceIn(0, 3)])))
            }
            if (cfg.wxScene.value && cfg.perf.intValue == 0 && page == "home") live.weather?.let { WeatherScene(it.code) }
            if (cfg.focusGlow.value && cfg.perf.intValue == 0 && page == "home") FocusGlowLayer()
            Box(Modifier.fillMaxSize().padding(floatArrayOf(0f, 12f, 27f, 42f)[cfg.safe.intValue.coerceIn(0, 3)].dp)) {
            if (booting) BootScreen() else when (page) {
                "apps" -> AppsPage(ui, profApps, appsTab) { page = "home" }
                "widgets" -> WidgetStudioPage(ui) { page = "home" }
                "orbit" -> OrbitPage(ui, scene, { s -> scene = s; turn = 0; prefs.edit().putInt("scene", s.ordinal).apply() }, turn, { turn = it }) { page = "home" }
                "control" -> ControlCenterPage(ui) { page = "home" }
                "settings" -> SettingsPage(ui, named) { page = "home" }
                "search" -> SearchPage(ui, visibleApps) { page = "home" }
                "notif" -> NotifPage(ui) { page = "home" }
                "keytest" -> KeyTestPage { page = "settings" }
                "remap" -> RemapPage(ui) { page = "settings" }
                "cards" -> CardsPage(ui) { page = "home" }
                "perf" -> PerfLabPage(ui) { page = "settings" }
                "tvinput" -> TvInputPage(ui) { page = "settings" }
                "update" -> UpdateCenterPage(ui) { page = "settings" }
                "wallpaper" -> WallpaperPage(ui) { page = "settings" }
                "icons" -> IconStudioPage(ui) { page = "settings" }
                "audio" -> AudioPage(ui) { page = "settings" }
                "frame" -> FramePage(ui) { page = "settings" }
                "crash" -> CrashPage { page = "settings" }
                "devinfo" -> DeviceInfoPage { page = "settings" }
                "iptv" -> IptvPage(ui) { page = "home" }
                "content" -> ContentHubPage(ui) { page = "home" }
                "games" -> GamesPage(ui) { page = "settings" }
                "market" -> MarketPage(ui) { page = "home" }
                "phone" -> PhoneEditPage(ui) { page = "settings" }
                else -> HomeLayout(ui, theme)
            }
            }
            sheet?.let { app ->
                AppSheet(
                    app, store, { sheet = null },
                    { sheet = null; open(app) },
                    { sheet = null; renaming = app },
                    { appInfo(ctx, app.pkg); sheet = null },
                    { uninstall(ctx, app.pkg); sheet = null },
                    { sheet = null; IconOv.pick?.invoke(app.pkg) },
                    if (IconOv.map.containsKey(app.pkg)) ({ IconOv.clear(ctx, profId, app.pkg); sheet = null }) else null,
                    { sheet = null; folderFor = app }
                )
            }
            folderFor?.let { a -> FolderDialog(a, store) { folderFor = null } }
            if (quick) QuickSettingsDialog(ui) { quick = false }
            if (rssEdit) TextEditDialog("Özel RSS adresi", "Yalnızca https:// adresleri kabul edilir. Boş bırakırsan hazır kaynaklar kullanılır.", cfg.customRss.value, { v ->
                if (v.isEmpty() || v.startsWith("https://")) { cfg.saveRss(v); if (v.isNotEmpty()) cfg.setInt("newsSrc", cfg.newsSrc, NewsSources.size) else cfg.setInt("newsSrc", cfg.newsSrc, 0) }
                else Toast.makeText(ctx, "Adres https:// ile başlamalı", Toast.LENGTH_LONG).show()
            }) { rssEdit = false }
            if (kidsLock) androidx.compose.ui.window.Dialog(onDismissRequest = { kidsLock = false }) {
                androidx.compose.foundation.layout.Column(
                    Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp)).background(androidx.compose.ui.graphics.Color(0xF2101828)).padding(24.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)
                ) {
                    androidx.compose.material3.Text("Bugünkü süre doldu", color = Ink.text, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    androidx.compose.material3.Text("Bugün " + Kids.used + " dk kullanıldı (sınır " + (Kids.limit + Kids.extra) + " dk). Yeni uygulama açmak için ebeveyn PIN'i gerekir.", color = Ink.muted, fontSize = 12.sp)
                    GlassButton("PIN ile 30 dk ekle", Icons.Rounded.Check) {
                        pinReq = PinReq("Ebeveyn PIN'i") { pin -> prof.verify(pin) ?: run { Kids.addExtra(ctx, 30); kidsLock = false; null } }
                    }
                    GlassButton("Kapat", Icons.Rounded.Close) { kidsLock = false }
                }
            }
            if (noteEdit) NoteDialog(cfg.note.value, { cfg.saveNote(it) }) { noteEdit = false }
            renaming?.let { app ->
                RenameDialog(app, store, rawApps.firstOrNull { it.pkg == app.pkg }?.label ?: app.label) { renaming = null }
            }
            if (Idle.saverOn) ScreenSaver()
            if (cfg.keyHints.value && booting.not()) androidx.compose.material3.Text(
                keyHintFor(page), color = androidx.compose.ui.graphics.Color(0xCCFFFFFF), fontSize = 10.sp,
                modifier = Modifier.align(androidx.compose.ui.Alignment.BottomEnd).padding(14.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                    .background(androidx.compose.ui.graphics.Color(0x88000000)).padding(horizontal = 10.dp, vertical = 4.dp))
            val dimHour = rememberNow(60_000).let { java.util.Calendar.getInstance().apply { timeInMillis = it }.get(java.util.Calendar.HOUR_OF_DAY) }
            val keepOnNow = cfg.keepOn.value
            val keepWin = (androidx.compose.ui.platform.LocalContext.current as? android.app.Activity)?.window
            SideEffect {
                if (keepOnNow) keepWin?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else keepWin?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            val landNow = cfg.landLock.value
            val landAct = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity
            SideEffect {
                landAct?.requestedOrientation =
                    if (landNow) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
            val dim = dimAlpha(cfg.dimLvl.intValue, cfg.autoNight.value, dimHour)
            if (dim > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
            whatsNew?.let { n -> WhatsNewDialog(baseVersion(), n) { whatsNew = null } }
            pinReq?.let { r -> PinDialog(r) { if (pinReq === r) pinReq = null } }
        }
    }
}

/** Kumanda tuş ipuçları (Ayarlar → Görünüm → Tuş ipuçları). */
fun keyHintFor(page: String): String = when (page) {
    "home" -> "OK: aç • OK'a uzun bas: seçenekler • Menü: kontrol merkezi • CH±: ana ekran stili"
    "iptv" -> "OK: oynat • Uzun bas: favori • Geri: önceki ekran"
    "market" -> "OK: ayrıntı ve kur • Geri: ana ekran"
    else -> "OK: seç • Geri: önceki ekran • Menü: kontrol merkezi"
}
