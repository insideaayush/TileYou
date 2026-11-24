package com.tileyou.launcher.live

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** Bridges notification access into media sessions and message previews. */
class TileListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        LiveCenter.attachListener(this)
    }

    override fun onListenerDisconnected() {
        LiveCenter.detachListener()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        LiveCenter.onNotificationsChanged()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        LiveCenter.onNotificationsChanged()
    }
}
