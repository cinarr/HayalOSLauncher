package com.hayalos.launcher

import android.content.Context
import android.content.SharedPreferences
import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Kumanda eşleştirici. Yalnızca HayalOS ön plandayken gelen tuşları yakalar; Android başka bir
 * uygulamadayken veya sistem tuşları (Ana ekran, Geri, yön tuşları, OK) için üçüncü taraf launcher'a izin vermez.
 */
object Remap {
    private var p: SharedPreferences? = null
    val map = mutableStateMapOf<Int, String>()
    var handler: ((String) -> Unit)? = null
    var learning: ((Int) -> Unit)? = null

    private val blocked = setOf(
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_BACK,
        KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_POWER
    )

    fun assignable(code: Int) = code !in blocked

    fun init(ctx: Context) {
        if (p != null) return
        val sp = ctx.getSharedPreferences("hayalos_global", Context.MODE_PRIVATE)
        p = sp
        sp.all.forEach { (k, v) ->
            if (k.startsWith("map.") && v is String) {
                val code = k.substring(4).toIntOrNull() ?: return@forEach
                map[code] = v
            }
        }
    }

    fun set(code: Int, action: String) { map[code] = action; p?.edit()?.putString("map.$code", action)?.apply() }
    fun clear(code: Int) { map.remove(code); p?.edit()?.remove("map.$code")?.apply() }

    /** Activity.dispatchKeyEvent'ten çağrılır. true dönerse tuş tüketilmiştir. */
    fun dispatch(ev: KeyEvent): Boolean {
        if (ev.keyCode in blocked) return false
        val l = learning
        if (l != null) { if (ev.action == KeyEvent.ACTION_DOWN && ev.repeatCount == 0) l(ev.keyCode); return true }
        val a = map[ev.keyCode] ?: return false
        val h = handler ?: return false
        if (ev.action == KeyEvent.ACTION_DOWN && ev.repeatCount == 0) h(a)
        return true
    }

    fun keyName(code: Int) = KeyEvent.keyCodeToString(code).removePrefix("KEYCODE_")
}

val RemapActions = listOf(
    "go:home" to "Ana ekran", "go:apps" to "Tüm uygulamalar", "go:search" to "Ara", "go:settings" to "Ayarlar",
    "go:control" to "Kontrol merkezi", "go:notif" to "Bildirimler", "go:widgets" to "Widget Studio", "go:orbit" to "Orbit",
    "go:fav" to "Favori uygulamalar", "quick" to "Hızlı ayarlar"
)

fun remapLabel(a: String, apps: List<TvApp>): String = when {
    a.startsWith("app:") -> "Uygulama: " + (apps.firstOrNull { it.pkg == a.substring(4) }?.label ?: a.substring(4))
    else -> RemapActions.firstOrNull { it.first == a }?.second ?: a
}

@Composable
fun RemapPage(ui: UiCtx, onBack: () -> Unit) {
    var stage by remember { mutableIntStateOf(0) } // 0 liste, 1 dinle, 2 eylem seç, 3 uygulama seç
    var code by remember { mutableIntStateOf(0) }
    DisposableEffect(stage) {
        Remap.learning = if (stage == 1) { k -> code = k; stage = 2 } else null
        onDispose { Remap.learning = null }
    }
    val rows: List<SRow> = when (stage) {
        0 -> listOf(
            SRow("Yeni tuş ata", "Kumandada bir tuşa basarak öğret (renkli tuşlar, medya, rakam, rehber…)", "Başla") { stage = 1 },
            SRow("Tuş test ekranı", "Tuşun kodunu önceden görmek için", "Aç") { ui.go("keytest") }
        ) + Remap.map.entries.sortedBy { it.key }.map { (k, v) ->
            SRow(Remap.keyName(k), remapLabel(v, ui.apps), "Sil") { Remap.clear(k) }
        }
        1 -> listOf(SRow("Dinleniyor…", "Kumandada atamak istediğin tuşa bas. Yön, OK, Geri ve Ana ekran tuşları atanamaz.", "İptal") { stage = 0 })
        2 -> listOf(SRow("Seçilen tuş: " + Remap.keyName(code), "Aşağıdan bu tuşun yapacağı işi seç", "Geri") { stage = 0 }) +
            RemapActions.map { (a, t) -> SRow(t, "Bu tuşa basınca açılır", "Ata") { Remap.set(code, a); stage = 0 } } +
            SRow("Bir uygulama aç…", "Seçtiğin uygulamayı doğrudan başlatır", "Seç") { stage = 3 }
        else -> listOf(SRow("Uygulama seç", Remap.keyName(code) + " tuşu için", "Geri") { stage = 2 }) +
            ui.apps.map { a -> SRow(a.label, a.pkg, "Ata") { Remap.set(code, "app:" + a.pkg); stage = 0 } }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Kumanda eşleştirici", "Yalnızca HayalOS öndeyken çalışır", onBack)
        SettingsList(rows, Modifier.weight(1f))
    }
}
