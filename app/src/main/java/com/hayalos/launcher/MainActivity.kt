package com.hayalos.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val homeSignal = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(6, 9, 17)
        window.navigationBarColor = android.graphics.Color.rgb(6, 9, 17)
        setContent { HayalApp(homeSignal.intValue) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) homeSignal.intValue++
    }
}

private fun sceneMatches(scene: Scene, app: TvApp, fav: Set<String>): Boolean = when (scene) {
    Scene.ALL -> true
    Scene.FAV -> app.pkg in fav
    Scene.VIDEO -> app.kind == Kind.VIDEO
    Scene.GAME -> app.kind == Kind.GAME
    Scene.MUSIC -> app.kind == Kind.MUSIC
    Scene.TOOLS -> app.kind == Kind.TOOLS
}

@Composable
fun HayalApp(homeSignal: Int) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("hayalos_v2", Context.MODE_PRIVATE) }
    val cfg = remember { Cfg(prefs) }
    val store = remember { Store(prefs) }

    var tick by remember { mutableIntStateOf(0) }
    val apps by produceState(initialValue = emptyList<TvApp>(), tick) {
        value = withContext(Dispatchers.Default) { loadApps(ctx) }
    }
    val stats by produceState(initialValue = Stats()) {
        while (true) {
            value = withContext(Dispatchers.Default) { readStats(ctx) }
            delay(6000)
        }
    }

    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) { tick++ }
        }
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ctx.registerReceiver(receiver, f)
        onDispose { try { ctx.unregisterReceiver(receiver) } catch (_: Exception) {} }
    }

    var page by remember { mutableStateOf("home") }
    var scene by remember { mutableStateOf(Scene.values().getOrElse(prefs.getInt("scene", 0)) { Scene.ALL }) }
    var turn by remember { mutableIntStateOf(0) }
    var booting by remember { mutableStateOf(cfg.boot.value) }
    var sheet by remember { mutableStateOf<TvApp?>(null) }

    LaunchedEffect(booting) { if (booting) { delay(1800); booting = false } }
    LaunchedEffect(homeSignal) { if (homeSignal > 0) { page = "home"; sheet = null } }
    BackHandler(enabled = true) {
        if (sheet != null) sheet = null else if (page != "home") page = "home"
    }

    val visibleApps = apps.filter { it.pkg !in store.hidden }
    val sorted = when (cfg.sort.intValue) {
        1 -> visibleApps.sortedWith(compareByDescending<TvApp> { store.counts[it.pkg] ?: 0 }.thenBy { it.label.lowercase(Locale("tr")) })
        2 -> visibleApps.sortedWith(compareByDescending<TvApp> { store.last[it.pkg] ?: 0L }.thenBy { it.label.lowercase(Locale("tr")) })
        else -> visibleApps.sortedBy { it.label.lowercase(Locale("tr")) }
    }
    val ordered = if (cfg.favFirst.value) sorted.sortedByDescending { it.pkg in store.favorites } else sorted
    val ring = ordered.filter { sceneMatches(scene, it, store.favorites) }

    val hues = if (cfg.sceneColors.value && scene.hues != null) scene.hues!! else Palettes[cfg.palette.intValue.coerceIn(0, Palettes.size - 1)]

    val open: (TvApp) -> Unit = { a ->
        if (launchPkg(ctx, a.pkg)) store.recordLaunch(a.pkg)
        else Toast.makeText(ctx, "Uygulama açılamadı", Toast.LENGTH_SHORT).show()
    }

    CompositionLocalProvider(LocalHues provides hues) {
        Box(Modifier.fillMaxSize()) {
            AuroraBackground(hues, cfg.bg.intValue, cfg.anim.value)
            if (booting) {
                BootScreen()
            } else when (page) {
                "apps" -> AppsPage(cfg, store, ordered, open, { sheet = it }, { page = "home" })
                "panel" -> PanelPage(store, ordered, stats, open, { page = "home" })
                "settings" -> SettingsPage(cfg, store, apps, { page = "home" })
                "search" -> SearchPage(visibleApps.sortedBy { it.label.lowercase(Locale("tr")) }, open, { sheet = it }, { page = "home" })
                "notif" -> NotifPage { page = "home" }
                else -> HomePage(
                    cfg, store, ring, scene,
                    { s -> scene = s; turn = 0; prefs.edit().putInt("scene", s.ordinal).apply() },
                    turn, { turn = it }, stats, open, { sheet = it }, { page = it },
                    { a -> appInfo(ctx, a.pkg) }, { a -> uninstall(ctx, a.pkg) }
                )
            }
            sheet?.let { app ->
                AppSheet(
                    app, app.pkg in store.favorites, { sheet = null },
                    { sheet = null; open(app) },
                    { store.toggleFav(app.pkg); sheet = null },
                    { store.toggleHidden(app.pkg); sheet = null },
                    { appInfo(ctx, app.pkg); sheet = null },
                    { uninstall(ctx, app.pkg); sheet = null }
                )
            }
        }
    }
}
