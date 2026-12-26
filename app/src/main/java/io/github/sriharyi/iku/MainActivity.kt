package io.github.sriharyi.iku

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sriharyi.iku.ui.DoneScreen
import io.github.sriharyi.iku.ui.IkuTheme
import io.github.sriharyi.iku.ui.PausedScreen
import io.github.sriharyi.iku.ui.ReadyScreen
import io.github.sriharyi.iku.ui.StyleScreen
import io.github.sriharyi.iku.ui.WalkingScreen
import io.github.sriharyi.iku.walk.Buzzer
import io.github.sriharyi.iku.walk.WalkNotification
import io.github.sriharyi.iku.walk.WalkService
import io.github.sriharyi.iku.walk.WalkSession
import io.github.sriharyi.iku.walk.WalkState

class MainActivity : ComponentActivity() {
    private val choices by lazy { Choices(this) }
    private val buzzer by lazy { Buzzer(this) }
    private var blocker by mutableStateOf<Int?>(null)

    // The walk starts whatever the answer is: a refusal only hides the notification.
    private val askForNotifications = registerForActivityResult(RequestPermission()) {
        startWalkService()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            IkuTheme {
                var choosingStyle by rememberSaveable { mutableStateOf(false) }
                val state by WalkSession.state.collectAsStateWithLifecycle()
                when (val now = state) {
                    WalkState.Ready -> if (choosingStyle) {
                        val close = { choosingStyle = false; buzzer.stop() }
                        BackHandler(onBack = close)
                        StyleScreen(
                            style = choices.style,
                            onStyle = { choices.style = it },
                            onTry = { buzzer.play(it.sample) },
                            onDone = close,
                        )
                    } else {
                        ReadyScreen(
                            length = choices.length,
                            first = choices.first,
                            style = choices.style,
                            blocker = blocker,
                            onLength = { choices.length = it },
                            onFirst = { choices.first = it },
                            onTry = { buzzer.play(choices.style.pattern(it)) },
                            onChangeStyle = { choosingStyle = true },
                            onStart = ::startWalk,
                        )
                    }
                    is WalkState.Active ->
                        if (now.walk.isPaused) {
                            PausedScreen(
                                walk = now.walk,
                                onResume = { WalkService.resume(this) },
                                onEnd = { WalkService.end(this) },
                            )
                        } else {
                            WalkingScreen(walk = now.walk, onPause = { WalkService.pause(this) })
                        }
                    is WalkState.Done -> DoneScreen(walk = now.walk, onClose = WalkSession::closeDone)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        blocker = findBlocker(this)
        // The walker may have swiped the timer away. Opening the app is a sign they want it back.
        (WalkSession.state.value as? WalkState.Active)?.let { WalkNotification(this).update(it.walk) }
    }

    private fun startWalk() {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val ask = Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED &&
            // True once the walker has said no, so they are not asked again.
            !shouldShowRequestPermissionRationale(permission)
        if (ask) askForNotifications.launch(permission) else startWalkService()
    }

    private fun startWalkService() = WalkService.start(this, choices.length, choices.first, choices.style)
}
