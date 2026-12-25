package com.example.liquidmusic

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Foreground overlay service displaying an animated, touch-transparent RGB border
 * around the screen perimeter. In MUSIC_ONLY mode, it fades in automatically only
 * when a user-selected music app is actively playing, and pauses drawing when idle.
 */
class EdgeService : Service() {

    private lateinit var wm: WindowManager
    private var edge: EdgeOverlayView? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var lastNotificationStatus: String = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        startForegroundSafely(getString(R.string.edge_notif_text))

        if (!canDrawOverlay()) {
            EdgeStateHub.setServiceRunning(false)
            stopSelf()
            return
        }

        // Hydrate persisted config and app filter when started directly.
        serviceScope.launch {
            runCatching {
                val repo = LightingRepository(applicationContext)
                EdgeStateHub.updateConfig(repo.activeConfigFlow.first())
                EdgeStateHub.updateAppFilter(repo.appFilterFlow.first())
            }
        }

        val overlayView = EdgeOverlayView(this)
        edge = overlayView

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        runCatching {
            wm.addView(overlayView, params)
            EdgeStateHub.setServiceRunning(true)
        }.onFailure {
            edge = null
            EdgeStateHub.setServiceRunning(false)
            stopSelf()
            return
        }

        serviceScope.launch {
            combine(
                EdgeStateHub.activeConfig,
                EdgeStateHub.appFilter,
                EdgeStateHub.playingPackages,
            ) { config, filter, playing ->
                Triple(config, filter, playing)
            }.collect { (config, filter, playing) ->
                val shouldShow = filter.shouldShowOverlay(playing)
                val matchedPkg = filter.matchingPlayingPackage(playing)
                val overrideColor = matchedPkg?.let { filter.appCustomColors[it] }
                val effectiveConfig = config.withAppOverride(overrideColor)

                edge?.updateRenderState(
                    newConfig = effectiveConfig,
                    visible = shouldShow,
                )

                val statusText = when {
                    filter.triggerMode == AppTriggerMode.ALWAYS_ON ->
                        getString(R.string.edge_notif_text)
                    matchedPkg != null ->
                        getString(R.string.edge_notif_playing_app, resolveAppName(matchedPkg))
                    else ->
                        getString(R.string.edge_notif_waiting_music)
                }
                updateNotificationIfNeeded(statusText)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        edge?.let { view ->
            runCatching { wm.removeView(view) }
        }
        edge = null
        EdgeStateHub.setServiceRunning(false)
        super.onDestroy()
    }

    private fun canDrawOverlay(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)

    private fun resolveAppName(packageName: String): String {
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(packageName, 0)
            }
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(packageName)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.edge_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.edge_channel_description)
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)
                ?.createNotificationChannel(channel)
        }
    }

    private fun startForegroundSafely(contentText: String) {
        lastNotificationStatus = contentText
        val notification = buildNotification(contentText)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotificationIfNeeded(contentText: String) {
        if (contentText == lastNotificationStatus) return
        lastNotificationStatus = contentText
        runCatching {
            getSystemService(NotificationManager::class.java)
                ?.notify(NOTIFICATION_ID, buildNotification(contentText))
        }
    }

    private fun buildNotification(contentText: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, EdgeService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val stopAction = Notification.Action.Builder(
            null,
            getString(R.string.edge_notif_stop),
            stopPendingIntent,
        ).build()

        return builder
            .setContentTitle(getString(R.string.edge_notif_title))
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_edge_lighting)
            .setContentIntent(openPendingIntent)
            .setOngoing(true)
            .addAction(stopAction)
            .build()
    }

    private class EdgeOverlayView(context: Context) : View(context) {
        private val renderer = EdgeLightingRenderer()
        private var config: LightingConfig = EdgeStateHub.activeConfig.value
        private var shouldRender = true
        private var phaseDegrees = 0f
        private var lastFrameNanos = 0L

        init {
            setLayerType(LAYER_TYPE_SOFTWARE, null)
            visibility = GONE
            alpha = 0f
        }

        fun updateRenderState(newConfig: LightingConfig, visible: Boolean) {
            config = newConfig
            if (visible) {
                shouldRender = true
                if (visibility != VISIBLE) {
                    lastFrameNanos = 0L
                    visibility = VISIBLE
                    animate().cancel()
                    animate().alpha(1f).setDuration(260L).start()
                }
                invalidate()
            } else {
                shouldRender = false
                if (visibility == VISIBLE) {
                    animate().cancel()
                    animate().alpha(0f).setDuration(320L).withEndAction {
                        if (!shouldRender) {
                            visibility = GONE
                        }
                    }.start()
                }
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (!shouldRender && alpha <= 0.01f) return

            val now = System.nanoTime()
            if (lastFrameNanos != 0L) {
                val deltaSeconds = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                phaseDegrees = (phaseDegrees + deltaSeconds * 110f * config.speedMultiplier) % 360f
            }
            lastFrameNanos = now

            renderer.draw(
                canvas = canvas,
                width = width.toFloat(),
                height = height.toFloat(),
                density = resources.displayMetrics.density,
                phaseDegrees = phaseDegrees,
                config = config,
            )

            if (shouldRender || alpha > 0.01f) {
                postInvalidateOnAnimation()
            }
        }
    }

    companion object {
        const val CHANNEL_ID = "edge"
        const val NOTIFICATION_ID = 1
        const val ACTION_STOP = "com.example.liquidmusic.action.STOP_EDGE"

        fun start(context: Context) {
            val intent = Intent(context, EdgeService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, EdgeService::class.java)
            context.stopService(intent)
        }
    }
}
