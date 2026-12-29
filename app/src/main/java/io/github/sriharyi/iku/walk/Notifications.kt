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
import io.github.sriharyi.iku.logic.ForgottenWalk
import io.github.sriharyi.iku.logic.Motion
import io.github.sriharyi.iku.logic.Pace
import io.github.sriharyi.iku.logic.Walk
import io.github.sriharyi.iku.ui.clockText
import io.github.sriharyi.iku.ui.distanceText
import io.github.sriharyi.iku.ui.durationText
import io.github.sriharyi.iku.ui.label
import io.github.sriharyi.iku.ui.minutesText
import io.github.sriharyi.iku.ui.paceText
import io.github.sriharyi.iku.ui.timeText

/** Everything Iku shows outside its own screens. If the walker refused notifications, walks still run. */
class Notifications(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        // Default importance, because many phones hide anything lower on the lock screen. Its sound and
        // vibration are off, so the only buzzes the walker feels are the signals.
        manager.createNotificationChannel(
            NotificationChannel(
                WALK_CHANNEL, context.getString(R.string.channel_walk), NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.channel_walk_about)
                setSound(null, null)
                enableVibration(false)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                REMINDER_CHANNEL, context.getString(R.string.channel_reminder), NotificationManager.IMPORTANCE_HIGH,
            ).apply { description = context.getString(R.string.channel_reminder_about) },
        )
        // An app cannot raise the importance of a channel it already has, so 1.0.0's was replaced.
        manager.deleteNotificationChannel(OLD_CHANNEL)
    }

    fun show(walk: Walk) = manager.notify(WALK, build(walk))
    fun show(state: WalkState.Free) = manager.notify(WALK, build(state))
    fun cancel(id: Int) = manager.cancel(id)

    fun build(walk: Walk): Notification {
        val progress = walk.progress(SystemClock.elapsedRealtime())
        val pace = context.getString(progress.pace.label)
        val left = clockText(progress.partLeftMs)
        val round = context.getString(R.string.note_round, progress.round, walk.rounds)
        val builder = ongoing()
        if (walk.isPaused) {
            builder
                .setContentTitle(context.getString(R.string.note_paused, minutesText(context, progress.walkedMs)))
                .setContentText(
                    context.getString(
                        if (progress.pace == Pace.SLOW) R.string.note_slow_left else R.string.note_fast_left, left, round,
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
                .setContentText(context.getString(next, round))
                .setShortCriticalText(context.getString(R.string.note_chip, pace, left))
        }
        val done = (progress.walkedMs / 1000).toInt()
        val total = (walk.totalMs / 1000).toInt()
        if (Build.VERSION.SDK_INT >= 36) {
            builder.setStyle(
                NotificationCompat.ProgressStyle()
                    .setProgressSegments(
                        List(walk.parts) { part ->
                            NotificationCompat.ProgressStyle.Segment((walk.paceMs / 1000).toInt())
                                .setColor(context.getColor(if (walk.paceOf(part) == Pace.SLOW) R.color.slow else R.color.fast))
                        },
                    )
                    .setProgress(done),
            )
        } else {
            builder.setProgress(total, done, false)
        }
        return builder.build()
    }

    fun build(state: WalkState.Free): Notification {
        val stats = state.stats
        val doing = context.getString(stats.motion.label)
        val walked = context.getString(R.string.note_walked, minutesText(context, stats.walkedMs))
        val distance = stats.distanceM?.let { distanceText(context, it) }
        val pace = stats.secondsPerKm?.let { context.getString(R.string.note_pace, paceText(it)) }
        return ongoing()
            .setContentTitle(if (distance == null) doing else context.getString(R.string.note_doing, doing, distance))
            .setContentText(listOfNotNull(walked, pace).joinToString(" "))
            .setShortCriticalText(distance ?: minutesText(context, stats.walkedMs))
            .build()
    }

    /** Asks a walker who seems to have forgotten to finish. It never ends the walk by itself. */
    fun remind(state: WalkState.Free) {
        val stats = state.stats
        val stoppedAt = timeText(context, state.startedClock + stats.lastWalkedAt)
        val text = when {
            !ForgottenWalk.offersTrim(stats) -> context.getString(R.string.remind_long, durationText(context, stats.fullMs))
            stats.motion == Motion.RIDING -> context.getString(R.string.remind_riding, stoppedAt)
            else -> context.getString(R.string.remind_still, stoppedAt)
        }
        manager.notify(REMINDER, message(R.string.remind_title, text))
    }

    /** After a restart or a kill, when Android does not let the walk go on by itself. */
    fun askToCarryOn() =
        manager.notify(REMINDER, message(R.string.carry_on_title, context.getString(R.string.carry_on_text)))

    private fun message(title: Int, text: String) = base(REMINDER_CHANNEL)
        .setContentTitle(context.getString(title))
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .build()

    private fun ongoing() = base(WALK_CHANNEL)
        .setCategory(NotificationCompat.CATEGORY_WORKOUT)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .setOnlyAlertOnce(true)
        .setOngoing(true)
        .setShowWhen(false)
        .setRequestPromotedOngoing(true)

    private fun base(channel: String) = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_notification)
        .setColor(context.getColor(R.color.slow))
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setContentIntent(
            PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
            ),
        )

    companion object {
        const val WALK = 1
        const val REMINDER = 2
        private const val WALK_CHANNEL = "walk_timer"
        private const val REMINDER_CHANNEL = "reminder"
        private const val OLD_CHANNEL = "walk"
    }
}
