package io.github.sriharyi.iku.walk

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import io.github.sriharyi.iku.data.ActiveWalk
import io.github.sriharyi.iku.data.History
import io.github.sriharyi.iku.iku
import io.github.sriharyi.iku.logic.Signal
import io.github.sriharyi.iku.logic.Walk
import java.util.UUID

/** Runs an interval walk and fires every signal at its exact moment, with the screen on or off. */
class WalkService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val store by lazy { iku.store }
    private lateinit var signals: Signals
    private lateinit var notifications: Notifications
    private lateinit var wakeLock: PowerManager.WakeLock

    private var walk: Walk? = null
    private var lastSignal = -1
    private val nextSignal = Runnable { run() }

    /** Notes every few seconds that the walk is still on, so after a kill it is known until when it was. */
    private val stillHere = object : Runnable {
        override fun run() {
            writeDown { store.seen(SystemClock.elapsedRealtime()) }
            handler.postDelayed(this, SEEN_EVERY_MS)
        }
    }

    /** Counts the title of the notification down, only while someone can see it. */
    private val tick = object : Runnable {
        override fun run() {
            val walk = walk?.takeIf { !it.isPaused } ?: return
            notifications.show(walk)
            val leftMs = walk.progress(SystemClock.elapsedRealtime()).partLeftMs
            handler.postDelayed(this, (leftMs - 1) % 1000 + 1)
        }
    }

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            handler.removeCallbacks(tick)
            if (intent.action == Intent.ACTION_SCREEN_ON) return tick.run()
            val replayMs = signals.buzzer.replayIfCut()
            // The walk is over and only waiting for its last buzz, so wait for the new one instead.
            if (replayMs > 0 && walk == null) stopAfter(replayMs)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        signals = Signals(this, iku.choices)
        notifications = Notifications(this)
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "iku:walk")
            .apply { setReferenceCounted(false) }
        val onAndOff = IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(Intent.ACTION_SCREEN_ON) }
        ContextCompat.registerReceiver(this, screen, onAndOff, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Android starts the service again without an intent after it had to stop the app.
        if (walk == null) bringBack()
        when (intent?.action) {
            ACTION_START -> start()
            ACTION_PAUSE -> pause()
            ACTION_RESUME -> resume()
            ACTION_END -> end()
        }
        // A button press that arrives after the walk is over has nothing to act on. The wake lock is
        // still held while the last buzz plays out, and finish() stops the service after that.
        if (walk == null && !wakeLock.isHeld) stopSelf()
        return START_STICKY
    }

    private fun start() {
        val now = SystemClock.elapsedRealtime()
        val choices = iku.choices
        val walk = walk ?: Walk(
            id = UUID.randomUUID().toString(),
            rounds = choices.rounds,
            paceMs = choices.minutes * 60_000L,
            first = choices.first,
            startedAt = now,
            startedClock = System.currentTimeMillis(),
            day = History.today(),
        ).also {
            lastSignal = -1
            writeDown { store.setActive(ActiveWalk.Interval(it, bootCount(this), now), isNew = true) }
        }
        // Android requires this call after every startForegroundService, even for a repeated tap.
        foreground(walk)
        show(walk)
        run()
    }

    private fun bringBack() {
        val active = store.active() as? ActiveWalk.Interval ?: return
        val now = SystemClock.elapsedRealtime()
        val sameBoot = active.boot == bootCount(this)
        val back = active.walk.restored(active.seenAt, sameBoot, now, System.currentTimeMillis())
        if (!foreground(back)) {
            notifications.askToCarryOn()
            return stopSelf()
        }
        if (sameBoot && back.isPaused && !active.walk.isPaused) iku.choices.wasStopped = true
        // A signal that came due while the app was gone is late, but better than none.
        lastSignal = if (sameBoot) active.walk.dueSignal(active.seenAt) else back.dueSignal(now)
        update(back)
        run()
    }

    private fun foreground(walk: Walk) =
        tryForeground(Notifications.WALK, notifications.build(walk), ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)

    private fun pause() {
        val walk = walk ?: return
        handler.removeCallbacksAndMessages(null)
        signals.stop()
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
        WalkSession.set(save(ended.saved(SystemClock.elapsedRealtime())) ?: return)
        walk = null
        stopSelf()
    }

    /** Fires the signal that is due, if it has not fired yet, then waits for exactly the next one. */
    private fun run() {
        handler.removeCallbacksAndMessages(null)
        val walk = walk ?: return
        if (walk.isPaused) return

        val now = SystemClock.elapsedRealtime()
        wakeLock.acquire(walk.progress(now).totalLeftMs + 60_000)

        val due = walk.dueSignal(now)
        if (due > lastSignal) {
            lastSignal = due
            val signal = walk.signals[due].signal
            val playsMs = signals.play(signal)
            if (signal == Signal.DONE) return finish(walk, playsMs)
        }
        handler.postDelayed(nextSignal, walk.msUntilSignal(due + 1, now))
        stillHere.run()
        if (getSystemService(PowerManager::class.java).isInteractive) tick.run() else notifications.show(walk)
    }

    private fun finish(finished: Walk, playsMs: Long) {
        val next = save(finished.saved(SystemClock.elapsedRealtime()))
        if (next == null) {
            // Not saved, so it waits in full, paused, until the walker ends it again.
            update(finished.pause(SystemClock.elapsedRealtime()))
            return wakeLock.release()
        }
        walk = null
        WalkSession.set(next)
        stopAfter(playsMs)
    }

    /** Stays awake until the last signal has played out. */
    private fun stopAfter(playsMs: Long) {
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed(::stopSelf, playsMs + 500)
    }

    /** Keeps the changed walk, writes it down and shows it. */
    private fun update(walk: Walk) {
        writeDown {
            store.setActive(ActiveWalk.Interval(walk, bootCount(this), SystemClock.elapsedRealtime()))
        }
        show(walk)
    }

    private fun show(walk: Walk) {
        this.walk = walk
        WalkSession.set(WalkState.Interval(walk))
        notifications.show(walk)
    }

    override fun onDestroy() {
        unregisterReceiver(screen)
        handler.removeCallbacksAndMessages(null)
        if (wakeLock.isHeld) wakeLock.release()
        if (walk != null) WalkSession.set(WalkState.Ready)
        notifications.cancel(Notifications.WALK)
    }

    companion object {
        private const val ACTION_START = "start"
        private const val ACTION_PAUSE = "pause"
        private const val ACTION_RESUME = "resume"
        private const val ACTION_END = "end"
        private const val ACTION_BRING_BACK = "bring back"
        private const val SEEN_EVERY_MS = 20_000L

        /** Starts a walk with the walker's choices. */
        fun start(context: Context) {
            context.startForegroundService(intent(context, ACTION_START))
        }

        fun pause(context: Context) = send(context, ACTION_PAUSE)
        fun resume(context: Context) = send(context, ACTION_RESUME)
        fun end(context: Context) = send(context, ACTION_END)
        internal fun bringBack(context: Context) = send(context, ACTION_BRING_BACK)

        private fun intent(context: Context, action: String): Intent =
            Intent(context, WalkService::class.java).setAction(action)

        private fun send(context: Context, action: String) {
            context.startService(intent(context, action))
        }
    }
}
