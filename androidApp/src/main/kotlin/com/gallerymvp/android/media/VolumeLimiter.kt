package com.gallerymvp.android.media

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import kotlin.math.roundToInt

/**
 * Keeps the device media volume at or below a ceiling while the app is on screen.
 *
 * The volume buttons go through [raise] and [lower]. The volume can also change without the
 * activity seeing a key press (a dialog is open, the system volume slider is dragged, headphones
 * with their own volume are connected), so volume changes are observed and clamped as well.
 */
class VolumeLimiter(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    /** Ceiling as a fraction of the device maximum. Null until the settings are loaded. */
    var maxVolume: Float? = null
        set(value) {
            field = value
            clamp()
        }

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = clamp()
    }

    fun start() {
        val filter = IntentFilter().apply {
            addAction(ACTION_VOLUME_CHANGED)
            addAction(ACTION_STREAM_DEVICES_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(volumeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(volumeReceiver, filter)
        }
        clamp()
    }

    fun stop() {
        context.unregisterReceiver(volumeReceiver)
    }

    /** One step up, unless the volume is already at the ceiling. */
    fun raise() {
        val ceiling = ceilingIndex() ?: return
        if (currentIndex() < ceiling) {
            audioManager.adjustStreamVolume(STREAM, AudioManager.ADJUST_RAISE, NO_FLAGS)
        }
        clamp()
    }

    /** One step down. Always allowed. */
    fun lower() {
        audioManager.adjustStreamVolume(STREAM, AudioManager.ADJUST_LOWER, NO_FLAGS)
    }

    private fun clamp() {
        val ceiling = ceilingIndex() ?: return
        if (currentIndex() > ceiling) {
            audioManager.setStreamVolume(STREAM, ceiling, NO_FLAGS)
        }
    }

    private fun currentIndex(): Int = audioManager.getStreamVolume(STREAM)

    private fun ceilingIndex(): Int? =
        maxVolume?.let { (it * audioManager.getStreamMaxVolume(STREAM)).roundToInt() }

    private companion object {
        const val STREAM = AudioManager.STREAM_MUSIC

        // No FLAG_SHOW_UI: the system volume panel links to the phone's sound settings,
        // which would lead the child out of the app.
        const val NO_FLAGS = 0

        // System broadcasts without a public constant in AudioManager.
        const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
        const val ACTION_STREAM_DEVICES_CHANGED = "android.media.STREAM_DEVICES_CHANGED_ACTION"
    }
}
