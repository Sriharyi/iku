package io.github.sriharyi.iku.walk

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.sriharyi.iku.iku

/**
 * After the phone restarted or Iku was updated during a walk, asks the walker to carry on. Android does not
 * let an app go back to GPS by itself, so it takes one tap.
 */
class RestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val alreadyBack = WalkSession.state.value != WalkState.Ready
        if (!alreadyBack && context.iku.store.active() != null) Notifications(context).askToCarryOn()
    }
}
