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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sriharyi.iku.ui.DoneScreen
import io.github.sriharyi.iku.ui.EndedEarlyScreen
import io.github.sriharyi.iku.ui.IkuTheme
import io.github.sriharyi.iku.ui.LogScreen
import io.github.sriharyi.iku.ui.PausedScreen
import io.github.sriharyi.iku.ui.ReadyScreen
import io.github.sriharyi.iku.ui.StyleScreen
import io.github.sriharyi.iku.ui.WalkingScreen
import io.github.sriharyi.iku.walk.Buzzer
import io.github.sriharyi.iku.walk.LoggedWalk
import io.github.sriharyi.iku.walk.WalkLog
import io.github.sriharyi.iku.walk.WalkNotification
import io.github.sriharyi.iku.walk.WalkService
import io.github.sriharyi.iku.walk.WalkSession
import io.github.sriharyi.iku.walk.WalkState
import kotlinx.coroutines.launch

/** The screens to choose from while no walk is on. */
private enum class Page { READY, STYLE, LOG }

class MainActivity : ComponentActivity() {
    private val choices by lazy { Choices(this) }
    private val log by lazy { WalkLog.of(this) }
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
                var page by rememberSaveable { mutableStateOf(Page.READY) }
                val state by WalkSession.state.collectAsStateWithLifecycle()
                val walks by log.walks.collectAsStateWithLifecycle()
                val messages = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()

                val delete = { walk: LoggedWalk ->
                    log.delete(walk)
                    // Deleting a second walk replaces the first one's message.
                    messages.currentSnackbarData?.dismiss()
                    scope.launch {
                        val answer = messages.showSnackbar(
                            message = getString(R.string.walk_deleted),
                            actionLabel = getString(R.string.undo),
                            duration = SnackbarDuration.Long,
                        )
                        if (answer == SnackbarResult.ActionPerformed) log.add(walk)
                    }
                    Unit
                }

                when (val now = state) {
                    WalkState.Ready -> when (page) {
                        Page.READY -> ReadyScreen(
                            length = choices.length,
                            first = choices.first,
                            style = choices.style,
                            blocker = blocker,
                            onLength = { choices.length = it },
                            onFirst = { choices.first = it },
                            onTry = { buzzer.play(choices.style.pattern(it)) },
                            onChangeStyle = { page = Page.STYLE },
                            onLog = { page = Page.LOG },
                            onStart = {
                                messages.currentSnackbarData?.dismiss()
                                startWalk()
                            },
                        )
                        Page.STYLE -> {
                            val close = { page = Page.READY; buzzer.stop() }
                            BackHandler(onBack = close)
                            StyleScreen(
                                style = choices.style,
                                onStyle = { choices.style = it },
                                onTry = { buzzer.play(it.sample) },
                                onDone = close,
                            )
                        }
                        Page.LOG -> {
                            val close = { page = Page.READY }
                            BackHandler(onBack = close)
                            LogScreen(walks = walks, onDelete = delete, onDone = close)
                        }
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
                    is WalkState.Done ->
                        if (now.logged.endedEarly) {
                            EndedEarlyScreen(
                                logged = now.logged,
                                onKeep = WalkSession::closeDone,
                                onDelete = {
                                    WalkSession.closeDone()
                                    delete(now.logged)
                                },
                            )
                        } else {
                            DoneScreen(walk = now.walk, onClose = WalkSession::closeDone)
                        }
                }

                // Above the main button, so Undo is never where Start walking was a moment ago.
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(bottom = 88.dp),
                ) {
                    SnackbarHost(messages)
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
