package io.github.sriharyi.iku

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sriharyi.iku.logic.BuzzStyle
import io.github.sriharyi.iku.logic.Pace
import io.github.sriharyi.iku.logic.Route
import io.github.sriharyi.iku.logic.SavedWalk
import io.github.sriharyi.iku.logic.WalkKind
import io.github.sriharyi.iku.ui.DetailScreen
import io.github.sriharyi.iku.ui.DoneScreen
import io.github.sriharyi.iku.ui.FreeScreen
import io.github.sriharyi.iku.ui.HomeScreen
import io.github.sriharyi.iku.ui.IkuTheme
import io.github.sriharyi.iku.ui.IntervalScreen
import io.github.sriharyi.iku.ui.LocationScreen
import io.github.sriharyi.iku.ui.LogScreen
import io.github.sriharyi.iku.ui.MessageBar
import io.github.sriharyi.iku.ui.PhoneProblem
import io.github.sriharyi.iku.ui.SettingsScreen
import io.github.sriharyi.iku.ui.colors
import io.github.sriharyi.iku.walk.FreeWalkService
import io.github.sriharyi.iku.walk.Notice
import io.github.sriharyi.iku.walk.Notifications
import io.github.sriharyi.iku.walk.Signals
import io.github.sriharyi.iku.walk.WalkService
import io.github.sriharyi.iku.walk.WalkSession
import io.github.sriharyi.iku.walk.WalkState
import io.github.sriharyi.iku.walk.bringBackWalk
import kotlinx.coroutines.delay

/** The screens to choose from while no walk is on. */
private enum class Page { HOME, LOG, DETAIL, SETTINGS, LOCATION }

private class Deleted(val walk: SavedWalk, val route: Route)

class MainActivity : ComponentActivity() {
    private val choices by lazy { iku.choices }
    private val history by lazy { iku.history }
    private val signals by lazy { Signals(this, choices) }
    private var problem by mutableStateOf<PhoneProblem?>(null)
    private var page by mutableStateOf(Page.HOME)
    private var locationBlocked by mutableStateOf(false)

    // The walk starts whatever the answer is: a refusal only hides the notification.
    private val askForNotifications = registerForActivityResult(RequestPermission()) { startWalk() }

    private val askForLocation = registerForActivityResult(RequestMultiplePermissions()) {
        when {
            FreeWalkService.hasGpsPermission(this) -> {
                page = Page.HOME
                start()
            }
            // Android no longer shows its question, so the only way left is the phone's settings.
            !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) -> locationBlocked = true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        page = savedInstanceState?.getString("page")?.let(Page::valueOf)?.takeIf { it != Page.DETAIL } ?: Page.HOME
        enableEdgeToEdge()
        setContent { IkuTheme { Content() } }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("page", page.name)
    }

    @Composable
    private fun Content() {
        val state by WalkSession.state.collectAsStateWithLifecycle()
        val saved by history.state.collectAsStateWithLifecycle()
        val notice by WalkSession.notice.collectAsStateWithLifecycle()
        var deleted by remember { mutableStateOf<Deleted?>(null) }
        var openId by rememberSaveable { mutableStateOf<String?>(null) }
        val weeks = history.weeks(saved)

        val slowOrDark = (state as? WalkState.Interval)?.walk?.takeIf { !it.isPaused }
            ?.let { it.progress(android.os.SystemClock.elapsedRealtime()).pace == Pace.SLOW } ?: false
        val lightIcons = colors.isDark || slowOrDark
        SideEffect {
            WindowCompat.getInsetsController(window, window.decorView).run {
                isAppearanceLightStatusBars = !lightIcons
                isAppearanceLightNavigationBars = !lightIcons
            }
        }

        val delete = { walk: SavedWalk ->
            deleted = Deleted(walk, history.delete(walk))
            page = Page.LOG
        }
        when (val now = state) {
            is WalkState.Interval -> IntervalScreen(
                now.walk,
                onPause = { WalkService.pause(this) },
                onResume = { WalkService.resume(this) },
                onEnd = { WalkService.end(this) },
            )
            is WalkState.Free -> FreeScreen(now) { FreeWalkService.finish(this, it) }
            is WalkState.Done -> {
                val close = { page = Page.HOME; WalkSession.closeDone() }
                BackHandler(onBack = close)
                val route = remember(now) { iku.store.route(now.walk.id) }
                DoneScreen(now, route, weeks, choices, close)
            }
            WalkState.Ready -> {
                val home = { page = Page.HOME; signals.stop(); problem = findProblem(this) }
                BackHandler(page != Page.HOME) { if (page == Page.DETAIL) page = Page.LOG else home() }
                when (page) {
                    Page.HOME -> {
                        LaunchedEffect(choices.kind) { problem = findProblem(this@MainActivity) }
                        HomeScreen(
                            choices, weeks, problem,
                            onProblem = { problem?.let(::fix) },
                            onLog = { page = Page.LOG },
                            onSettings = { page = Page.SETTINGS },
                            onStart = ::start,
                        )
                    }
                    Page.LOG -> LogScreen(saved.walks, weeks, { openId = it.id; page = Page.DETAIL }, delete, home)
                    Page.DETAIL -> {
                        val walk = saved.walks.find { it.id == openId }
                        if (walk == null) {
                            LaunchedEffect(Unit) { page = Page.LOG }
                        } else {
                            val route = remember(walk.id) { iku.store.route(walk.id) }
                            DetailScreen(walk, route, { delete(walk) }, { page = Page.LOG })
                        }
                    }
                    Page.SETTINGS -> SettingsScreen(
                        choices,
                        styles = BuzzStyle.entries.filter { !it.needsStrength || signals.buzzer.hasStrength },
                        style = signals.style,
                        onGoal = history::changeGoal,
                        onTry = signals::play,
                        onPrivacy = { open(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY))) },
                        onBack = home,
                    )
                    Page.LOCATION -> LocationScreen(
                        locationBlocked,
                        onAllow = {
                            if (locationBlocked) open(appSettings(this)) else askForLocation.launch(LOCATION)
                        },
                        onWithout = {
                            page = Page.HOME
                            choices.askedLocation = true
                            start()
                        },
                        onBack = home,
                    )
                }
            }
        }

        val text = deleted?.let { R.string.walk_deleted } ?: when (notice) {
            Notice.TOO_SHORT -> R.string.too_short
            Notice.NOT_SAVED -> R.string.not_saved
            null -> null
        }
        LaunchedEffect(deleted, notice) {
            delay(6_000)
            deleted = null
            WalkSession.notice.value = null
        }
        if (text != null) {
            // Above the main button, so nobody taps Undo when they mean to start.
            Box(
                Modifier.fillMaxSize().safeDrawingPadding().padding(start = 16.dp, end = 16.dp, bottom = 100.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                MessageBar(getString(text), if (deleted != null) getString(R.string.undo) else null, {
                    deleted?.let { history.restore(it.walk, it.route) }
                    deleted = null
                })
            }
        }
    }

    override fun onStart() {
        super.onStart()
        bringBackWalk(this)
        Notifications(this).cancel(Notifications.REMINDER)
        history.refresh()
    }

    override fun onResume() {
        super.onResume()
        problem = findProblem(this)
        locationBlocked = locationBlocked && !FreeWalkService.hasGpsPermission(this)
    }

    private fun start() {
        val free = choices.kind == WalkKind.FREE
        if (free && !choices.askedLocation && FreeWalkService.hasGps(this) && !FreeWalkService.hasGpsPermission(this)) {
            page = Page.LOCATION
            return
        }
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val ask = Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED &&
            // True once the walker has said no, so they are not asked again.
            !shouldShowRequestPermissionRationale(permission)
        if (ask) askForNotifications.launch(permission) else startWalk()
    }

    private fun startWalk() {
        signals.stop()
        if (choices.kind == WalkKind.FREE) FreeWalkService.start(this, gps = true) else WalkService.start(this)
    }

    private fun fix(problem: PhoneProblem) {
        if (problem == PhoneProblem.WAS_STOPPED) choices.wasStopped = false
        settingsFor(this, problem)?.let(::open) ?: run { page = Page.SETTINGS }
    }

    private fun open(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // This phone has no such screen, and there is nothing else to offer.
        }
    }

    private companion object {
        const val PRIVACY = "https://github.com/Sriharyi/iku/blob/main/PRIVACY.md"
        val LOCATION = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    }
}
