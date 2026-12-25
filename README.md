package com.example.liquidmusic

import android.app.*
import android.content.Intent
import android.graphics.*
import android.os.IBinder
import android.view.*

class EdgeService : Service() {

    private lateinit var wm: WindowManager
    private var edge: View? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()

        val channel = NotificationChannel(
            "edge", "Edge Lighting",
            NotificationManager.IMPORTANCE_LOW
        )

        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)

        val notification = Notification.Builder(this, "edge")
            .setContentTitle("RGB Edge Lighting")
            .setContentText("Lighting is active")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .build()

        startForeground(1, notification)

        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        edge = object : View(this) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            var hue = 0f

            override fun onDraw(canvas: Canvas) {
                val colors = IntArray(7) {
                    Color.HSVToColor(
                        floatArrayOf(
                            (hue + it * 60) % 360,
                            1f, 1f
                        )
                    )
                }

                paint.shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    colors, null, Shader.TileMode.CLAMP
                )

                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 9f

                canvas.drawRoundRect(
                    5f, 5f,
                    width - 5f, height - 5f,
                    28f, 28f, paint
                )

                hue = (hue + 2f) % 360
                postInvalidateOnAnimation()
            }
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        )

        wm.addView(edge, params)
    }

    override fun onDestroy() {
        edge?.let { wm.removeView(it) }
        super.onDestroy()
    }
}
