package io.github.sriharyi.iku.walk

import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.sriharyi.iku.Choices
import io.github.sriharyi.iku.CrashReport
import io.github.sriharyi.iku.ThisPhone
import java.time.LocalDate

/**
 * Runs the walk, also while the phone is locked. It is a foreground service, so Android keeps it going,
 * and it holds a wake lock so the signals are on time with the screen off.
 */
class WalkService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val nextSignal = Runnable(::run)
    private val nextSecond = Runnable(::showTimer)
    private lateinit var player: CuePlayer
    private lateinit var notification: WalkNotification
    private lateinit var phone: ThisPhone
    private lateinit var power: PowerManager
    private lateinit var wakeLock: PowerManager.WakeLock

    private var walk: Walk? = null
    private var lastSignal = -1

    /** The walker swiped the timer away. It stays away until they open Iku. */
    private var timerSwiped = false

    /** The walk that reached its end, while its last buzz plays. */
    private var finished: WalkState.Done? = null

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_ON) return showTimer()
            val replayMs = player.replayIfCut()
            // The walk is over and only waiting for its last buzz, so wait for the new one instead.
            if (replayMs > 0 && walk == null) stopAfter(replayMs)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        player = CuePlayer(this)
        notification = WalkNotification(this)
        phone = ThisPhone(this)
        power = getSystemService(PowerManager::class.java)
        wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "iku:walk")
            .apply { setReferenceCounted(false) }
        ContextCompat.registerReceiver(
            this,
            screen,
            IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(Intent.ACTION_SCREEN_ON) },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start()
            ACTION_PAUSE -> pause()
            ACTION_RESUME -> resume()
            ACTION_END -> end()
            ACTION_OPENED -> {
                timerSwiped = false
                showTimer()
            }
            // If an update crossed the swipe, the timer is back already and goes on counting.
            ACTION_SWIPED -> timerSwiped = !notification.isShown
        }
        // A message that arrives after the walk is over has nothing to act on. The wake lock is still
        // held while the last buzz plays out, and finish() stops the service after that.
        if (walk == null && !wakeLock.isHeld) stopSelf()
        return START_NOT_STICKY
    }

    private fun start() {
        val walk = walk ?: Choices.of(this).let { choices ->
            Walk(
                choices.rounds, choices.paceMinutes, choices.first, choices.cues,
                startedAt = SystemClock.elapsedRealtime(),
                startedClock = System.currentTimeMillis(),
                day = LocalDate.now(),
            )
        }.also {
            lastSignal = -1
            CrashReport.delete(this)
            notification.hideDone()
        }
        // Android requires this call after every startForegroundService, even for a repeated tap.
        goForeground(walk)
        update(walk)
        run()
    }

    private fun goForeground(walk: Walk) {
        timerSwiped = false
        ServiceCompat.startForeground(
            this,
            WalkNotification.ID,
            notification.build(walk),
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH else 0,
        )
    }

    private fun pause() {
        val walk = walk ?: return
        handler.removeCallbacks(nextSignal)
        player.stop()
        val now = SystemClock.elapsedRealtime()
        val paused = walk.pause(now)
        update(paused)
        phone.walk = paused.note(now)
        wakeLock.release()
    }

    private fun resume() {
        val walk = pausedWalk() ?: return
        val now = SystemClock.elapsedRealtime()
        val resumed = walk.resume(now)
        // A walk that was found again has had no service until now.
        goForeground(resumed)
        update(resumed)
        phone.walk = resumed.note(now)
        run()
    }

    /** The paused walk of this service, or the one that was found again after Iku was stopped. */
    private fun pausedWalk(): Walk? {
        walk?.let { return it.takeIf(Walk::isPaused) }
        val found = (WalkSession.state.value as? WalkState.Active)?.takeIf { it.found }?.walk ?: return null
        // The walker has felt the signal for this part already.
        lastSignal = found.dueSignal(SystemClock.elapsedRealtime())
        return found
    }

    private fun end() {
        val ended = pausedWalk() ?: return
        walk = null
        WalkSession.set(WalkSession.save(this, ended, SystemClock.elapsedRealtime()))
        stopSelf()
    }

    /** Fires the signal that is due, if it has not fired yet, then waits for exactly the next one. */
    private fun run() {
        handler.removeCallbacks(nextSignal)
        val walk = walk ?: return
        if (walk.isPaused) return

        val now = SystemClock.elapsedRealtime()
        wakeLock.acquire(walk.progress(now).totalLeftMs + 60_000)

        val signals = walk.signals
        val due = walk.dueSignal(now)
        if (due > lastSignal) {
            lastSignal = due
            val buzzMs = player.play(signals[due].signal, walk.cues)
            if (due == signals.lastIndex) return finish(walk, now, buzzMs)
            phone.walk = walk.note(now)
            showTimer()
        }
        handler.postDelayed(nextSignal, walk.msUntilSignal(due + 1, now))
    }

    private fun finish(over: Walk, now: Long, buzzMs: Long) {
        walk = null
        val state = WalkSession.save(this, over, now)
        WalkSession.set(state)
        finished = state as? WalkState.Done
        finished?.takeIf { !timerSwiped }?.let { notification.showDoneInTimer(it, WalkLog.of(this).week()) }
        stopAfter(buzzMs)
    }

    /** Stays awake until the last buzz has played out. */
    private fun stopAfter(buzzMs: Long) {
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed(::stopSelf, buzzMs + 500)
    }

    private fun update(walk: Walk) {
        this.walk = walk
        WalkSession.set(WalkState.Active(walk))
        showTimer()
    }

    /** Brings the timer up to date, and again every second for as long as the screen is on. */
    private fun showTimer() {
        handler.removeCallbacks(nextSecond)
        val walk = walk ?: return
        if (timerSwiped) return
        notification.update(walk)
        if (walk.isPaused || !power.isInteractive) return
        // Just after the next full second, so the title never shows a second twice.
        handler.postDelayed(nextSecond, 1000 - walk.elapsed(SystemClock.elapsedRealtime()) % 1000 + 10)
    }

    override fun onDestroy() {
        unregisterReceiver(screen)
        handler.removeCallbacksAndMessages(null)
        player.stop()
        if (wakeLock.isHeld) wakeLock.release()
        if (walk != null) WalkSession.set(WalkState.Ready)
        getSystemService(NotificationManager::class.java).cancel(WalkNotification.ID)
        // With Iku open there is nothing to add: the walker is looking at Walk done.
        finished?.takeIf { !WalkSession.inFront }?.let { notification.showDone(it, WalkLog.of(this).week()) }
    }

    companion object {
        internal const val ACTION_SWIPED = "swiped"
        private const val ACTION_START = "start"
        private const val ACTION_PAUSE = "pause"
        private const val ACTION_RESUME = "resume"
        private const val ACTION_END = "end"
        private const val ACTION_OPENED = "opened"

        /** Starts a walk with the choices that are saved now. */
        fun start(context: Context) {
            context.startForegroundService(intent(context, ACTION_START))
        }

        fun pause(context: Context) = send(context, ACTION_PAUSE)
        fun resume(context: Context) = send(context, ACTION_RESUME)
        fun end(context: Context) = send(context, ACTION_END)

        /** The walker opened Iku, so a timer that was swiped away may come back. */
        fun opened(context: Context) = send(context, ACTION_OPENED)

        internal fun intent(context: Context, action: String): Intent =
            Intent(context, WalkService::class.java).setAction(action)

        private fun send(context: Context, action: String) {
            context.startService(intent(context, action))
        }
    }
}
