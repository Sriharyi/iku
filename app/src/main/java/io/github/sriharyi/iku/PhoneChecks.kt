package io.github.sriharyi.iku

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import io.github.sriharyi.iku.walk.Buzzer

/**
 * The first phone setting found that would keep a signal from the walker, as a message to show.
 * The app only reports it: the walker's own settings always win.
 */
@StringRes
fun findBlocker(context: Context): Int? {
    val filter = context.getSystemService(NotificationManager::class.java).currentInterruptionFilter
    val activity = context.getSystemService(ActivityManager::class.java)
    return when {
        !Buzzer(context).canVibrate -> R.string.block_no_vibrator
        isOff(context, "vibrate_on") || isOff(context, "alarm_vibration_intensity") ->
            R.string.block_vibration_off
        filter == NotificationManager.INTERRUPTION_FILTER_NONE -> R.string.block_dnd_all
        filter == NotificationManager.INTERRUPTION_FILTER_PRIORITY -> R.string.block_dnd_some
        Build.VERSION.SDK_INT >= 28 && activity.isBackgroundRestricted -> R.string.block_restricted
        else -> null
    }
}

/** These settings have no public name and some phones hide them, so "cannot tell" counts as on. */
private fun isOff(context: Context, setting: String): Boolean =
    runCatching { Settings.System.getInt(context.contentResolver, setting, 1) == 0 }.getOrDefault(false)
