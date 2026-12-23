package pl.st1rex.blackbox.tracking.recording

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import pl.st1rex.blackbox.MainActivity
import pl.st1rex.blackbox.R

/** Uses the same explanation on the dashboard and in the shutdown notification. */
internal fun RecordingError.messageId(): Int = when (this) {
    RecordingError.NEEDS_SETUP -> R.string.recording_needs_setup
    RecordingError.START_FAILED -> R.string.recording_start_failed
    RecordingError.WRITE_FAILED -> R.string.recording_write_failed
    RecordingError.INTERRUPTED -> R.string.recording_interrupted
    RecordingError.LOW_STORAGE -> R.string.recording_low_storage
    RecordingError.LOW_BATTERY -> R.string.recording_low_battery
    RecordingError.OVERHEATED -> R.string.recording_overheated
}

internal class RecordingNotification(private val context: Context) {
    private val manager = checkNotNull(context.getSystemService(NotificationManager::class.java))
    private val channel = "gps_recording"
    private val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

    /** Creates the ongoing notification with a direct, immutable stop command. */
    fun ongoing(): Notification {
        manager.createNotificationChannel(
            NotificationChannel(channel, context.getString(R.string.recording), NotificationManager.IMPORTANCE_LOW),
        )
        manager.cancel(ERROR_ID)
        val stop = Intent(context, RecordingService::class.java).setAction(RecordingService.STOP)
        return builder(R.string.recording_background)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(0, context.getString(R.string.stop_recording), PendingIntent.getService(context, 0, stop, flags))
            .build()
    }

    /** Leaves the reason for an unexpected stop visible after the service exits. */
    fun reportFailure(error: RecordingError) {
        if (!manager.areNotificationsEnabled()) return
        try {
            manager.notify(ERROR_ID, builder(error.messageId()).setAutoCancel(true).build())
        } catch (_: SecurityException) {
            // Permission may change during shutdown. The dashboard also reports the failure.
        }
    }

    /** Opens the existing task without putting coordinates in notifications. */
    private fun builder(message: Int): NotificationCompat.Builder {
        val open = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_recording)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(context.getString(message))
            .setContentIntent(PendingIntent.getActivity(context, 0, open, flags))
            .setOnlyAlertOnce(true)
    }

    companion object {
        const val ACTIVE_ID = 1
        private const val ERROR_ID = 2
    }
}
