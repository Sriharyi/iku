package io.github.sriharyi.iku

import android.app.Application
import android.content.Context
import io.github.sriharyi.iku.data.Choices
import io.github.sriharyi.iku.data.History
import io.github.sriharyi.iku.data.Store

/** Holds the parts that the screens and the services share. */
class IkuApp : Application() {
    val store by lazy { Store(this) }
    val choices by lazy { Choices(this) }
    val history by lazy { History(this, store, choices) }
}

val Context.iku get() = applicationContext as IkuApp
