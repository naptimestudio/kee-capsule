package io.github.capsuleentropy.keecapsule.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.capsuleentropy.keecapsule.R

/**
 * Clears the clipboard 15 seconds after a copy. A foreground service, so it keeps running when the
 * app is swiped away, and the app still counts as in the foreground: some phones, such as Xiaomi's,
 * refuse clipboard changes from apps in the background.
 */
class ClipboardClearService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val clearAndStop = Runnable {
        clearClipboard()
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        showNotification()
        // Copying again restarts the wait.
        handler.removeCallbacks(clearAndStop)
        handler.postDelayed(clearAndStop, CLEAR_DELAY_MS)
        return START_NOT_STICKY
    }

    // Swiping the app away means it is done with, so the clipboard is cleared at once.
    override fun onTaskRemoved(rootIntent: Intent?) {
        handler.removeCallbacks(clearAndStop)
        clearAndStop.run()
    }

    override fun onDestroy() {
        handler.removeCallbacks(clearAndStop)
        super.onDestroy()
    }

    private fun showNotification() {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.clipboard_clear_channel),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_content_copy)
            .setContentTitle(getString(R.string.clipboard_clear_pending))
            .setSilent(true)
            .build()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    private fun clearClipboard() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            clipboard.clearPrimaryClip()
        } else {
            clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
        }
    }

    companion object {
        private const val CLEAR_DELAY_MS = 15_000L
        private const val CHANNEL_ID = "clipboard_clear"
        private const val NOTIFICATION_ID = 1

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, ClipboardClearService::class.java))
        }
    }
}
