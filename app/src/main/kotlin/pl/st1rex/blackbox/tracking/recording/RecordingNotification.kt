package pl.st1rex.blackbox.tracking.recording

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import pl.st1rex.blackbox.MainActivity
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.resources.ResourceWarning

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

/** Names advisory alerts without suggesting the session has ended. */
internal fun ResourceWarning.messageId(): Int = when (this) {
    ResourceWarning.BATTERY -> R.string.warning_battery
    ResourceWarning.STORAGE -> R.string.warning_space
    ResourceWarning.BOTH -> R.string.warning_both
}

internal class RecordingNotification(private val context: Context, private val session: Uri) {
    private val manager = checkNotNull(context.getSystemService(NotificationManager::class.java))
    private val channel = "gps_recording"
    private val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

    /** Creates the foreground channel and clears only the previous session failure. */
    fun ongoing(): Notification {
        manager.createNotificationChannel(
            NotificationChannel(channel, context.getString(R.string.recording), NotificationManager.IMPORTANCE_LOW),
        )
        manager.cancel(ERROR_ID)
        return active(false, null)
    }

    /** Updates actions in place without restarting the service or opening an activity. */
    fun update(confirming: Boolean, warning: ResourceWarning?) {
        if (!manager.areNotificationsEnabled()) return
        try {
            manager.notify(ACTIVE_ID, active(confirming, warning))
        } catch (_: SecurityException) {
            // The dashboard still provides stop controls after permission revocation.
        }
    }

    /** Offers a second explicit action while keeping the notification tied to this session. */
    private fun active(confirming: Boolean, warning: ResourceWarning?): Notification {
        val message = if (confirming) R.string.stop_question else warning?.messageId() ?: R.string.recording_background
        val builder = builder(message)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
        if (confirming) {
            builder.addAction(0, context.getString(R.string.stop_cancel), command(RecordingService.CANCEL_STOP))
            builder.addAction(0, context.getString(R.string.stop_confirm), command(RecordingService.CONFIRM_STOP))
        } else {
            builder.addAction(0, context.getString(R.string.stop_recording), command(RecordingService.STOP))
        }
        return builder.build()
    }

    /** Separates pending intents across commands and successive recordings. */
    private fun command(action: String): PendingIntent {
        val intent = Intent(context, RecordingService::class.java).setAction(action).setData(session)
        return PendingIntent.getService(context, 0, intent, flags)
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
