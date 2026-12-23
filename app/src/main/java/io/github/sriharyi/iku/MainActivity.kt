package io.github.sriharyi.iku

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sriharyi.iku.ui.DoneScreen
import io.github.sriharyi.iku.ui.IkuTheme
import io.github.sriharyi.iku.ui.PausedScreen
import io.github.sriharyi.iku.ui.ReadyScreen
import io.github.sriharyi.iku.ui.WalkingScreen
import io.github.sriharyi.iku.walk.Buzzer
import io.github.sriharyi.iku.walk.WalkLength
import io.github.sriharyi.iku.walk.WalkService
import io.github.sriharyi.iku.walk.WalkSession
import io.github.sriharyi.iku.walk.WalkState

class MainActivity : ComponentActivity() {
    private val lastLength by lazy { LastLength(this) }
    private val buzzer by lazy { Buzzer(this) }
    private var length by mutableStateOf(WalkLength.STANDARD)
    private var blocker by mutableStateOf<Int?>(null)

    // The walk starts whatever the answer is: a refusal only hides the notification.
    private val askForNotifications = registerForActivityResult(RequestPermission()) {
        WalkService.start(this, length)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        length = lastLength.value

        setContent {
            IkuTheme {
                val state by WalkSession.state.collectAsStateWithLifecycle()
                when (val now = state) {
                    WalkState.Ready -> ReadyScreen(
                        length = length,
                        blocker = blocker,
                        onLength = { length = it; lastLength.value = it },
                        onTry = buzzer::play,
                        onStart = ::startWalk,
                    )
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
                    is WalkState.Done -> DoneScreen(length = now.length, onClose = WalkSession::closeDone)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        blocker = findBlocker(this)
    }

    private fun startWalk() {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val ask = Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED &&
            // True once the walker has said no, so they are not asked again.
            !shouldShowRequestPermissionRationale(permission)
        if (ask) askForNotifications.launch(permission) else WalkService.start(this, length)
    }
}
