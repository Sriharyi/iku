package io.github.sriharyi.iku.walk

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import io.github.sriharyi.iku.data.ActiveWalk
import io.github.sriharyi.iku.data.FreeSession
import io.github.sriharyi.iku.data.History
import io.github.sriharyi.iku.iku
import io.github.sriharyi.iku.logic.Fix
import io.github.sriharyi.iku.logic.ForgottenWalk
import io.github.sriharyi.iku.logic.FreeWalk
import io.github.sriharyi.iku.logic.Motion
import io.github.sriharyi.iku.logic.finishFreeWalk
import java.util.UUID

/** Runs a free walk: listens to GPS, writes down every reading and reminds a walker who forgot to finish. */
class FreeWalkService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val store by lazy { iku.store }
    private val location by lazy { getSystemService(LocationManager::class.java) }
    private lateinit var notifications: Notifications
    private lateinit var wakeLock: PowerManager.WakeLock

    private var session: FreeSession? = null
    private var walk = FreeWalk()
    private var fixes = mutableListOf<Fix>()
    private var reminders = 0

    /** How often GPS is asked now, or 0 while it is not. */
    private var askingEveryMs = 0L

    private val listener = object : LocationListenerCompat {
        override fun onLocationChanged(location: Location) = add(location)
        override fun onProviderEnabled(provider: String) = listen()
        override fun onProviderDisabled(provider: String) = show()
    }

    private val tick = object : Runnable {
        override fun run() {
            show()
            handler.postDelayed(this, TICK_MS)
        }
    }

    private val screenOn = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = show()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        notifications = Notifications(this)
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "iku:free")
            .apply { setReferenceCounted(false) }
        val filter = IntentFilter(Intent.ACTION_SCREEN_ON)
        ContextCompat.registerReceiver(this, screenOn, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Android starts the service again without an intent after it had to stop the app.
        if (session == null) bringBack()
        when (intent?.action) {
            ACTION_START -> start(intent.getBooleanExtra(EXTRA_GPS, true))
            ACTION_FINISH -> finish(intent.getLongExtra(EXTRA_END_AT, Long.MAX_VALUE))
            // The app is on screen, so Android allows GPS again if it did not before.
            ACTION_BRING_BACK -> listen()
            ACTION_CHECK -> check()
        }
        if (session == null) stopSelf()
        return START_STICKY
    }

    private fun start(gps: Boolean) {
        if (session == null) {
            val now = SystemClock.elapsedRealtime()
            val new = FreeSession(UUID.randomUUID().toString(), System.currentTimeMillis(), History.today(), gps, now, 0)
            writeDown { store.setActive(ActiveWalk.Free(new, bootCount(this), now), isNew = true) }
            session = new
            walk = FreeWalk()
            fixes = mutableListOf()
        }
        // Android requires this call after every startForegroundService, even for a repeated tap.
        foreground()
        begin()
    }

    private fun bringBack() {
        val active = store.active() as? ActiveWalk.Free ?: return
        val now = SystemClock.elapsedRealtime()
        fixes = store.fixes().toMutableList()
        walk = FreeWalk().also { fixes.forEach(it::add) }
        val sameBoot = active.boot == bootCount(this)
        val back = if (sameBoot) {
            active.walk
        } else {
            // The old clock ended with the restart. The date and time say how long ago the walk started.
            val seen = maxOf(active.walk.time(active.seenAt), fixes.lastOrNull()?.t ?: 0)
            val age = maxOf(System.currentTimeMillis() - active.walk.startedClock, seen)
            active.walk.copy(baseElapsed = now, baseTime = age)
        }
        session = back
        if (!foreground()) {
            session = null
            notifications.askToCarryOn()
            return stopSelf()
        }
        if (sameBoot && now - active.seenAt > GONE_MS) iku.choices.wasStopped = true
        reminders = ForgottenWalk.remindersDue(walk.stats(back.time(now)))
        writeDown { store.setActive(ActiveWalk.Free(back, bootCount(this), now)) }
        begin()
    }

    private fun begin() {
        listen()
        handler.removeCallbacksAndMessages(null)
        tick.run()
        scheduleCheck()
    }

    /** With GPS as a location service, or else as one that only counts the time. */
    private fun foreground(): Boolean {
        val notification = notifications.build(state() ?: return false)
        val withGps = gpsState() != GpsState.NOT_ALLOWED &&
            tryForeground(Notifications.WALK, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        return withGps || tryForeground(Notifications.WALK, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)
    }

    private fun gpsState(): GpsState = when {
        session?.gps != true || !hasGpsPermission(this) || !hasGps(this) -> GpsState.NOT_ALLOWED
        !location.isProviderEnabled(LocationManager.GPS_PROVIDER) -> GpsState.PHONE_OFF
        else -> GpsState.ON
    }

    @SuppressLint("MissingPermission") // gpsState() checks it.
    private fun listen() {
        if (session == null) return
        foreground()
        if (gpsState() == GpsState.NOT_ALLOWED) return show()
        // After a long rest GPS is asked less often, which saves most of the battery of a forgotten walk.
        val stats = walk.stats(time())
        val calm = stats.motion != Motion.WALKING && stats.fullMs - stats.lastWalkedAt > CALM_AFTER_MS
        val everyMs = if (calm) CALM_EVERY_MS else EVERY_MS
        if (calm) {
            if (wakeLock.isHeld) wakeLock.release()
        } else {
            wakeLock.acquire(WAKE_LIMIT_MS)
        }
        if (everyMs != askingEveryMs) {
            askingEveryMs = everyMs
            val request = LocationRequestCompat.Builder(everyMs)
                .setQuality(LocationRequestCompat.QUALITY_HIGH_ACCURACY)
                .setMinUpdateIntervalMillis(everyMs / 2)
                .build()
            LocationManagerCompat.requestLocationUpdates(
                location, LocationManager.GPS_PROVIDER, request, listener, Looper.getMainLooper(),
            )
        }
        show()
    }

    private fun add(location: Location) {
        val session = session ?: return
        val fix = Fix(
            t = session.time(location.elapsedRealtimeNanos / 1_000_000),
            lat = location.latitude,
            lon = location.longitude,
            accuracy = if (location.hasAccuracy()) location.accuracy.toDouble() else return,
            speed = if (location.hasSpeed()) location.speed.toDouble() else null,
        )
        // Older than the walk, or already known.
        if (fix.t < 0 || fix.t <= (fixes.lastOrNull()?.t ?: -1)) return
        val before = walk.stats(time()).motion
        fixes += fix
        walk.add(fix)
        writeDown { store.addFix(fix) }
        val after = walk.stats(time()).motion
        if (after == Motion.WALKING && before != Motion.WALKING) {
            reminders = 0
            notifications.cancel(Notifications.REMINDER)
        }
        show()
    }

    /** Looks after the walk every few minutes, even when the phone sleeps. */
    private fun check() {
        if (session == null) return
        writeDown { store.seen(SystemClock.elapsedRealtime()) }
        listen()
        scheduleCheck()
    }

    private fun scheduleCheck() = getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(
        AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + CHECK_EVERY_MS, checkIntent(),
    )

    private fun checkIntent() =
        PendingIntent.getService(this, 0, intent(this, ACTION_CHECK), PendingIntent.FLAG_IMMUTABLE)

    private fun time() = session?.time(SystemClock.elapsedRealtime()) ?: 0

    private fun state(): WalkState.Free? {
        val session = session ?: return null
        val now = SystemClock.elapsedRealtime()
        return WalkState.Free(walk.stats(session.time(now)), now, session.startedClock, gpsState(), walk.route)
    }

    private fun show() {
        val state = state() ?: return
        WalkSession.set(state)
        if (getSystemService(PowerManager::class.java).isInteractive) notifications.show(state)
        val due = ForgottenWalk.remindersDue(state.stats)
        if (due > reminders) notifications.remind(state)
        if (due > 0) reminders = maxOf(reminders, due)
    }

    private fun finish(endAt: Long) {
        val session = session ?: return
        val end = endAt.coerceIn(0, time())
        val finished = finishFreeWalk(session.id, session.startedClock, session.day, fixes, end)
        WalkSession.set(save(finished?.first, finished?.second.orEmpty()) ?: return)
        this.session = null
        stopSelf()
    }

    @SuppressLint("MissingPermission") // Stopping to listen needs none.
    override fun onDestroy() {
        unregisterReceiver(screenOn)
        handler.removeCallbacksAndMessages(null)
        LocationManagerCompat.removeUpdates(location, listener)
        getSystemService(AlarmManager::class.java).cancel(checkIntent())
        if (wakeLock.isHeld) wakeLock.release()
        if (session != null) WalkSession.set(WalkState.Ready)
        notifications.cancel(Notifications.WALK)
        notifications.cancel(Notifications.REMINDER)
    }

    companion object {
        private const val ACTION_START = "start"
        private const val ACTION_FINISH = "finish"
        private const val ACTION_BRING_BACK = "bring back"
        private const val ACTION_CHECK = "check"
        private const val EXTRA_GPS = "gps"
        private const val EXTRA_END_AT = "end at"

        private const val EVERY_MS = 2_000L
        private const val CALM_EVERY_MS = 15_000L
        private const val CALM_AFTER_MS = 30 * 60_000L
        private const val TICK_MS = 5_000L
        private const val CHECK_EVERY_MS = 10 * 60_000L
        private const val GONE_MS = CHECK_EVERY_MS + 10 * 60_000L

        /** Longer than the time between two checks, each of which renews it. */
        private const val WAKE_LIMIT_MS = 30 * 60_000L

        fun start(context: Context, gps: Boolean) {
            context.startForegroundService(intent(context, ACTION_START).putExtra(EXTRA_GPS, gps))
        }

        /** Ends the walk [endAt] ms after it started, or now. */
        fun finish(context: Context, endAt: Long? = null) {
            context.startService(
                intent(context, ACTION_FINISH).apply { if (endAt != null) putExtra(EXTRA_END_AT, endAt) },
            )
        }

        internal fun bringBack(context: Context) {
            context.startService(intent(context, ACTION_BRING_BACK))
        }

        fun hasGps(context: Context) = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS)

        /** Only the precise location comes from GPS. The rough one can be off by kilometres. */
        fun hasGpsPermission(context: Context) =
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED

        private fun intent(context: Context, action: String): Intent =
            Intent(context, FreeWalkService::class.java).setAction(action)
    }
}
