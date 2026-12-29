package io.github.sriharyi.iku.walk

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.pm.ServiceInfo
import android.database.sqlite.SQLiteException
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.app.ServiceCompat
import io.github.sriharyi.iku.data.ActiveWalk
import io.github.sriharyi.iku.iku
import io.github.sriharyi.iku.logic.Route
import io.github.sriharyi.iku.logic.SavedWalk

/** Counts the starts of the phone, so times from before a restart can be told apart. */
fun bootCount(context: Context): Int = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)

/**
 * Makes the service one that Android keeps running. Returns false if Android does not allow it now,
 * which happens when the app comes back by itself while the walker is not looking at it.
 */
internal fun Service.tryForeground(id: Int, notification: Notification, type: Int): Boolean = try {
    // The health type is new in Android 14. Older phones run it without a type.
    val known = Build.VERSION.SDK_INT >= 34 || type != ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH
    ServiceCompat.startForeground(this, id, notification, if (known) type else 0)
    true
} catch (e: SecurityException) {
    Log.i(TAG, "Not allowed to run as type $type", e)
    false
} catch (e: IllegalStateException) {
    Log.i(TAG, "Not allowed to start in the background", e)
    false
}

/** Writes down the walk that is on. A full phone must not stop it, so then it goes on in memory only. */
internal fun Context.writeDown(what: () -> Unit) {
    try {
        what()
    } catch (e: SQLiteException) {
        Log.e(TAG, "Could not write down the walk", e)
    }
}

/**
 * Ends the walk that is on. Returns what to show next, or null if it could not be saved: then the walk
 * stays as it is, so the walker can make room on the phone and end it again.
 */
internal fun Context.save(walk: SavedWalk?, route: Route = emptyList()): WalkState? {
    val history = iku.history
    val metBefore = history.weeks().thisWeek.met
    try {
        iku.store.finish(walk, route)
        history.refresh()
    } catch (e: SQLiteException) {
        Log.e(TAG, "Could not save the walk", e)
        WalkSession.notice.value = Notice.NOT_SAVED
        return null
    }
    if (walk == null) {
        WalkSession.notice.value = Notice.TOO_SHORT
        return WalkState.Ready
    }
    return WalkState.Done(walk, goalMet = !metBefore && history.weeks().thisWeek.met)
}

/** Brings back a walk that is written down but not running. Call it while the app is on screen. */
fun bringBackWalk(context: Context) {
    when (context.iku.store.active()) {
        is ActiveWalk.Interval -> WalkService.bringBack(context)
        is ActiveWalk.Free -> FreeWalkService.bringBack(context)
        null -> Unit
    }
}

private const val TAG = "Iku"
