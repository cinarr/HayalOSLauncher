package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Çökme kaydı: uygulama beklenmedik biçimde kapanırsa hata dökümü yalnızca bu cihazda saklanır; paylaşmak kullanıcıya kalır. */
object Crash {
    private fun file(ctx: Context) = File(ctx.filesDir, "last_crash.txt")

    fun install(ctx: Context) {
        val app = ctx.applicationContext
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try { file(app).writeText(format(Date(), BuildConfig.VERSION_NAME, android.os.Build.MODEL, android.os.Build.VERSION.RELEASE, t.name, e)) } catch (_: Throwable) {}
            prev?.uncaughtException(t, e)
        }
    }

    fun last(ctx: Context): String? = try { file(ctx).takeIf { it.exists() }?.readText() } catch (_: Exception) { null }
    fun clear(ctx: Context) { file(ctx).delete() }
}

/** Çökme metni: sürüm/cihaz başlığı + yığın izi (en çok 6000 karakter). */
fun format(at: Date, ver: String, model: String, android: String, thread: String, e: Throwable): String {
    val head = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(at) + "\nHayalOS " + ver + " • " + model + " • Android " + android + " • iş parçacığı: " + thread + "\n\n"
    return (head + android.util.Log.getStackTraceString(e)).take(6000)
}

@Composable
fun CrashPage(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf(Crash.last(ctx)) }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PageHeader("Son hata kaydı", if (text == null) "Kayıtlı çökme yok" else "Yalnızca bu cihazda saklanır", onBack)
        val t = text
        if (t == null) Text("HayalOS beklenmedik biçimde kapanırsa hata dökümü burada görünür. Hata bildirmek istersen buradan paylaşabilirsin.", color = Ink.muted, fontSize = 12.sp)
        else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Paylaş", Icons.Rounded.Share) {
                    try { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t).putExtra(Intent.EXTRA_SUBJECT, "HayalOS hata kaydı"), "Hata kaydını paylaş").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    catch (_: Exception) { Toast.makeText(ctx, "Paylaşım uygulaması yok", Toast.LENGTH_SHORT).show() }
                }
                GlassButton("Temizle", Icons.Rounded.Delete) { Crash.clear(ctx); text = null }
            }
            Text(t, color = Ink.text, fontSize = 10.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x33000000)).padding(10.dp).verticalScroll(rememberScrollState()))
        }
    }
}
