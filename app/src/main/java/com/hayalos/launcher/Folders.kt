package com.hayalos.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Uygulamayı kendi klasörlerine ekle/çıkar; yeni klasör oluştur. Klasörler Uygulama merkezinde sekme olarak görünür. */
@Composable
fun FolderDialog(app: TvApp, store: Store, onDismiss: () -> Unit) {
    var creating by remember { mutableStateOf(false) }
    if (creating) { TextEditDialog("Yeni klasör", "Klasör adı (en çok 24 karakter)", "", { v -> store.addFolder(v); store.toggleInFolder(cleanFolderName(v), app.pkg); creating = false }, { creating = false }); return }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.width(330.dp).heightIn(max = 440.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xF2101828)).padding(18.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(app.label + " • klasörler", color = Ink.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            if (store.folders.isEmpty()) Text("Henüz klasör yok.", color = Ink.muted, fontSize = 11.sp)
            store.folders.forEach { (name, pkgs) ->
                GlassButton((if (app.pkg in pkgs) "✓ " else "") + name + " (" + pkgs.size + ")", Icons.Rounded.Folder, Modifier.fillMaxWidth()) { store.toggleInFolder(name, app.pkg) }
            }
            GlassButton("Yeni klasör", Icons.Rounded.Add, Modifier.fillMaxWidth()) { creating = true }
            GlassButton("Tamam", Icons.Rounded.Check, Modifier.fillMaxWidth(), onClick = onDismiss)
        }
    }
}

private fun Modifier.fillMaxWidth(): Modifier = this.then(androidx.compose.foundation.layout.fillMaxWidth().let { Modifier.then(it) })
