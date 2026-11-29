package com.hayalos.launcher.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.concurrent.CopyOnWriteArrayList

data class HayalNotification(val key: String, val title: String, val body: String, val packageName: String, val postedAt: Long)

class HayalNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        val body = extras.getCharSequence("android.text")?.toString().orEmpty()
        if (title.isNotBlank() || body.isNotBlank()) {
            items.removeAll { it.key == sbn.key }
            items.add(0, HayalNotification(sbn.key, title, body, sbn.packageName, sbn.postTime))
            while (items.size > 60) items.removeAt(items.lastIndex)
        }
    }
    override fun onNotificationRemoved(sbn: StatusBarNotification) { items.removeAll { it.key == sbn.key } }
    companion object { val items = CopyOnWriteArrayList<HayalNotification>() }
}
