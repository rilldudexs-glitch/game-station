package com.rilldudexs.gamestation

import android.app.Service
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class FloatingPanelService : Service() {
    private var windowManager: WindowManager? = null
    private var panel: View? = null
    private var params: WindowManager.LayoutParams? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (panel == null) showPanel()
        return START_NOT_STICKY
    }

    private fun showPanel() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), dp(11), dp(13), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.rgb(8, 24, 43))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.rgb(40, 169, 255))
            }
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "GAME STATION  •  FLOAT"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(0, 0, dp(8), 0)
        }
        val close = TextView(this).apply {
            text = "×"
            textSize = 24f
            setTextColor(Color.rgb(120, 190, 235))
            gravity = Gravity.CENTER
            setPadding(dp(9), 0, dp(5), 0)
        }
        header.addView(title, LinearLayout.LayoutParams(0, dp(34), 1f))
        header.addView(close, LinearLayout.LayoutParams(dp(34), dp(34)))
        root.addView(header)
        val hint = TextView(this).apply {
            text = "QUICK LAUNCH"
            setTextColor(Color.rgb(105, 178, 225))
            textSize = 9f
            setPadding(0, dp(7), 0, dp(5))
        }
        root.addView(hint)

        val games = try {
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            packageManager.queryIntentActivities(launcher, 0)
                .filter { it.activityInfo?.applicationInfo?.category == ApplicationInfo.CATEGORY_GAME }
                .filter { it.activityInfo?.packageName != packageName }
                .distinctBy { it.activityInfo.packageName }
                .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
                .take(4)
        } catch (_: Exception) { emptyList() }

        if (games.isEmpty()) {
            root.addView(TextView(this).apply {
                text = "Belum ada game terdeteksi."
                setTextColor(Color.LTGRAY)
                textSize = 11f
                setPadding(0, dp(7), 0, dp(7))
            })
        } else {
            games.forEach { info ->
                val appName = info.loadLabel(packageManager).toString()
                val pkg = info.activityInfo.packageName
                val item = TextView(this).apply {
                    text = "▶   $appName"
                    setTextColor(Color.WHITE)
                    textSize = 12f
                    setPadding(dp(10), dp(10), dp(8), dp(10))
                    background = GradientDrawable().apply {
                        setColor(Color.rgb(17, 48, 76))
                        cornerRadius = dp(10).toFloat()
                    }
                    isClickable = true
                    setOnClickListener {
                        val launch = packageManager.getLaunchIntentForPackage(pkg)
                        if (launch != null) {
                            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            startActivity(launch)
                        } else Toast.makeText(this@FloatingPanelService, "Game tidak bisa dibuka", Toast.LENGTH_SHORT).show()
                    }
                }
                val itemParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) }
                root.addView(item, itemParams)
            }
        }

        val footer = TextView(this).apply {
            text = "DRAG HEADER TO MOVE  •  TAP × TO CLOSE"
            setTextColor(Color.rgb(120, 150, 180))
            textSize = 8f
            setPadding(0, dp(9), 0, 0)
        }
        root.addView(footer)

        params = WindowManager.LayoutParams(
            dp(245), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(12)
            y = dp(110)
        }

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        header.setOnTouchListener { _, event ->
            val lp = params ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = lp.x
                    startY = lp.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = (startX - (event.rawX - touchX)).toInt()
                    lp.y = (startY + (event.rawY - touchY)).toInt()
                    windowManager?.updateViewLayout(root, lp)
                    true
                }
                else -> false
            }
        }
        close.setOnClickListener { stopSelf() }
        panel = root
        try {
            windowManager?.addView(root, params)
        } catch (_: Exception) {
            panel = null
            stopSelf()
        }
    }

    override fun onDestroy() {
        try {
            panel?.let { windowManager?.removeView(it) }
        } catch (_: Exception) { }
        panel = null
        super.onDestroy()
    }
}
