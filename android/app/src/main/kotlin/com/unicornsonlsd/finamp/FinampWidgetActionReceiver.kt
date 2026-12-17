package com.unicornsonlsd.finamp

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.PlaybackStateCompat
import com.ryanheise.audioservice.AudioService

/** Routes widget taps to Finamp's existing media session. */
class FinampWidgetActionReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_PLAY_PAUSE = "com.unicornsonlsd.finamp.widget.PLAY_PAUSE"
        const val ACTION_PREVIOUS = "com.unicornsonlsd.finamp.widget.PREVIOUS"
        const val ACTION_NEXT = "com.unicornsonlsd.finamp.widget.NEXT"
        const val ACTION_SHUFFLE = "com.unicornsonlsd.finamp.widget.SHUFFLE"
        const val ACTION_REPEAT = "com.unicornsonlsd.finamp.widget.REPEAT"
        const val ACTION_FAVORITE = "com.unicornsonlsd.finamp.widget.FAVORITE"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        lateinit var browser: MediaBrowserCompat

        val callback = object : MediaBrowserCompat.ConnectionCallback() {
            override fun onConnected() {
                try {
                    val controller = MediaControllerCompat(appContext, browser.sessionToken)
                    val controls = controller.transportControls
                    when (intent.action) {
                        ACTION_PLAY_PAUSE -> {
                            if (controller.playbackState?.state == PlaybackStateCompat.STATE_PLAYING) {
                                controls.pause()
                            } else {
                                controls.play()
                            }
                        }
                        ACTION_PREVIOUS -> controls.skipToPrevious()
                        ACTION_NEXT -> controls.skipToNext()
                        ACTION_SHUFFLE -> controls.sendCustomAction("shuffle", null)
                        ACTION_FAVORITE -> controls.sendCustomAction("toggleFavorite", null)
                        ACTION_REPEAT -> {
                            val current = FinampWidgetProvider.currentRepeatMode(controller.repeatMode)
                            val next = when (current) {
                                PlaybackStateCompat.REPEAT_MODE_NONE -> PlaybackStateCompat.REPEAT_MODE_ALL
                                PlaybackStateCompat.REPEAT_MODE_ALL -> PlaybackStateCompat.REPEAT_MODE_ONE
                                else -> PlaybackStateCompat.REPEAT_MODE_NONE
                            }
                            FinampWidgetProvider.setRepeatModeOptimistically(appContext, next)
                            controls.setRepeatMode(next)
                        }
                    }
                } catch (_: Exception) {
                    // The widget remains usable even if the playback service is unavailable.
                } finally {
                    browser.disconnect()
                    pendingResult.finish()
                }
            }

            override fun onConnectionFailed() {
                pendingResult.finish()
            }
        }

        browser = MediaBrowserCompat(
            appContext,
            ComponentName(appContext, AudioService::class.java),
            callback,
            null
        )
        try {
            browser.connect()
        } catch (_: Exception) {
            pendingResult.finish()
        }
    }
}
