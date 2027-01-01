package io.github.sriharyi.iku

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.sriharyi.iku.ui.DataScreen
import io.github.sriharyi.iku.ui.DoneScreen
import io.github.sriharyi.iku.ui.FirstOpenScreen
import io.github.sriharyi.iku.ui.HideMessage
import io.github.sriharyi.iku.ui.HomeScreen
import io.github.sriharyi.iku.ui.IkuTheme
import io.github.sriharyi.iku.ui.LogScreen
import io.github.sriharyi.iku.ui.PausedScreen
import io.github.sriharyi.iku.ui.SettingsScreen
import io.github.sriharyi.iku.ui.StyleScreen
import io.github.sriharyi.iku.ui.WEEKS_IN_LOG
import io.github.sriharyi.iku.ui.WalkingScreen
import io.github.sriharyi.iku.walk.CuePlayer
import io.github.sriharyi.iku.walk.WalkLog
import io.github.sriharyi.iku.walk.WalkNotification
import io.github.sriharyi.iku.walk.WalkService
import io.github.sriharyi.iku.walk.WalkSession
import io.github.sriharyi.iku.walk.WalkState
import io.github.sriharyi.iku.walk.weekLines
import io.github.sriharyi.iku.walk.weekOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private const val PRIVACY_POLICY = "https://github.com/Sriharyi/iku/blob/main/PRIVACY.md"

/** The screens to choose from while no walk is on, and where Back goes from each. */
private enum class Page(val back: Page?) {
    HOME(null),
    LOG(HOME),
    SETTINGS(HOME),
    STYLE(SETTINGS),
    DATA(SETTINGS),
}

class MainActivity : ComponentActivity() {
    private val choices by lazy { Choices.of(this) }
    private val log by lazy { WalkLog.of(this) }
    private val thisPhone by lazy { ThisPhone(this) }
    private val player by lazy { CuePlayer(this) }
    private val notification by lazy { WalkNotification(this) }

    private var phone by mutableStateOf(PhoneState())
    private var notificationsOn by mutableStateOf(true)
    private var today by mutableStateOf(LocalDate.now())
    private var firstOpen by mutableStateOf(false)
    private var lastCopy by mutableStateOf<LocalDate?>(null)

    /** What Your data says after a tap. It counts up, so the same words twice are two messages. */
    private var dataMessage by mutableStateOf<Pair<Int, String>?>(null)

    private val askForNotifications = registerForActivityResult(RequestPermission()) { look() }
    private val pickNewFile = registerForActivityResult(CreateDocument("application/json")) { it?.let(::saveCopy) }

    // Some drive apps give the file another type, so any file can be picked and Iku looks inside.
    private val pickFile = registerForActivityResult(OpenDocument()) { it?.let(::restoreCopy) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // The color of the screen runs behind the gesture bar too.
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        firstOpen = Build.VERSION.SDK_INT >= 33 && !notification.allowed && !thisPhone.firstOpenSeen
        lastCopy = thisPhone.lastCopy

        setContent {
            IkuTheme {
                val state by WalkSession.state.collectAsStateWithLifecycle()
                when (val now = state) {
                    WalkState.Ready -> if (firstOpen) FirstOpen() else Pages()
                    is WalkState.Active ->
                        if (now.walk.isPaused) {
                            PausedScreen(
                                walk = now.walk,
                                found = now.found,
                                onResume = { WalkService.resume(this) },
                                onEnd = { WalkService.end(this) },
                            )
                        } else {
                            WalkingScreen(walk = now.walk, onPause = { WalkService.pause(this) })
                        }
                    is WalkState.Done -> {
                        val close = { WalkSession.closeDone(this) }
                        BackHandler(onBack = close)
                        DoneScreen(now, rememberWeek(), onClose = close)
                    }
                }
            }
        }
    }

    @Composable
    private fun FirstOpen() {
        val seen = {
            thisPhone.firstOpenSeen = true
            firstOpen = false
        }
        FirstOpenScreen(
            onAllow = {
                seen()
                askAndroid()
            },
            onLater = seen,
        )
    }

    @Composable
    private fun Pages() {
        var page by rememberSaveable { mutableStateOf(Page.HOME) }
        val back = { page = page.back ?: Page.HOME }
        BackHandler(enabled = page.back != null, onBack = back)
        val walks by log.walks.collectAsStateWithLifecycle()
        val week = rememberWeek()

        when (page) {
            Page.HOME -> {
                LookEverySecond()
                HomeScreen(
                    week = week,
                    isFirstWalk = walks.isEmpty() && week.streak == 0,
                    rounds = choices.rounds,
                    paceMinutes = choices.paceMinutes,
                    first = choices.first,
                    message = phone.message(choices.cues),
                    onMessage = { if (it.staysInIku) page = Page.SETTINGS else act(it) },
                    onRounds = { choices.rounds = it },
                    onLog = { page = Page.LOG },
                    onStart = { WalkService.start(this) },
                    onSettings = { page = Page.SETTINGS },
                )
            }
            Page.LOG -> {
                val results by log.weeks.collectAsStateWithLifecycle()
                LogScreen(
                    week = week,
                    lines = remember(week, results) { weekLines(WEEKS_IN_LOG, walks, results, week.goal, today) },
                    walks = walks,
                    onDelete = log::delete,
                    onUndo = log::add,
                    onBack = back,
                )
            }
            Page.SETTINGS -> {
                LookEverySecond()
                SettingsScreen(
                    choices = choices,
                    player = player,
                    notificationsOn = notificationsOn,
                    volumeAtZero = phone.volumeAtZero,
                    version = remember { version(this) },
                    onNotifications = ::turnOnNotifications,
                    onGoal = {
                        // The weeks that are over keep the goal they had.
                        log.finishWeeks()
                        choices.goal = it
                    },
                    onStyles = { page = Page.STYLE },
                    onData = {
                        dataMessage = null
                        page = Page.DATA
                    },
                    onPrivacy = { open(Intent(Intent.ACTION_VIEW, PRIVACY_POLICY.toUri())) },
                    onBack = back,
                )
            }
            Page.STYLE -> StyleScreen(choices, player, onBack = back)
            Page.DATA -> {
                HideMessage(dataMessage, hasButton = false) { dataMessage = null }
                DataScreen(
                    walks = walks.size,
                    lastCopy = lastCopy,
                    message = dataMessage?.second,
                    onSave = { open { pickNewFile.launch("iku-${LocalDate.now()}.json") } },
                    onRestore = { open { pickFile.launch(arrayOf("*/*")) } },
                    onDelete = ::deleteEverything,
                    onBack = back,
                )
            }
        }
    }

    @Composable
    private fun rememberWeek() = run {
        val walks by log.walks.collectAsStateWithLifecycle()
        val results by log.weeks.collectAsStateWithLifecycle()
        val goal = choices.goal
        remember(walks, results, goal, today) { weekOf(walks, results, goal, today) }
    }

    /** The walker can change the volume or a setting of the phone while they look at Iku. */
    @Composable
    private fun LookEverySecond() = LaunchedEffect(Unit) {
        repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                look()
                delay(1000)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        WalkSession.open(this)
    }

    override fun onResume() {
        super.onResume()
        WalkSession.inFront = true
        look()
        notification.hideDone()
        // The walker may have swiped the timer away. Opening Iku is a sign that they want it back. A walk
        // that was found again has no timer until it goes on.
        val now = WalkSession.state.value
        if (now is WalkState.Active && !now.found) WalkService.opened(this)
    }

    override fun onPause() {
        super.onPause()
        WalkSession.inFront = false
    }

    private fun look() {
        val day = LocalDate.now()
        if (day != today) {
            today = day
            log.finishWeeks()
        }
        phone = readPhone(this, player.canVibrate)
        notificationsOn = notification.allowed
    }

    /** Android shows its question only if it was never asked, or after the first no. */
    private fun turnOnNotifications() {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val canAsk = Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED &&
            (!thisPhone.askedForNotifications || shouldShowRequestPermissionRationale(permission))
        if (canAsk) {
            askAndroid()
        } else {
            open(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
            )
        }
    }

    private fun askAndroid() {
        if (Build.VERSION.SDK_INT < 33) return
        thisPhone.askedForNotifications = true
        askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    /** What a tap on a phone message does, for those that leave Iku. */
    private fun act(message: PhoneMessage) {
        when (message) {
            PhoneMessage.VIBRATION_OFF, PhoneMessage.DO_NOT_DISTURB -> open(Intent(Settings.ACTION_SOUND_SETTINGS))
            PhoneMessage.VOLUME_AT_ZERO -> showVolumeBar()
            PhoneMessage.RESTRICTED ->
                open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()))
            PhoneMessage.CRASHED -> shareCrashReport()
            PhoneMessage.CANNOT_VIBRATE, PhoneMessage.ALL_OFF -> Unit
        }
    }

    /** The same bar that the volume keys show. Nothing gets louder by itself. */
    private fun showVolumeBar() {
        val shown = runCatching {
            getSystemService(AudioManager::class.java)
                .adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
        }.isSuccess
        if (!shown && Build.VERSION.SDK_INT >= 29) open(Intent(Settings.Panel.ACTION_VOLUME))
    }

    private fun shareCrashReport() {
        val report = CrashReport.read(this) ?: return
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, report)
        open(Intent.createChooser(send, null))
        CrashReport.delete(this)
        look()
    }

    private fun open(intent: Intent) = open { startActivity(intent) }

    /** A few phones leave out a settings page, the browser or the file screen. Then nothing happens. */
    private fun open(start: () -> Unit) {
        try {
            start()
        } catch (_: ActivityNotFoundException) {
        } catch (_: SecurityException) {
        }
    }

    private fun saveCopy(file: Uri) {
        val text = Backup(log.walks.value, log.weeks.value, choices.all()).encode()
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) { writeCopy(contentResolver, file, text) }
            if (saved) {
                lastCopy = LocalDate.now()
                thisPhone.lastCopy = lastCopy
            }
            say(getString(if (saved) R.string.copy_saved else R.string.copy_not_saved))
        }
    }

    private fun restoreCopy(file: Uri) {
        lifecycleScope.launch {
            val read = withContext(Dispatchers.IO) { readCopy(contentResolver, file) }
            say(
                when (read) {
                    ReadBackup.NotIku -> getString(R.string.copy_not_iku)
                    ReadBackup.Newer -> getString(R.string.copy_newer)
                    is ReadBackup.Good -> {
                        // A phone that is in use already keeps its own choices.
                        if (log.walks.value.isEmpty()) choices.restore(read.backup.choices)
                        val added = log.restore(read.backup)
                        if (added == 0) {
                            getString(R.string.copy_nothing_new)
                        } else {
                            resources.getQuantityString(R.plurals.walks_restored, added, added)
                        }
                    }
                },
            )
        }
    }

    private fun deleteEverything() {
        log.clear()
        choices.clear()
        thisPhone.clear()
        lastCopy = null
        CrashReport.delete(this)
        say(getString(R.string.everything_deleted))
    }

    private fun say(words: String) {
        dataMessage = (dataMessage?.first ?: 0) + 1 to words
    }
}
