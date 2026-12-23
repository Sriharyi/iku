package app.iku.signaltest

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

/** Throwaway test screen. The real screens replace it once the signals work on the phone. */
class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var player: SignalPlayer
    private lateinit var log: TestLog
    private lateinit var status: TextView
    private lateinit var logView: TextView
    private lateinit var startButtons: List<Button>
    private lateinit var stopButton: Button

    private val refresh = object : Runnable {
        override fun run() {
            val running = SignalService.running
            startButtons.forEach { it.isEnabled = !running }
            stopButton.isEnabled = running
            val state = when {
                running -> "Running. Lock the phone now."
                !log.ended -> "The last test was cut off: the phone stopped the app."
                else -> "Not running."
            }
            // Only on a change, so the log can be selected and copied.
            if (status.text.toString() != state) status.text = state
            val lines = log.text
            if (logView.text.toString() != lines) logView.text = lines
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = SignalPlayer(this)
        log = TestLog(this)

        val pad = (20 * resources.displayMetrics.density).toInt()
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        fun text(value: String, size: Float = 16f) = TextView(this).apply {
            text = value
            textSize = size
            setPadding(0, pad / 2, 0, pad / 4)
            column.addView(this)
        }
        fun button(value: String, onClick: () -> Unit) = Button(this).apply {
            text = value
            isAllCaps = false
            setOnClickListener { onClick() }
            column.addView(this)
        }

        text("Iku signal test", 24f)
        if (!player.hasVibrator) text("This device has no vibration motor.")
        val beep = Switch(this).apply {
            text = "Beep as well as vibrate"
            textSize = 16f
            isChecked = true
            setPadding(0, pad / 2, 0, pad / 2)
            column.addView(this)
        }

        text("Play one now")
        Signal.entries.forEach { signal ->
            button(signal.label) { player.play(signal, beep.isChecked) }
        }

        text("Run on a timer, then lock the phone")
        startButtons = listOf(
            button("Quick test: 7 signals in 2 minutes") {
                SignalService.start(this, rounds = 3, partMs = 20_000, beep = beep.isChecked)
            },
            button("Full test: 11 signals in 30 minutes") {
                SignalService.start(this, rounds = 5, partMs = 180_000, beep = beep.isChecked)
            },
        )
        stopButton = button("Stop") { SignalService.stop(this) }

        status = text("")
        logView = text("", 14f).apply { setTextIsSelectable(true) }

        setContentView(
            ScrollView(this).apply {
                fitsSystemWindows = true
                addView(column)
            },
        )

        if (savedInstanceState == null && Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
        }
    }

    override fun onResume() {
        super.onResume()
        refresh.run()
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        super.onPause()
    }

    override fun onDestroy() {
        player.release()
        super.onDestroy()
    }
}
