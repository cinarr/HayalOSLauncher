package com.hayalos.launcher.service

import android.app.PendingIntent
import android.service.notification.NotificationListenerService
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import android.service.notification.StatusBarNotification
import java.util.concurrent.CopyOnWriteArrayList

/** İsteğe bağlı bildirim köprüsü. Kullanıcı Android ayarlarında açıkça erişim vermelidir. */
class HayalNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        instance = this
        try { activeNotifications?.forEach { add(it) } } catch (_: Exception) {}
    }

    override fun onListenerDisconnected() { instance = null }

    override fun onNotificationPosted(sbn: StatusBarNotification?) { sbn?.let { add(it) } }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn?.let { item -> items.removeAll { it.key == item.key }; rev++ }
    }

    private fun add(sbn: StatusBarNotification) {
        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = extras.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && body.isBlank()) return
        items.removeAll { it.key == sbn.key }
        items.add(0, Notice(sbn.key, title, body, sbn.packageName, sbn.postTime, sbn.notification?.contentIntent))
        while (items.size > 60) items.removeAt(items.lastIndex)
        rev++
    }

    companion object {
        data class Notice(val key: String, val title: String, val body: String, val packageName: String, val time: Long, val intent: PendingIntent? = null)
        val items = CopyOnWriteArrayList<Notice>()
        /** Her değişiklikte artar; arayüz bunu okuyarak yoklamadan yenilenir. */
        var rev by mutableIntStateOf(0)
        @Volatile var instance: HayalNotificationListener? = null

        /** Yalnızca launcher listesini ve sistem bildirimlerini temizler (izin varsa). */
        fun clearAll() {
            try { instance?.cancelAllNotifications() } catch (_: Exception) {}
            items.clear(); rev++
        }

        fun dismiss(key: String) {
            try { instance?.cancelNotification(key) } catch (_: Exception) {}
            items.removeAll { it.key == key }; rev++
        }
    }
}
