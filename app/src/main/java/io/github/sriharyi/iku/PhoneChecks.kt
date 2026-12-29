package io.github.sriharyi.iku

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import io.github.sriharyi.iku.logic.WalkKind
import io.github.sriharyi.iku.ui.PhoneProblem
import io.github.sriharyi.iku.walk.Buzzer
import io.github.sriharyi.iku.walk.FreeWalkService

/** The first thing found on this phone that would get in the way of the picked walk. Iku only reports it. */
fun findProblem(context: Context): PhoneProblem? {
    val choices = context.iku.choices
    val activity = context.getSystemService(ActivityManager::class.java)
    val restricted = Build.VERSION.SDK_INT >= 28 && activity.isBackgroundRestricted
    val gps = choices.kind == WalkKind.FREE
    val silent = context.getSystemService(NotificationManager::class.java).currentInterruptionFilter ==
        NotificationManager.INTERRUPTION_FILTER_NONE
    return when {
        restricted -> PhoneProblem.RESTRICTED
        choices.wasStopped -> PhoneProblem.WAS_STOPPED
        gps && !FreeWalkService.hasGps(context) -> PhoneProblem.NO_GPS
        gps && !FreeWalkService.hasGpsPermission(context) ->
            PhoneProblem.GPS_NOT_ALLOWED.takeIf { choices.askedLocation }
        gps && !context.getSystemService(LocationManager::class.java).isProviderEnabled(LocationManager.GPS_PROVIDER) ->
            PhoneProblem.LOCATION_OFF
        gps -> PhoneProblem.BATTERY_SAVER.takeIf { saverStopsGps(context) }
        choices.vibration && (isOff(context, "vibrate_on") || isOff(context, "alarm_vibration_intensity")) ->
            PhoneProblem.VIBRATION_OFF
        !choices.sound && !Buzzer(context).canVibrate -> PhoneProblem.NO_VIBRATOR
        silent -> PhoneProblem.DO_NOT_DISTURB
        !choices.vibration && !choices.sound -> PhoneProblem.BOTH_OFF
        else -> null
    }
}

/** Where the walker can fix [problem], or null if that is in Iku's own settings. */
fun settingsFor(context: Context, problem: PhoneProblem): Intent? = when (problem) {
    PhoneProblem.VIBRATION_OFF, PhoneProblem.DO_NOT_DISTURB -> Intent(Settings.ACTION_SOUND_SETTINGS)
    PhoneProblem.LOCATION_OFF, PhoneProblem.NO_GPS -> Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
    PhoneProblem.BATTERY_SAVER -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
    PhoneProblem.RESTRICTED, PhoneProblem.WAS_STOPPED, PhoneProblem.GPS_NOT_ALLOWED -> appSettings(context)
    PhoneProblem.NO_VIBRATOR, PhoneProblem.BOTH_OFF -> null
}

fun appSettings(context: Context) =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))

private fun saverStopsGps(context: Context): Boolean {
    val power = context.getSystemService(PowerManager::class.java)
    if (Build.VERSION.SDK_INT < 28 || !power.isPowerSaveMode) return false
    return power.locationPowerSaveMode in setOf(
        PowerManager.LOCATION_MODE_GPS_DISABLED_WHEN_SCREEN_OFF,
        PowerManager.LOCATION_MODE_ALL_DISABLED_WHEN_SCREEN_OFF,
        PowerManager.LOCATION_MODE_THROTTLE_REQUESTS_WHEN_SCREEN_OFF,
    )
}

/** These settings have no public name and some phones hide them, so "cannot tell" counts as on. */
private fun isOff(context: Context, setting: String): Boolean =
    runCatching { Settings.System.getInt(context.contentResolver, setting, 1) == 0 }.getOrDefault(false)
