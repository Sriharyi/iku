package io.github.sriharyi.iku

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import io.github.sriharyi.iku.walk.Cues

/** Something that would keep a signal from the walker. Home shows the first one that is true. */
enum class PhoneMessage(@get:StringRes val text: Int) {
    VIBRATION_OFF(R.string.message_vibration_off),
    CANNOT_VIBRATE(R.string.message_cannot_vibrate),
    DO_NOT_DISTURB(R.string.message_do_not_disturb),
    VOLUME_AT_ZERO(R.string.message_volume),
    RESTRICTED(R.string.message_restricted),
    ALL_OFF(R.string.message_all_off),
    CRASHED(R.string.message_crashed);

    /** True if a tap stays in Iku, and opens its Settings. */
    val staysInIku get() = this == CANNOT_VIBRATE || this == ALL_OFF
}

/** What Iku can see of the phone's own settings. The app only reports it: the walker's settings win. */
data class PhoneState(
    val canVibrate: Boolean = true,
    val vibrationOff: Boolean = false,
    val blocksEverything: Boolean = false,
    val volumeAtZero: Boolean = false,
    val restricted: Boolean = false,
    val crashed: Boolean = false,
) {
    fun message(cues: Cues): PhoneMessage? {
        val buzzes = cues.vibration && canVibrate
        return when {
            buzzes && vibrationOff -> PhoneMessage.VIBRATION_OFF
            !canVibrate && !cues.sound -> PhoneMessage.CANNOT_VIBRATE
            blocksEverything -> PhoneMessage.DO_NOT_DISTURB
            volumeAtZero && cues.sound && !buzzes -> PhoneMessage.VOLUME_AT_ZERO
            restricted -> PhoneMessage.RESTRICTED
            !cues.vibration && !cues.sound -> PhoneMessage.ALL_OFF
            crashed -> PhoneMessage.CRASHED
            else -> null
        }
    }
}

fun readPhone(context: Context, canVibrate: Boolean): PhoneState {
    val interruptions = context.getSystemService(NotificationManager::class.java).currentInterruptionFilter
    val activity = context.getSystemService(ActivityManager::class.java)
    val audio = context.getSystemService(AudioManager::class.java)
    return PhoneState(
        canVibrate = canVibrate,
        vibrationOff = isOff(context, "vibrate_on") || isOff(context, "alarm_vibration_intensity"),
        blocksEverything = interruptions == NotificationManager.INTERRUPTION_FILTER_NONE,
        volumeAtZero = audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 0,
        restricted = Build.VERSION.SDK_INT >= 28 && activity.isBackgroundRestricted,
        crashed = CrashReport.exists(context),
    )
}

/** These settings have no public name and some phones hide them, so "cannot tell" counts as on. */
private fun isOff(context: Context, setting: String): Boolean =
    runCatching { Settings.System.getInt(context.contentResolver, setting, 1) == 0 }.getOrDefault(false)
