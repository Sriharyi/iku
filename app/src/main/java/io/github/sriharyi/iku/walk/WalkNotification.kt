package io.github.sriharyi.iku.walk

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import io.github.sriharyi.iku.MainActivity
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.ui.clockText
import io.github.sriharyi.iku.ui.label

/** The ongoing notification. If the walker refused notifications, the walk still runs without it. */
class WalkNotification(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        // Default importance, because many phones hide anything lower on the lock screen. Its sound and
        // vibration are off, so the only buzzes the walker feels are the signals.
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                context.getString(R.string.channel_walk),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.channel_walk_about)
                setSound(null, null)
                enableVibration(false)
            },
        )
        // An app cannot raise the importance of a channel it already has, so 1.0.0's was replaced.
        manager.deleteNotificationChannel(OLD_CHANNEL)
    }

    fun update(walk: Walk) = manager.notify(ID, build(walk))

    fun build(walk: Walk): Notification {
        val progress = walk.progress(SystemClock.elapsedRealtime())
        val pace = context.getString(progress.pace.label)
        val round = context.getString(R.string.round_of, progress.round, walk.length.rounds)

        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(context.getColor(R.color.notification))
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
                ),
            )

        if (walk.isPaused) {
            builder
                .setContentTitle(context.getString(R.string.paused))
                .setContentText(context.getString(R.string.paused_in, pace, clockText(progress.partLeftMs)))
                .setShowWhen(false)
                .addAction(action(R.string.keep_walking, WalkService.ACTION_RESUME, 1))
        } else {
            // Android counts this down by itself, so the app does not wake every second for it.
            builder
                .setContentTitle(pace)
                .setContentText(round)
                .setWhen(System.currentTimeMillis() + progress.partLeftMs)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
            // One tap on the lock screen would be too easy to do by accident, so pausing from there asks
            // the walker to unlock first. Before Android 12 that is not possible: they pause in the app.
            if (Build.VERSION.SDK_INT >= 31) {
                builder.addAction(action(R.string.pause, WalkService.ACTION_PAUSE, 2, unlockFirst = true))
            }
        }
        return builder.build()
    }

    private fun action(
        label: Int,
        action: String,
        requestCode: Int,
        unlockFirst: Boolean = false,
    ) = NotificationCompat.Action.Builder(
        0,
        context.getString(label),
        PendingIntent.getService(
            context, requestCode, WalkService.intent(context, action), PendingIntent.FLAG_IMMUTABLE,
        ),
    ).setAuthenticationRequired(unlockFirst).build()

    companion object {
        const val ID = 1
        private const val CHANNEL = "walk_timer"
        private const val OLD_CHANNEL = "walk"
    }
}
