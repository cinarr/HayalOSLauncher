package com.hayalos.launcher

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Space = Color(0xFF080D19)
private val Panel = Color(0xFF111A2B)
private val Purple = Color(0xFF8B5CF6)
private val Ice = Color(0xFF46C8FF)
private val White = Color(0xFFF4F7FF)
private val Muted = Color(0xFF9AA8C2)

data class TvApp(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Space.toArgb()
        window.navigationBarColor = Space.toArgb()
        setContent {
            MaterialTheme {
                HayalHome(
                    apps = remember { loadApps() },
                    onLaunch = { packageName ->
                        packageManager.getLaunchIntentForPackage(packageName)?.let {
                            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            startActivity(it)
                        }
                    }
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun loadApps(): List<TvApp> {
        val pm = packageManager
        val intents = listOf(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        )
        val found = linkedMapOf<String, TvApp>()
        intents.forEach { intent ->
            pm.queryIntentActivities(intent, PackageManager.MATCH_ALL).forEach { info ->
                val pkg = info.activityInfo.packageName
                if (pkg != packageName && !found.containsKey(pkg)) {
                    found[pkg] = TvApp(
                        label = info.loadLabel(pm)?.toString() ?: pkg,
                        packageName = pkg,
                        icon = info.loadIcon(pm)
                    )
                }
            }
        }
        return found.values.sortedBy { it.label.lowercase(Locale.getDefault()) }
    }
}

@Composable
private fun HayalHome(apps: List<TvApp>, onLaunch: (String) -> Unit) {
    val context = LocalContext.current
    val time = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val date = remember { SimpleDateFormat("EEEE, d MMMM", Locale("tr", "TR")) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF080D19), Color(0xFF10152A), Color(0xFF090D18))
                )
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(start = 54.dp, end = 54.dp, top = 34.dp, bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(42.dp).background(
                        Brush.linearGradient(listOf(Ice, Purple)), RoundedCornerShape(13.dp)
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("H", color = White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.width(13.dp))
                Column {
                    Text("HAYALOS", color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Text("BEYOND THE SCREEN", color = Ice, fontSize = 8.sp, letterSpacing = 2.sp)
                }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Text(time.format(Date()), color = White, fontSize = 27.sp, fontWeight = FontWeight.Light)
                    Text(date.format(Date()).replaceFirstChar { it.uppercase() }, color = Muted, fontSize = 11.sp)
                }
                Spacer(Modifier.width(20.dp))
                Box(
                    Modifier.size(38.dp).border(1.dp, Color(0xFF34415C), CircleShape)
                        .background(Panel, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text("⚙", color = White, fontSize = 18.sp) }
            }

            Spacer(Modifier.height(28.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Column(modifier = Modifier.weight(1.35f)) {
                    Text("İYİ AKŞAMLAR", color = Ice, fontSize = 10.sp, letterSpacing = 2.5.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Ekranın ötesine\nhoş geldin.", color = White, fontSize = 34.sp, lineHeight = 39.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(9.dp))
                    Text("Eğlence dünyan tek bir yerde.", color = Muted, fontSize = 14.sp)
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickChip("UYGULAMALAR", "▦")
                        QuickChip("AYARLAR", "⚙")
                    }
                }
                Box(
                    modifier = Modifier.weight(1f).height(178.dp)
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF25204C), Color(0xFF142B46), Color(0xFF111A2B))),
                            RoundedCornerShape(22.dp)
                        )
                        .border(1.dp, Color(0x5546C8FF), RoundedCornerShape(22.dp))
                        .padding(22.dp)
                ) {
                    Column(Modifier.align(Alignment.CenterStart)) {
                        Text("HAYALOS EXPERIENCE", color = Ice, fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(9.dp))
                        Text("Her şey\nkontrolünde.", color = White, fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(7.dp))
                        Text("Yeni nesil TV deneyimi", color = Muted, fontSize = 11.sp)
                    }
                    Box(
                        Modifier.align(Alignment.CenterEnd).size(112.dp)
                            .border(2.dp, Ice.copy(alpha = .65f), CircleShape)
                            .padding(11.dp).border(2.dp, Purple.copy(alpha = .9f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("H", color = White, fontSize = 55.sp, fontWeight = FontWeight.ExtraLight)
                    }
                }
            }

            Spacer(Modifier.height(26.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("UYGULAMALARIN", color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Spacer(Modifier.width(10.dp))
                Text("${apps.size} uygulama", color = Muted, fontSize = 11.sp)
                Spacer(Modifier.weight(1f))
                Text("Kumandayla gezin  •  OK ile aç", color = Muted, fontSize = 10.sp)
            }
            Spacer(Modifier.height(13.dp))

            if (apps.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text("Henüz listelenecek uygulama bulunamadı.", color = Muted, fontSize = 16.sp)
                }
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(13.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        AppTile(app = app, onClick = { onLaunch(app.packageName) })
                    }
                }
                Spacer(Modifier.weight(1f))
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("HAYALOS LAUNCHER", color = Color(0xFF63718C), fontSize = 9.sp, letterSpacing = 1.5.sp)
                Spacer(Modifier.weight(1f))
                Text("ADAPTIVE GLASS  •  v0.1.0", color = Color(0xFF63718C), fontSize = 9.sp, letterSpacing = 1.sp)
            }
        }
    }
}

@Composable
private fun QuickChip(label: String, symbol: String) {
    Row(
        Modifier.background(Color(0xFF18243A), RoundedCornerShape(30.dp))
            .border(1.dp, Color(0xFF34415C), RoundedCornerShape(30.dp))
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(symbol, color = Ice, fontSize = 12.sp)
        Spacer(Modifier.width(7.dp))
        Text(label, color = White, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
    }
}

@Composable
private fun AppTile(app: TvApp, onClick: () -> Unit) {
    var focused = remember { androidx.compose.runtime.mutableStateOf(false) }
    val scale = animateFloatAsState(if (focused.value) 1.08f else 1f, label = "tileScale")
    Column(
        modifier = Modifier
            .width(112.dp)
            .scale(scale.value)
            .onFocusChanged { focused.value = it.isFocused }
            .background(
                if (focused.value) Color(0xFF202C47) else Color(0xCC141E31),
                RoundedCornerShape(17.dp)
            )
            .border(
                width = if (focused.value) 2.dp else 1.dp,
                color = if (focused.value) Ice else Color(0xFF2B3852),
                shape = RoundedCornerShape(17.dp)
            )
            .clickable(onClick = onClick)
            .focusable()
            .padding(horizontal = 10.dp, vertical = 13.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        DrawableIcon(app.icon, Modifier.size(48.dp))
        Spacer(Modifier.height(10.dp))
        Text(
            app.label,
            color = White,
            fontSize = 11.sp,
            fontWeight = if (focused.value) FontWeight.Bold else FontWeight.Medium,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            lineHeight = 13.sp
        )
    }
}

@Composable
private fun DrawableIcon(drawable: Drawable, modifier: Modifier = Modifier) {
    val bitmap = remember(drawable) {
        val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 96
        val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 96
        val bmp = Bitmap.createBitmap(width.coerceAtMost(192), height.coerceAtMost(192), Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        bmp.asImageBitmap()
    }
    Image(bitmap = bitmap, contentDescription = null, modifier = modifier, contentScale = ContentScale.Fit)
}
