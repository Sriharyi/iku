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
import androidx.core.graphics.drawable.IconCompat
import io.github.sriharyi.iku.MainActivity
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.ui.clockText
import io.github.sriharyi.iku.ui.label
import io.github.sriharyi.iku.ui.minutesIn
import io.github.sriharyi.iku.ui.walkedMinutes
import io.github.sriharyi.iku.ui.weekText

/**
 * The timer on the lock screen and in the panel, and the line that Walk done leaves there. If the walker
 * refused notifications, the walk still runs without them.
 */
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

    /** False if the walker turned off notifications for Iku, or only this kind. */
    val allowed: Boolean
        get() = manager.areNotificationsEnabled() &&
            manager.getNotificationChannel(CHANNEL).importance != NotificationManager.IMPORTANCE_NONE

    val isShown: Boolean get() = manager.activeNotifications.any { it.id == ID }

    fun update(walk: Walk) = manager.notify(ID, build(walk))

    /** The timer itself. Its title counts down, so it is built again every second while someone can see it. */
    fun build(walk: Walk): Notification {
        val now = SystemClock.elapsedRealtime()
        val progress = walk.progress(now)
        val pace = context.getString(progress.pace.label)
        val left = clockText(progress.partLeftMs)
        val slow = progress.pace == Pace.SLOW

        val builder = basic()
            .setColor(context.getColor(if (slow) R.color.slow else R.color.fast))
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .setDeleteIntent(
                PendingIntent.getService(
                    context, 1, WalkService.intent(context, WalkService.ACTION_SWIPED), PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            // The small sign at the top of the screen, from Android 16 on.
            .setRequestPromotedOngoing(true)
        if (walk.isPaused) {
            builder
                .setContentTitle(context.getString(R.string.note_paused, minutesIn(walk.elapsed(now))))
                .setContentText(
                    context.getString(
                        if (slow) R.string.note_paused_slow else R.string.note_paused_fast,
                        left, progress.round, walk.rounds,
                    ),
                )
                .setShortCriticalText(context.getString(R.string.paused))
        } else {
            val next = when (progress.next) {
                Pace.SLOW -> R.string.note_then_slow
                Pace.FAST -> R.string.note_then_fast
                null -> R.string.note_then_done
            }
            builder
                .setContentTitle(context.getString(R.string.note_left, pace, left))
                .setContentText(context.getString(next, progress.round, walk.rounds))
                .setShortCriticalText(context.getString(R.string.note_chip, pace, left))
        }
        return builder.bar(walk, now).build()
    }

    /**
     * One part for each pace, with a dot where the walker is. Android 16 draws 10 parts at most and turns
     * more into one plain line. So from 6 rounds on it is one part for each round, in the color of the pace
     * right now. Before Android 16 it is always one plain bar.
     */
    private fun NotificationCompat.Builder.bar(walk: Walk, now: Long): NotificationCompat.Builder {
        val walked = (walk.elapsed(now) / 1000).toInt()
        if (Build.VERSION.SDK_INT < 36) return setProgress((walk.totalMs / 1000).toInt(), walked, false)
        val partSeconds = (walk.partMs / 1000).toInt()
        val parts = if (walk.parts <= MOST_PARTS) {
            List(walk.parts) { part(partSeconds, walk.paceOf(it)) }
        } else {
            List(walk.rounds) { part(2 * partSeconds, walk.progress(now).pace) }
        }
        return setStyle(
            NotificationCompat.ProgressStyle()
                .setProgressSegments(parts)
                .setProgress(walked)
                .setStyledByProgress(true)
                .setProgressTrackerIcon(IconCompat.createWithResource(context, R.drawable.ic_runner)),
        )
    }

    private fun part(seconds: Int, pace: Pace) = NotificationCompat.ProgressStyle.Segment(seconds)
        .setColor(context.getColor(if (pace == Pace.SLOW) R.color.slow else R.color.fast))

    /** Says that the walk is done. The timer turns into this until the last buzz is over. */
    fun showDoneInTimer(done: WalkState.Done, week: Week) = manager.notify(ID, done(done, week).setOngoing(true).build())

    /** Stays on the lock screen after the timer is gone, until the walker opens Iku or swipes it away. */
    fun showDone(done: WalkState.Done, week: Week) = manager.notify(DONE_ID, done(done, week).setAutoCancel(true).build())

    fun hideDone() = manager.cancel(DONE_ID)

    private fun done(done: WalkState.Done, week: Week): NotificationCompat.Builder {
        val logged = done.logged
        val rounds = context.resources.getQuantityString(R.plurals.rounds, logged.rounds, logged.rounds)
        return basic()
            .setColor(context.getColor(R.color.slow))
            .setContentTitle(context.getString(R.string.note_done, logged.walkedMinutes))
            .setContentText(
                if (done.note.walk.first == Pace.SLOW) {
                    context.getString(R.string.note_cool_down)
                } else {
                    context.getString(R.string.note_rounds_and_days, rounds, weekText(context.resources, week))
                },
            )
    }

    private fun basic() = NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.ic_notification)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setOnlyAlertOnce(true)
        .setShowWhen(false)
        .setContentIntent(
            PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
            ),
        )

    companion object {
        const val ID = 1
        private const val DONE_ID = 2
        private const val MOST_PARTS = 10
        private const val CHANNEL = "walk_timer"
        private const val OLD_CHANNEL = "walk"
    }
}
