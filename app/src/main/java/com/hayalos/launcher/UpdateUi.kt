package com.hayalos.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val FIX_COLOR = Color(0xFFFFB454)

private fun sectionLook(title: String, accent: Color): Pair<ImageVector, Color> = when {
    title.contains("düzelt", true) -> Icons.Rounded.Build to FIX_COLOR
    title.contains("yenilik", true) -> Icons.Rounded.AutoAwesome to accent
    else -> Icons.Rounded.Info to Ink.muted
}

@Composable
private fun NoteSectionPanel(sec: NoteSection, modifier: Modifier = Modifier) {
    val (icon, col) = sectionLook(sec.title, LocalTheme.current.hues.a)
    Panel(modifier, onClick = {}) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = col, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(sec.title.uppercase(Locale("tr")), color = col, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        }
        Spacer(Modifier.height(4.dp))
        sec.items.forEach { Text("•  $it", color = Ink.text, fontSize = 12.sp, modifier = Modifier.padding(vertical = 2.dp)) }
    }
}

@Composable
private fun VersionCard(kicker: String, big: String, small: String, modifier: Modifier, highlight: Boolean = false) {
    val h = LocalTheme.current.hues
    Panel(modifier, kicker) {
        Text(big, color = if (highlight) h.a else Ink.text, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(small, color = Ink.muted, fontSize = 10.sp, maxLines = 2)
    }
}

@Composable
fun UpdateCenterPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val h = LocalTheme.current.hues
    var nonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(nonce) { Updates.check() }
    val r = Updates.latest
    val newer = Updates.hasNew()
    val changelog = remember { readChangelog(ctx) }
    val installedAt = remember {
        try { SimpleDateFormat("d MMM yyyy", Locale("tr")).format(Date(ctx.packageManager.getPackageInfo(ctx.packageName, 0).lastUpdateTime)) } catch (_: Exception) { "" }
    }
    val notes = remember(r, newer, changelog) { parseNotes(if (newer && r != null) r.body else versionSection(changelog, baseVersion())) }
    val busy = Installer.phase == Installer.Phase.DOWNLOADING || Installer.phase == Installer.Phase.INSTALLING
    val canInstall = newer && r != null && r.assetUrl.isNotBlank()

    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PageHeader("Güncelleme merkezi", "GitHub sürümleri • cinarr/HayalOSLauncher", onBack)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            VersionCard("ÖNCE • YÜKLÜ", BuildConfig.VERSION_NAME, "Yapı " + BuildConfig.VERSION_CODE + (if (installedAt.isNotBlank()) " • " + installedAt else ""), Modifier.weight(1f))
            Icon(Icons.Rounded.ArrowForward, null, tint = if (newer) h.a else Ink.muted, modifier = Modifier.size(26.dp))
            when {
                r != null && newer -> VersionCard("SONRA • YENİ SÜRÜM", r.tag, r.date + (if (r.assetSize > 0) " • " + "%.1f MB".format(r.assetSize / 1048576.0) else ""), Modifier.weight(1f), true)
                r != null -> VersionCard("SONRA", "Güncelsin", "En son sürüm: " + r.tag + " • " + r.date, Modifier.weight(1f))
                Updates.checking -> VersionCard("SONRA", "Denetleniyor…", "GitHub sürümlerine bakılıyor", Modifier.weight(1f))
                else -> VersionCard("SONRA", "Bilgi yok", Updates.error.ifBlank { "Sürüm bilgisi alınamadı" }, Modifier.weight(1f))
            }
        }
        if (busy || Installer.message.isNotBlank()) Column(Modifier.fillMaxWidth()) {
            if (Installer.phase == Installer.Phase.DOWNLOADING) {
                LinearProgressIndicator(progress = { Installer.progress }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)), color = h.a, trackColor = Color(0x33FFFFFF))
                Text("İndiriliyor… %" + (Installer.progress * 100).toInt(), color = Ink.text, fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp))
            }
            if (Installer.message.isNotBlank()) Text(Installer.message, color = if (Installer.phase == Installer.Phase.FAILED || Installer.phase == Installer.Phase.NEED_PERMISSION) FIX_COLOR else Ink.muted, fontSize = 11.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (canInstall && !busy) GlassButton(if (Installer.phase == Installer.Phase.FAILED || Installer.phase == Installer.Phase.NEED_PERMISSION) "Tekrar dene" else "Şimdi güncelle", Icons.Rounded.SystemUpdate) {
                scope.launch { Installer.downloadAndInstall(ctx, r!!) }
            }
            if (newer && r != null && r.assetUrl.isBlank()) GlassButton("Sürüm sayfasını aç", Icons.Rounded.OpenInNew) { openLink(ctx, r.url) }
            if (!busy) GlassButton("Yeniden denetle", Icons.Rounded.Refresh) { nonce++ }
            if (r != null && !busy) GlassButton("Sürüm sayfası", Icons.Rounded.OpenInNew) { openLink(ctx, r.url) }
            GlassButton("Otomatik denetim: " + (if (ui.cfg.autoUpdate.value) "Açık" else "Kapalı"), Icons.Rounded.Notifications) { ui.cfg.flip("autoUpdate", ui.cfg.autoUpdate) }
        }
        Text(if (newer && r != null) "YENİ SÜRÜMDE NELER VAR  •  " + r.tag else "BU SÜRÜMDE NELER VAR  •  " + BuildConfig.VERSION_NAME,
            color = Ink.muted, fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (notes.isEmpty()) item { Text("Bu sürüm için not yok.", color = Ink.muted, fontSize = 12.sp) }
            items(notes) { NoteSectionPanel(it, Modifier.fillMaxWidth()) }
            item { Text("Kurulum onayını Android sistemi sorar; HayalOS yalnızca bu deponun GitHub sürümlerinden indirir ve dosya özetini doğrular. Kişisel veri gönderilmez.", color = Ink.muted, fontSize = 9.sp) }
        }
    }
}

/** Güncellemeden sonraki ilk açılışta yenilik ve düzeltmeleri gösterir. */
@Composable
fun WhatsNewDialog(ver: String, notes: List<NoteSection>, onDismiss: () -> Unit) {
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(120); try { fr.requestFocus() } catch (_: Exception) {} }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.width(420.dp).heightIn(max = 420.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xF2101828)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("HayalOS " + ver + " kuruldu", color = Ink.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("Bu sürümle gelenler", color = Ink.muted, fontSize = 11.sp)
            Column(Modifier.weight(1f, false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                notes.forEach { NoteSectionPanel(it, Modifier.fillMaxWidth()) }
            }
            GlassButton("Tamam", Icons.Rounded.Check, Modifier.fillMaxWidth().focusRequester(fr), onClick = onDismiss)
        }
    }
}
