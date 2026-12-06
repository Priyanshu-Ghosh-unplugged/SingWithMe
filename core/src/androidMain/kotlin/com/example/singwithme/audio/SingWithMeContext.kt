package com.example.singwithme.audio

import android.content.Context
import java.lang.ref.WeakReference

/**
 * Holder for Android application context to access AudioManager and Bluetooth/Jack services.
 */
object SingWithMeContext {
    private var contextRef: WeakReference<Context>? = null
    var activeController: WeakReference<AudioEngineController>? = null

    fun initialize(context: Context) {
        contextRef = WeakReference(context.applicationContext)
    }

    val context: Context?
        get() = contextRef?.get()

    fun refreshAudioDevices() {
        activeController?.get()?.refreshAudioDevices()
    }
}
