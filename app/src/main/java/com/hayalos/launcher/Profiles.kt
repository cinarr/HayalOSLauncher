package com.hayalos.launcher

import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import java.security.MessageDigest

/** Profil kimlikleri. Ana profil mevcut kayıt dosyasını ("hayalos_v2") kullanır; böylece eski ayarlar korunur. */
object ProfileIds {
    const val MAIN = "main"; const val CHILD = "child"; const val GUEST = "guest"
    val all = listOf(MAIN, CHILD, GUEST)
    fun title(id: String) = when (id) { CHILD -> "Çocuk"; GUEST -> "Misafir"; else -> "Ana" }
    fun prefsName(id: String) = if (id == MAIN) "hayalos_v2" else "hayalos_p_$id"
}

/** Profil seçimi ve PIN. PIN düz metin tutulmaz; SHA-256 özeti saklanır. */
class Profiles(private val ctx: Context) {
    private val g = ctx.getSharedPreferences("hayalos_global", Context.MODE_PRIVATE)
    val current = mutableStateOf(g.getString("profile", ProfileIds.MAIN) ?: ProfileIds.MAIN)
    var pinHash by mutableStateOf(g.getString("pinHash", "") ?: "")
        private set
    val hasPin: Boolean get() = pinHash.isNotEmpty()
    private var fails = 0
    private var lockUntil = 0L

    private fun hash(pin: String): String =
        MessageDigest.getInstance("SHA-256").digest(("hayalos-pin:$pin").toByteArray()).joinToString("") { "%02x".format(it) }

    fun setPin(pin: String) { pinHash = hash(pin); g.edit().putString("pinHash", pinHash).apply() }
    fun clearPin() { pinHash = ""; g.edit().remove("pinHash").apply() }

    /** Doğruysa null, değilse kullanıcıya gösterilecek hata. 5 yanlış denemeden sonra 30 sn kilitler. */
    fun verify(pin: String): String? {
        val now = SystemClock.elapsedRealtime()
        if (now < lockUntil) return "Çok fazla deneme. " + ((lockUntil - now) / 1000 + 1) + " sn bekle"
        if (hasPin && hash(pin) == pinHash) { fails = 0; return null }
        fails++
        if (fails >= 5) { fails = 0; lockUntil = now + 30_000; return "Çok fazla deneme. 30 sn bekle" }
        return "Yanlış PIN ($fails/5)"
    }

    /** Misafir profili çıkışta ve girişte sıfırlanır. */
    fun switchTo(id: String) {
        if (current.value == ProfileIds.GUEST || id == ProfileIds.GUEST)
            ctx.getSharedPreferences(ProfileIds.prefsName(ProfileIds.GUEST), Context.MODE_PRIVATE).edit().clear().commit()
        current.value = id
        g.edit().putString("profile", id).apply()
    }
}

class PinReq(val title: String, val onPin: (String) -> String?)

@Composable
fun PinDialog(req: PinReq, onDismiss: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(80); try { fr.requestFocus() } catch (_: Exception) {} }
    val h = LocalTheme.current.hues
    fun add(d: String) {
        if (pin.length >= 4) return
        pin += d
        if (pin.length == 4) {
            val e = req.onPin(pin)
            if (e == null) onDismiss() else { err = e; pin = "" }
        }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.width(300.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xF2101828)).padding(18.dp)
                .onPreviewKeyEvent { e ->
                    if (e.type == KeyEventType.KeyDown) {
                        val kc = e.nativeKeyEvent.keyCode
                        if (kc in 7..16) { add((kc - 7).toString()); true } else false
                    } else false
                },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(req.title, color = Ink.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(4) { i -> Box(Modifier.size(14.dp).clip(CircleShape).background(if (i < pin.length) h.a else Ink.glassHi)) }
            }
            Text(if (err.isEmpty()) "4 haneli PIN gir (kumandada rakam tuşları da çalışır)" else err, color = if (err.isEmpty()) Ink.muted else Color(0xFFFF7B7B), fontSize = 10.sp)
            Spacer(Modifier.height(2.dp))
            val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "Sil", "0", "İptal")
            keys.chunked(3).forEachIndexed { r, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEachIndexed { c, k ->
                        val m = if (r == 0 && c == 0) Modifier.focusRequester(fr) else Modifier
                        FocusBox(m.width(76.dp).height(42.dp), RoundedCornerShape(12.dp), onClick = {
                            when (k) { "Sil" -> pin = pin.dropLast(1); "İptal" -> onDismiss(); else -> add(k) }
                        }) { f ->
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(k, color = if (f) Ink.text else Ink.muted, fontSize = if (k.length == 1) 17.sp else 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
