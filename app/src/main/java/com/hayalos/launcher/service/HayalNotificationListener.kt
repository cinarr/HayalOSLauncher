package com.hayalos.launcher.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.concurrent.CopyOnWriteArrayList

/** Optional notification bridge. The user must explicitly grant notification access in Android settings. */
class HayalNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val extras = notification.extras
        val title = extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = extras.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && body.isBlank()) return
        items.removeAll { it.key == sbn.key }
        items.add(0, Notice(sbn.key, title, body, sbn.packageName))
        while (items.size > 40) items.removeAt(items.lastIndex)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn?.let { item -> items.removeAll { it.key == item.key } }
    }

    companion object {
        data class Notice(val key: String, val title: String, val body: String, val packageName: String)
        val items = CopyOnWriteArrayList<Notice>()
    }
}
