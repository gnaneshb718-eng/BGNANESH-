package com.example.liquidmusic

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat

/**
 * Listens exclusively to active MediaSession controllers so Liquid Edge knows
 * exactly which music app is actively playing and can light up only for selected apps.
 * Never reads or stores notification message text.
 */
class EdgeMediaListenerService : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val activeControllers = mutableListOf<Pair<MediaController, MediaController.Callback>>()

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            updateControllers(controllers.orEmpty())
        }

    override fun onListenerConnected() {
        super.onListenerConnected()
        EdgeStateHub.setMediaListenerConnected(true)
        attachSessionListener()
    }

    override fun onListenerDisconnected() {
        detachSessionListener()
        EdgeStateHub.setMediaListenerConnected(false)
        EdgeStateHub.updatePlayingPackages(emptySet())
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // Trigger a lightweight session refresh in case a player updates playback state silently.
        refreshActiveSessions()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshActiveSessions()
    }

    override fun onDestroy() {
        detachSessionListener()
        EdgeStateHub.setMediaListenerConnected(false)
        super.onDestroy()
    }

    private fun attachSessionListener() {
        val manager = getSystemService(MediaSessionManager::class.java) ?: return
        sessionManager = manager
        val component = ComponentName(this, EdgeMediaListenerService::class.java)
        runCatching {
            manager.removeOnActiveSessionsChangedListener(sessionsChangedListener)
            manager.addOnActiveSessionsChangedListener(sessionsChangedListener, component, mainHandler)
            updateControllers(manager.getActiveSessions(component))
        }.onFailure {
            EdgeStateHub.updatePlayingPackages(emptySet())
        }
    }

    private fun refreshActiveSessions() {
        val manager = sessionManager ?: return
        val component = ComponentName(this, EdgeMediaListenerService::class.java)
        runCatching {
            updateControllers(manager.getActiveSessions(component))
        }
    }

    private fun detachSessionListener() {
        runCatching {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        }
        clearCallbacks()
        sessionManager = null
    }

    private fun updateControllers(controllers: List<MediaController>) {
        clearCallbacks()
        controllers.forEach { controller ->
            val callback = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    recomputePlayingPackages()
                }

                override fun onSessionDestroyed() {
                    recomputePlayingPackages()
                }
            }
            runCatching {
                controller.registerCallback(callback, mainHandler)
                activeControllers.add(controller to callback)
            }
        }
        recomputePlayingPackages()
    }

    private fun recomputePlayingPackages() {
        val playing = activeControllers
            .asSequence()
            .map { it.first }
            .filter { controller ->
                val state = controller.playbackState?.state
                state == PlaybackState.STATE_PLAYING
            }
            .map { it.packageName }
            .toSet()

        EdgeStateHub.updatePlayingPackages(playing)
    }

    private fun clearCallbacks() {
        activeControllers.forEach { (controller, callback) ->
            runCatching { controller.unregisterCallback(callback) }
        }
        activeControllers.clear()
    }

    companion object {
        fun isEnabled(context: Context): Boolean {
            return runCatching {
                NotificationManagerCompat.getEnabledListenerPackages(context)
                    .contains(context.packageName)
            }.getOrDefault(false)
        }

        fun createSettingsIntent(): Intent =
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
    }
}
