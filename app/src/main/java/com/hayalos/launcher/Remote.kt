package com.hayalos.launcher

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

private const val PORT = 8765

private const val PAGE = """<!doctype html><html lang="tr"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>HayalOS</title>
<style>body{font-family:sans-serif;background:#10131a;color:#eee;margin:0;padding:16px}h2{margin:0 0 12px}button,input,textarea{font-size:16px;border-radius:12px;border:1px solid #445;background:#1c2230;color:#eee;padding:10px;margin:4px}
button.on{background:#2d6cdf}.row{display:flex;flex-wrap:wrap}textarea{width:90%;height:80px}</style>
<h2>HayalOS uzaktan düzenleme</h2>
<div>TV ekranındaki 6 haneli kodu gir:</div>
<input id="c" inputmode="numeric" maxlength="6"><button onclick="load()">Bağlan</button>
<div id="app"></div>
<script>
var C="";
function api(a,p){var q=new URLSearchParams(Object.assign({c:C,a:a},p||{}));return fetch("/api?"+q).then(function(r){if(!r.ok)throw new Error(r.status);return r.json();});}
function el(t,txt,cls,fn){var e=document.createElement(t);if(txt)e.textContent=txt;if(cls)e.className=cls;if(fn)e.onclick=fn;return e;}
function load(){C=document.getElementById("c").value;api("state").then(render).catch(function(){document.getElementById("app").textContent="Kod yanlış veya TV sayfası kapalı";});}
function render(s){var a=document.getElementById("app");a.textContent="";
a.appendChild(el("h3","Tema"));var r1=el("div",null,"row");
s.themes.forEach(function(t,i){r1.appendChild(el("button",t,i===s.theme?"on":"",function(){api("theme",{v:i}).then(render);}));});a.appendChild(r1);
a.appendChild(el("h3","Widget'lar"));var r2=el("div",null,"row");
s.widgets.forEach(function(w){r2.appendChild(el("button",w.t,w.on?"on":"",function(){api("toggle",{k:w.k}).then(render);}));});a.appendChild(r2);
a.appendChild(el("h3","Fotoğraf çerçevesi"));var f=document.createElement("input");f.type="file";f.accept="image/*";f.multiple=true;a.appendChild(f);var st=el("div","");a.appendChild(st);
a.appendChild(el("button","Fotoğrafları TV'ye gönder","",function(){var fs=Array.prototype.slice.call(f.files);if(!fs.length){st.textContent="Önce fotoğraf seç";return;}var i=0,ok=0;
function next(){if(i>=fs.length){st.textContent=ok+" fotoğraf eklendi";return;}st.textContent="Gönderiliyor "+(i+1)+"/"+fs.length;
var img=new Image();img.onload=function(){var m=1600,w=img.width,h=img.height,k=Math.min(1,m/Math.max(w,h));var cv=document.createElement("canvas");cv.width=Math.round(w*k);cv.height=Math.round(h*k);cv.getContext("2d").drawImage(img,0,0,cv.width,cv.height);
cv.toBlob(function(b){fetch("/upload?c="+C,{method:"POST",body:b}).then(function(r){if(r.ok)ok++;}).catch(function(){}).then(function(){i++;next();});},"image/jpeg",0.85);};
img.onerror=function(){i++;next();};img.src=URL.createObjectURL(fs[i]);}next();}));
a.appendChild(el("h3","Canlı TV (IPTV)"));var iu=document.createElement("input");iu.placeholder="M3U / M3U8 adresi (http veya https)";iu.style.width="90%";a.appendChild(iu);var ie=document.createElement("input");ie.placeholder="Rehber XMLTV adresi (isteğe bağlı)";ie.style.width="90%";a.appendChild(ie);
a.appendChild(el("button","Listeyi TV'ye gönder","",function(){if(!/^https?:\/\//i.test(iu.value)){alert("Adres http:// veya https:// ile başlamalı");return;}api("iptv",{u:iu.value,e:ie.value}).then(function(){alert("Gönderildi. TV'de Canlı TV sayfasını aç.");});}));
a.appendChild(el("h3","Not"));var n=document.createElement("textarea");n.value=s.note;a.appendChild(n);
a.appendChild(el("button","Notu kaydet","",function(){api("note",{v:n.value}).then(render);}));}
</script></html>"""

/** Yalnızca "Telefonla düzenle" sayfası açıkken çalışır; 6 haneli kod ister, yalnızca yerel ağdan bağlantı kabul eder. */
class PhoneServer(private val code: String, private val onUpload: (ByteArray) -> Int = { -1 }, private val onApi: (String, Map<String, String>) -> String) {
    @Volatile private var running = false
    private var ss: ServerSocket? = null
    @Volatile private var fails = 0

    fun start() {
        running = true
        thread(isDaemon = true) {
            try {
                ss = ServerSocket(PORT)
                while (running) { val s = ss!!.accept(); try { serve(s) } catch (_: Exception) {} finally { try { s.close() } catch (_: Exception) {} } }
            } catch (_: Exception) {}
        }
    }

    fun stop() { running = false; try { ss?.close() } catch (_: Exception) {} }

    private fun serve(s: Socket) {
        s.soTimeout = 3000
        val a = s.inetAddress
        if (!(a.isSiteLocalAddress || a.isLoopbackAddress || a.isLinkLocalAddress)) return
        val ins = java.io.BufferedInputStream(s.getInputStream())
        fun readLine(): String? {
            val sb = java.io.ByteArrayOutputStream()
            while (sb.size() < 8192) { val b = ins.read(); if (b < 0) return if (sb.size() == 0) null else sb.toString("UTF-8"); if (b == 10) break; if (b != 13) sb.write(b) }
            return sb.toString("UTF-8")
        }
        val line = readLine() ?: return
        var contentLength = 0
        while (true) { val h = readLine() ?: break; if (h.isEmpty()) break; if (h.startsWith("content-length:", true)) contentLength = h.substringAfter(":").trim().toIntOrNull() ?: 0 }
        val parts = line.split(" ")
        if (parts.size < 2) return
        val target = parts[1]
        val path = target.substringBefore("?")
        val q = target.substringAfter("?", "").split("&").filter { it.contains("=") }
            .associate { URLDecoder.decode(it.substringBefore("="), "UTF-8") to URLDecoder.decode(it.substringAfter("="), "UTF-8") }
        val out = s.getOutputStream()
        fun send(status: String, type: String, body: String) {
            val b = body.toByteArray(Charsets.UTF_8)
            out.write(("HTTP/1.1 $status\r\nContent-Type: $type; charset=utf-8\r\nContent-Length: ${b.size}\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n").toByteArray())
            out.write(b); out.flush()
        }
        when {
            path == "/" -> send("200 OK", "text/html", PAGE)
            path == "/upload" -> when {
                fails >= 5 -> send("429 Too Many Requests", "text/plain", "Çok fazla yanlış kod")
                q["c"] != code -> { fails++; send("403 Forbidden", "text/plain", "Kod yanlış") }
                contentLength <= 0 || contentLength > 10 * 1024 * 1024 -> send("413 Payload Too Large", "text/plain", "En çok 10 MB")
                else -> {
                    s.soTimeout = 20000
                    val buf = ByteArray(contentLength); var got = 0
                    while (got < contentLength) { val n = ins.read(buf, got, contentLength - got); if (n < 0) break; got += n }
                    if (got < contentLength) send("400 Bad Request", "text/plain", "Eksik veri")
                    else { val n = onUpload(buf); if (n >= 0) send("200 OK", "application/json", "{\"count\":$n}") else send("422 Unprocessable Entity", "text/plain", "Fotoğraf eklenemedi (çerçeve dolu veya dosya geçersiz)") }
                }
            }
            path == "/api" -> when {
                fails >= 5 -> send("429 Too Many Requests", "text/plain", "Çok fazla yanlış kod")
                q["c"] != code -> { fails++; send("403 Forbidden", "text/plain", "Kod yanlış") }
                else -> send("200 OK", "application/json", onApi(q["a"] ?: "", q))
            }
            else -> send("404 Not Found", "text/plain", "yok")
        }
    }
}

private fun esc(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "").replace("\t", " ") + "\""

private fun <T> onMain(f: () -> T): T? {
    if (Looper.myLooper() == Looper.getMainLooper()) return f()
    val l = CountDownLatch(1); var r: T? = null
    Handler(Looper.getMainLooper()).post { try { r = f() } finally { l.countDown() } }
    l.await(2, TimeUnit.SECONDS)
    return r
}

internal fun localIp(): String = try {
    NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp && !it.isLoopback }.flatMap { it.inetAddresses.toList() }
        .filterIsInstance<Inet4Address>().firstOrNull { it.isSiteLocalAddress }?.hostAddress ?: "bulunamadı"
} catch (_: Exception) { "bulunamadı" }

@Composable
fun PhoneEditPage(ui: UiCtx, onBack: () -> Unit) {
    val c = ui.cfg
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val code = remember { (100000 + java.security.SecureRandom().nextInt(900000)).toString() }
    val ip = remember { localIp() }
    DisposableEffect(Unit) {
        val widgets = listOf("wClock" to "Saat", "wWeather" to "Hava", "wPrayer" to "Namaz", "wSystem" to "Sistem", "wQuick" to "Hızlı durum", "wMedia" to "Medya",
            "wFrame" to "Çerçeve", "wContinue" to "Devam et", "wNews" to "Haber", "wFx" to "Döviz", "wSports" to "Maçlar", "wNote" to "Not", "wFav" to "Favoriler", "wRecent" to "Son kullanılan", "wDock" to "Dock")
        val state = mapOf("wClock" to c.wClock, "wWeather" to c.wWeather, "wPrayer" to c.wPrayer, "wSystem" to c.wSystem, "wQuick" to c.wQuick, "wMedia" to c.wMedia,
            "wFrame" to c.wFrame, "wContinue" to c.wContinue, "wNews" to c.wNews, "wFx" to c.wFx, "wSports" to c.wSports, "wNote" to c.wNote, "wFav" to c.wFav, "wRecent" to c.wRecent, "wDock" to c.wDock)
        val server = PhoneServer(code, { bytes -> if (Frame.addBytes(ctx, bytes)) Frame.count(ctx) else -1 }) { action, q ->
            onMain {
                when (action) {
                    "theme" -> q["v"]?.toIntOrNull()?.let { if (it in Themes.indices) c.setInt("theme", c.theme, it) }
                    "toggle" -> state[q["k"]]?.let { s -> c.flip(q["k"]!!, s) }
                    "note" -> q["v"]?.let { c.saveNote(it.take(500)) }
                    "iptv" -> {
                        val u = (q["u"] ?: "").trim(); val e = (q["e"] ?: "").trim()
                        if ((u.startsWith("http://", true) || u.startsWith("https://", true)) && (e.isEmpty() || e.startsWith("http://", true) || e.startsWith("https://", true))) {
                            Iptv.init(ctx); Iptv.setSource(ctx, u, e)
                            kotlin.concurrent.thread { kotlinx.coroutines.runBlocking { Iptv.load(ctx, true) } }
                        }
                    }
                }
                "{\"theme\":" + c.theme.intValue + ",\"themes\":[" + Themes.joinToString(",") { esc(it.title) } + "],\"widgets\":[" +
                    widgets.joinToString(",") { (k, t) -> "{\"k\":" + esc(k) + ",\"t\":" + esc(t) + ",\"on\":" + (state[k]?.value == true) + "}" } + "],\"note\":" + esc(c.note.value) + "}"
            } ?: "{}"
        }
        server.start()
        onDispose { server.stop() }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Telefonla düzenle", "Telefon ve TV aynı Wi-Fi ağında olmalı • bu sayfa açıkken çalışır", onBack)
        Text("1. Telefonun tarayıcısında şu adresi aç:", color = Ink.muted, fontSize = 13.sp)
        Text("http://$ip:$PORT", color = Ink.text, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text("2. Açılan sayfaya şu kodu gir:", color = Ink.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 14.dp))
        Text(code, color = LocalTheme.current.hues.a, fontSize = 44.sp, fontWeight = FontWeight.Bold)
        Text("Telefondan tema, widget açma/kapama, not düzenleme ve fotoğraf çerçevesine fotoğraf gönderme yapılabilir. Yalnızca yerel ağdan bağlanılır; 5 yanlış kodda erişim kapanır. Sayfadan çıkınca sunucu durur.", color = Ink.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 14.dp))
    }
}
