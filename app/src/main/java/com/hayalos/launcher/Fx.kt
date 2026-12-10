package com.hayalos.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.net.HttpURLConnection
import java.net.URL

/** Döviz kuru (TRY karşılığı): USD ve EUR. */
data class FxRates(val usd: Double, val eur: Double, val at: Long)

/** open.er-api.com yanıtından (USD tabanlı) USD/TRY ve EUR/TRY hesaplar; eksik ya da geçersizse null. */
fun parseFx(json: String, now: Long): FxRates? {
    fun rate(code: String): Double? = Regex("\"" + code + "\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)").find(json)?.groupValues?.get(1)?.toDoubleOrNull()
    val t = rate("TRY") ?: return null; val e = rate("EUR") ?: return null
    return if (t <= 0.0 || e <= 0.0) null else FxRates(t, t / e, now)
}

/** "42,10" biçimi (virgüllü, iki hane). */
fun fxText(v: Double): String = String.format(java.util.Locale("tr", "TR"), "%.2f", v)

/** Döviz kuru: yalnızca kullanıcı açarsa açık kaynaklı open.er-api.com'a bir GET isteği gider (kişisel veri gönderilmez). */
object Fx {
    var rates by mutableStateOf<FxRates?>(null)
    @Volatile private var busy = false
    fun refresh(now: Long) {
        val cur = rates
        if (busy || (cur != null && now - cur.at < 30 * 60_000L)) return
        busy = true
        Thread {
            try {
                val c = (URL("https://open.er-api.com/v6/latest/USD").openConnection() as HttpURLConnection).apply { connectTimeout = 6000; readTimeout = 8000 }
                val body = c.inputStream.use { it.readBytes().decodeToString() }
                parseFx(body, now)?.let { rates = it }
            } catch (_: Exception) {} finally { busy = false }
        }.start()
    }
}
