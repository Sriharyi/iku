package io.github.sriharyi.iku.ui

import androidx.annotation.StringRes
import io.github.sriharyi.iku.R

enum class PhoneProblem(@get:StringRes val text: Int, val inIku: Boolean = false) {
    RESTRICTED(R.string.problem_restricted),
    WAS_STOPPED(R.string.problem_was_stopped),
    NO_GPS(R.string.problem_no_gps),
    GPS_NOT_ALLOWED(R.string.problem_gps_not_allowed),
    LOCATION_OFF(R.string.problem_location_off),
    BATTERY_SAVER(R.string.problem_battery_saver),
    VIBRATION_OFF(R.string.problem_vibration_off),
    NO_VIBRATOR(R.string.problem_no_vibrator, inIku = true),
    DO_NOT_DISTURB(R.string.problem_do_not_disturb),
    BOTH_OFF(R.string.problem_both_off, inIku = true),
}
