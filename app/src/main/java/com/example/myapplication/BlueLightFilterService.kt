package com.example.myapplication

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat

class BlueLightFilterService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null

    private var currentIntensity = 25
    private var currentBrightness = 50
    private var isFilterEnabled = false

    companion object {
        private const val CHANNEL_ID = "BlueLightServiceChannel"
        private const val NOTIFICATION_ID = 1
        const val ACTION_UPDATE = "com.example.myapplication.UPDATE_FILTER"
        const val ACTION_TOGGLE = "com.example.myapplication.TOGGLE_FILTER"
        const val ACTION_BRIGHTNESS_UP = "com.example.myapplication.BRIGHTNESS_UP"
        const val ACTION_BRIGHTNESS_DOWN = "com.example.myapplication.BRIGHTNESS_DOWN"
        const val ACTION_INTENSITY_UP = "com.example.myapplication.INTENSITY_UP"
        const val ACTION_INTENSITY_DOWN = "com.example.myapplication.INTENSITY_DOWN"
    }

    private val serviceReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_UPDATE -> {
                    isFilterEnabled = intent.getBooleanExtra("enabled", isFilterEnabled)
                    currentIntensity = intent.getIntExtra("intensity", currentIntensity)
                    currentBrightness = intent.getIntExtra("brightness", currentBrightness)
                    if (isFilterEnabled) applyFilter(currentIntensity, currentBrightness) else removeOverlay()
                    updateNotification()
                }
                ACTION_TOGGLE -> {
                    isFilterEnabled = !isFilterEnabled
                    if (isFilterEnabled) applyFilter(currentIntensity, currentBrightness) else removeOverlay()
                    updateNotification()
                    sendBroadcast(Intent("com.example.myapplication.SYNC_UI").apply {
                        putExtra("enabled", isFilterEnabled)
                    })
                }
                ACTION_BRIGHTNESS_UP -> {
                    currentBrightness = (currentBrightness + 5).coerceAtMost(100)
                    if (isFilterEnabled) applyFilter(currentIntensity, currentBrightness)
                    updateNotification()
                    sendBroadcast(Intent("com.example.myapplication.SYNC_UI").apply {
                        putExtra("brightness", currentBrightness)
                    })
                }
                ACTION_BRIGHTNESS_DOWN -> {
                    currentBrightness = (currentBrightness - 5).coerceAtLeast(0)
                    if (isFilterEnabled) applyFilter(currentIntensity, currentBrightness)
                    updateNotification()
                    sendBroadcast(Intent("com.example.myapplication.SYNC_UI").apply {
                        putExtra("brightness", currentBrightness)
                    })
                }
                ACTION_INTENSITY_UP -> {
                    currentIntensity = (currentIntensity + 5).coerceAtMost(100)
                    if (isFilterEnabled) applyFilter(currentIntensity, currentBrightness)
                    updateNotification()
                    sendBroadcast(Intent("com.example.myapplication.SYNC_UI").apply {
                        putExtra("intensity", currentIntensity)
                    })
                }
                ACTION_INTENSITY_DOWN -> {
                    currentIntensity = (currentIntensity - 5).coerceAtLeast(0)
                    if (isFilterEnabled) applyFilter(currentIntensity, currentBrightness)
                    updateNotification()
                    sendBroadcast(Intent("com.example.myapplication.SYNC_UI").apply {
                        putExtra("intensity", currentIntensity)
                    })
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()

        val filter = IntentFilter().apply {
            addAction(ACTION_UPDATE)
            addAction(ACTION_TOGGLE)
            addAction(ACTION_BRIGHTNESS_UP)
            addAction(ACTION_BRIGHTNESS_DOWN)
            addAction(ACTION_INTENSITY_UP)
            addAction(ACTION_INTENSITY_DOWN)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(serviceReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(serviceReceiver, filter)
        }

        updateNotification()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent != null && intent.hasExtra("enabled")) {
            isFilterEnabled = intent.getBooleanExtra("enabled", isFilterEnabled)
            currentIntensity = intent.getIntExtra("intensity", currentIntensity)
            currentBrightness = intent.getIntExtra("brightness", currentBrightness)
            if (isFilterEnabled) applyFilter(currentIntensity, currentBrightness) else removeOverlay()
            updateNotification()
        }
        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Blue Light Filter Controls",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Controls for Blue Light Filter"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun updateNotification() {
        val remoteViews = RemoteViews(packageName, R.layout.notification_layout)

        remoteViews.setTextViewText(R.id.btn_noti_toggle, if (isFilterEnabled) "ON" else "OFF")
        remoteViews.setTextViewText(R.id.txt_brightness_status, "Dim: $currentBrightness%")
        remoteViews.setTextViewText(R.id.txt_intensity_status, "Filter: $currentIntensity%")

        val toggleIntent = PendingIntent.getBroadcast(this, 0, Intent(ACTION_TOGGLE), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val upIntent = PendingIntent.getBroadcast(this, 1, Intent(ACTION_BRIGHTNESS_UP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val downIntent = PendingIntent.getBroadcast(this, 2, Intent(ACTION_BRIGHTNESS_DOWN), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val iUpIntent = PendingIntent.getBroadcast(this, 3, Intent(ACTION_INTENSITY_UP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val iDownIntent = PendingIntent.getBroadcast(this, 4, Intent(ACTION_INTENSITY_DOWN), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        remoteViews.setOnClickPendingIntent(R.id.btn_noti_toggle, toggleIntent)
        remoteViews.setOnClickPendingIntent(R.id.btn_dim_plus, upIntent)
        remoteViews.setOnClickPendingIntent(R.id.btn_dim_minus, downIntent)
        remoteViews.setOnClickPendingIntent(R.id.btn_intensity_plus, iUpIntent)
        remoteViews.setOnClickPendingIntent(R.id.btn_intensity_minus, iDownIntent)

        val appIntent = Intent(this, MainActivity::class.java)
        val pendingAppIntent = PendingIntent.getActivity(this, 5, appIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setCustomContentView(remoteViews)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setContentIntent(pendingAppIntent)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    private fun applyFilter(intensity: Int, brightness: Int) {
        if (!Settings.canDrawOverlays(this)) return

        if (overlayView == null) {
            overlayView = View(this)
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                params.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }

            try {
                windowManager?.addView(overlayView, params)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        val filterAlpha = (intensity * 1.8).toInt()
        val filterColor = Color.argb(filterAlpha, 255, 120, 0)

        val dimAlpha = ((100 - brightness) * 2.5).toInt()
        val dimColor = Color.argb(dimAlpha, 0, 0, 0)

        val finalColor = blendColors(filterColor, dimColor)
        overlayView?.setBackgroundColor(finalColor)
    }

    private fun blendColors(base: Int, overlay: Int): Int {
        val alphaOverlay = Color.alpha(overlay) / 255f
        val alphaBase = Color.alpha(base) / 255f

        val outAlpha = alphaOverlay + alphaBase * (1 - alphaOverlay)
        if (outAlpha == 0f) return Color.TRANSPARENT

        val r = (Color.red(overlay) * alphaOverlay + Color.red(base) * alphaBase * (1 - alphaOverlay)) / outAlpha
        val g = (Color.green(overlay) * alphaOverlay + Color.green(base) * alphaBase * (1 - alphaOverlay)) / outAlpha
        val b = (Color.blue(overlay) * alphaOverlay + Color.blue(base) * alphaBase * (1 - alphaOverlay)) / outAlpha

        return Color.argb((outAlpha * 255).toInt(), r.toInt(), g.toInt(), b.toInt())
    }

    private fun removeOverlay() {
        if (overlayView != null) {
            try {
                windowManager?.removeView(overlayView)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            overlayView = null
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        removeOverlay()
        try {
            unregisterReceiver(serviceReceiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
