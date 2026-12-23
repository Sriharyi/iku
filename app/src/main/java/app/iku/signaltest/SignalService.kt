package app.iku.signaltest

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import java.util.Locale

/** Runs one test: fires every signal at its exact moment, with the screen on or off. */
class SignalService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var player: SignalPlayer
    private lateinit var log: TestLog
    private lateinit var power: PowerManager
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        player = SignalPlayer(this)
        log = TestLog(this)
        power = getSystemService(PowerManager::class.java)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == ACTION_STOP) {
            if (running) log.end("Stopped by you.")
            stopSelf()
            return START_NOT_STICKY
        }
        if (running) return START_NOT_STICKY

        val schedule = Schedule(
            rounds = intent.getIntExtra(EXTRA_ROUNDS, 3),
            partMs = intent.getLongExtra(EXTRA_PART_MS, 20_000),
        )
        showNotification()
        run(schedule, beep = intent.getBooleanExtra(EXTRA_BEEP, true))
        return START_NOT_STICKY
    }

    private fun run(schedule: Schedule, beep: Boolean) {
        running = true
        wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "iku:signaltest")
            .apply { acquire(schedule.totalMs + 60_000) }
        val saver = if (power.isPowerSaveMode) "on" else "off"
        log.begin(
            "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}, " +
                "battery saver $saver\n${schedule.signals.size} signals planned",
        )
        val start = SystemClock.elapsedRealtime()
        fire(schedule, index = 0, start, beep)
    }

    private fun fire(schedule: Schedule, index: Int, start: Long, beep: Boolean) {
        val planned = schedule.signals[index]
        val lateMs = SystemClock.elapsedRealtime() - start - planned.atMs
        player.play(planned.signal, beep)

        val screen = if (power.isInteractive) "screen on" else "screen off"
        val at = planned.atMs / 1000
        log.add(
            String.format(
                Locale.US, "%2d. %02d:%02d %s, %d ms late, %s",
                index + 1, at / 60, at % 60, planned.signal.label, lateMs, screen,
            ),
        )

        val next = schedule.signals.getOrNull(index + 1)
        if (next == null) {
            log.end("Finished: all ${schedule.signals.size} signals fired.")
            // Let the last buzz and beep play out before the service goes away.
            handler.postDelayed({ stopSelf() }, 3_000)
        } else {
            // Worked out from the start time every time, so lateness never adds up.
            val wait = start + next.atMs - SystemClock.elapsedRealtime()
            handler.postDelayed({ fire(schedule, index + 1, start, beep) }, maxOf(0, wait))
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        player.release()
        wakeLock?.let { if (it.isHeld) it.release() }
        running = false
    }

    private fun showNotification() {
        // Low importance: the notification itself must not buzz or beep.
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Test running", NotificationManager.IMPORTANCE_LOW),
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, SignalService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_signal)
            .setContentTitle("Signal test is running")
            .setContentText("Lock the phone and wait for the buzzes.")
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Stop", stop).build())
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)
        } else {
            startForeground(1, notification)
        }
    }

    companion object {
        private const val CHANNEL = "test"
        private const val ACTION_STOP = "stop"
        private const val EXTRA_ROUNDS = "rounds"
        private const val EXTRA_PART_MS = "partMs"
        private const val EXTRA_BEEP = "beep"

        var running = false
            private set

        fun start(context: Context, rounds: Int, partMs: Long, beep: Boolean) {
            context.startForegroundService(
                Intent(context, SignalService::class.java)
                    .putExtra(EXTRA_ROUNDS, rounds)
                    .putExtra(EXTRA_PART_MS, partMs)
                    .putExtra(EXTRA_BEEP, beep),
            )
        }

        fun stop(context: Context) {
            context.startService(Intent(context, SignalService::class.java).setAction(ACTION_STOP))
        }
    }
}
