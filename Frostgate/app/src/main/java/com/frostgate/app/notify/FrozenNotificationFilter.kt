package com.frostgate.app.notify

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.frostgate.app.vpn.VpnState

/**
 * Optional. Push services (FCM) are owned by Google Play Services, not by the frozen app, so a
 * push can still arrive and be shown even though the app itself is offline. When the user grants
 * notification access, we drop those notifications while the app is frozen. Purely event-driven:
 * the system calls us only when a notification is posted.
 */
class FrozenNotificationFilter : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName in VpnState.frozenNow.value) cancelNotification(sbn.key)
    }
}
