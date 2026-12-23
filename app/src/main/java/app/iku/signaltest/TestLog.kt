package app.iku.signaltest

import android.content.Context

/** Saved on disk after every signal, so the evidence survives if the phone kills the app. */
class TestLog(context: Context) {
    private val prefs = context.getSharedPreferences("log", Context.MODE_PRIVATE)

    val text: String get() = prefs.getString("text", "").orEmpty()
    val ended: Boolean get() = prefs.getBoolean("ended", true)

    fun begin(line: String) {
        prefs.edit().putString("text", line).putBoolean("ended", false).commit()
    }

    fun add(line: String) {
        prefs.edit().putString("text", "$text\n$line").commit()
    }

    fun end(line: String) {
        prefs.edit().putString("text", "$text\n$line").putBoolean("ended", true).commit()
    }
}
