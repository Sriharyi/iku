package io.github.sriharyi.iku

import android.app.Application
import android.content.Context
import android.os.Build
import java.io.File
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

class IkuApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashReport.writeOnCrash(this)
    }
}

/**
 * Iku has no internet, so it can't tell anyone about a bug. It writes a short report on the phone
 * instead, and the walker decides who gets it.
 */
object CrashReport {
    fun writeOnCrash(context: Context) {
        val android = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                file(context).writeText(report(version(context), error))
            } catch (_: Exception) {
                // No report then, such as when the phone is full.
            }
            // Android still gets to see the crash.
            android?.uncaughtException(thread, error)
        }
    }

    fun exists(context: Context) = file(context).exists()

    fun read(context: Context): String? = runCatching { file(context).readText() }.getOrNull()

    fun delete(context: Context) {
        file(context).delete()
    }

    private fun file(context: Context) = File(context.filesDir, "crash.txt")

    private fun report(version: String, error: Throwable) = """
        |Iku $version
        |${LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)}
        |${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}
        |
        |${whereItWentWrong(error)}
    """.trimMargin()
}

/** The version of the app that is installed, such as 1.3.0. */
fun version(context: Context): String =
    context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

/** The stack trace without the messages of the errors, since those could hold something about a walk. */
internal fun whereItWentWrong(error: Throwable): String =
    generateSequence(error) { it.cause }.take(5).joinToString("\ncaused by ") { one ->
        (listOf(one.javaClass.name) + one.stackTrace.take(40).map { "  at $it" }).joinToString("\n")
    }
