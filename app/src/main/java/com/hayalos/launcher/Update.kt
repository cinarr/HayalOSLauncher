package com.hayalos.launcher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Güncelleme durumu: GitHub'daki son sürüm ile yüklü sürümü karşılaştırır. APK'yı kendisi kurmaz. */
object Updates {
    var latest by mutableStateOf<Release?>(null)
    var checking by mutableStateOf(false)
    var error by mutableStateOf("")
    var lastCheck by mutableLongStateOf(0L)

    fun hasNew(): Boolean = latest?.let { isNewer(it.tag, BuildConfig.VERSION_NAME.substringBefore("-")) } ?: false

    suspend fun check() {
        if (checking) return
        checking = true
        val r = withContext(Dispatchers.IO) { fetchLatestRelease() }
        latest = r.first; error = r.second; lastCheck = System.currentTimeMillis()
        checking = false
    }

    /** Yeni sürüm için Android bildirimi (izin yoksa sessizce atlanır). Aynı sürüm için bir kez gönderilir. */
    fun notify(ctx: Context, r: Release) {
        try {
            if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) return
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel("updates", "Güncellemeler", NotificationManager.IMPORTANCE_DEFAULT))
            val open = PendingIntent.getActivity(ctx, 0, Intent(Intent.ACTION_VIEW, Uri.parse(r.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val n = Notification.Builder(ctx, "updates").setSmallIcon(ctx.applicationInfo.icon)
                .setContentTitle("HayalOS " + r.tag + " yayınlandı").setContentText("Sürüm sayfasını açmak için dokun")
                .setContentIntent(open).setAutoCancel(true).build()
            nm.notify(7001, n)
        } catch (_: Exception) {}
    }
}
