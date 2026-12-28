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

/** Runs the walk and fires every signal at its exact moment, with the screen on or off. */
class WalkService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var buzzer: Buzzer
    private lateinit var notifications: WalkNotification
    private lateinit var wakeLock: PowerManager.WakeLock

    private var walk: Walk? = null
    private var lastSignal = -1

    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val replayMs = buzzer.replayIfCut()
            // The walk is over and only waiting for its last buzz, so wait for the new one instead.
            if (replayMs > 0 && walk == null) stopAfter(replayMs)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        buzzer = Buzzer(this)
        notifications = WalkNotification(this)
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "iku:walk")
            .apply { setReferenceCounted(false) }
        ContextCompat.registerReceiver(
            this,
            screenOff,
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start(
                WalkLength.valueOf(intent.getStringExtra(EXTRA_LENGTH)!!),
                Pace.valueOf(intent.getStringExtra(EXTRA_FIRST)!!),
                BuzzStyle.valueOf(intent.getStringExtra(EXTRA_STYLE)!!),
            )
            ACTION_PAUSE -> pause()
            ACTION_RESUME -> resume()
            ACTION_END -> end()
        }
        // A button press that arrives after the walk is over has nothing to act on. The wake lock is
        // still held while the last buzz plays out, and finish() stops the service after that.
        if (walk == null && !wakeLock.isHeld) stopSelf()
        return START_NOT_STICKY
    }

    private fun start(length: WalkLength, first: Pace, style: BuzzStyle) {
        val walk = walk ?: Walk(length, first, style, startedAt = SystemClock.elapsedRealtime())
            .also { lastSignal = -1 }
        // Android requires this call after every startForegroundService, even for a repeated tap.
        ServiceCompat.startForeground(
            this,
            WalkNotification.ID,
            notifications.build(walk),
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH else 0,
        )
        update(walk)
        run()
    }

    private fun pause() {
        val walk = walk ?: return
        handler.removeCallbacksAndMessages(null)
        buzzer.stop()
        update(walk.pause(SystemClock.elapsedRealtime()))
        wakeLock.release()
    }

    private fun resume() {
        val walk = walk ?: return
        update(walk.resume(SystemClock.elapsedRealtime()))
        run()
    }

    private fun end() {
        val ended = walk?.takeIf { it.isPaused } ?: return
        walk = null
        WalkSession.set(save(ended))
        stopSelf()
    }

    /** Fires the signal that is due, if it has not fired yet, then waits for exactly the next one. */
    private fun run() {
        handler.removeCallbacksAndMessages(null)
        val walk = walk ?: return
        if (walk.isPaused) return

        val now = SystemClock.elapsedRealtime()
        wakeLock.acquire(walk.progress(now).totalLeftMs + 60_000)

        val signals = walk.signals
        val due = walk.dueSignal(now)
        if (due > lastSignal) {
            lastSignal = due
            buzzer.play(walk.style.pattern(signals[due].signal))
            if (due == signals.lastIndex) return finish(walk)
            notifications.update(walk)
        }
        handler.postDelayed(::run, walk.msUntilSignal(due + 1, now))
    }

    private fun finish(finished: Walk) {
        walk = null
        WalkSession.set(save(finished))
        stopAfter(finished.style.pattern(Signal.DONE).sum())
    }

    /** Logs a walk that is over and returns what to show next. */
    private fun save(over: Walk): WalkState {
        val logged = over.logged(SystemClock.elapsedRealtime(), System.currentTimeMillis())
            ?: return WalkState.Ready
        WalkLog.of(this).add(logged)
        return WalkState.Done(over, logged)
    }

    /** Stays awake until the last buzz has played out. */
    private fun stopAfter(buzzMs: Long) {
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed(::stopSelf, buzzMs + 500)
    }

    private fun update(walk: Walk) {
        this.walk = walk
        WalkSession.set(WalkState.Active(walk))
        notifications.update(walk)
    }

    override fun onDestroy() {
        unregisterReceiver(screenOff)
        handler.removeCallbacksAndMessages(null)
        if (wakeLock.isHeld) wakeLock.release()
        if (walk != null) WalkSession.set(WalkState.Ready)
        getSystemService(NotificationManager::class.java).cancel(WalkNotification.ID)
    }

    companion object {
        internal const val ACTION_PAUSE = "pause"
        internal const val ACTION_RESUME = "resume"
        private const val ACTION_START = "start"
        private const val ACTION_END = "end"
        private const val EXTRA_LENGTH = "length"
        private const val EXTRA_FIRST = "first"
        private const val EXTRA_STYLE = "style"

        fun start(context: Context, length: WalkLength, first: Pace, style: BuzzStyle) {
            context.startForegroundService(
                intent(context, ACTION_START)
                    .putExtra(EXTRA_LENGTH, length.name)
                    .putExtra(EXTRA_FIRST, first.name)
                    .putExtra(EXTRA_STYLE, style.name),
            )
        }

        fun pause(context: Context) = send(context, ACTION_PAUSE)
        fun resume(context: Context) = send(context, ACTION_RESUME)
        fun end(context: Context) = send(context, ACTION_END)

        internal fun intent(context: Context, action: String): Intent =
            Intent(context, WalkService::class.java).setAction(action)

        private fun send(context: Context, action: String) {
            context.startService(intent(context, action))
        }
    }
}
