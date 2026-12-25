package com.rilldudexs.gamestation

import android.app.Service
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class FloatingPanelService : Service() {
    private var windowManager: WindowManager? = null
    private var panel: View? = null
    private var params: WindowManager.LayoutParams? = null
    private var selectedFilter = "ALL"

    private data class LaunchableApp(val name: String, val packageName: String, val info: ResolveInfo, val isGame: Boolean)

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (panel == null) showPanel()
        return START_NOT_STICKY
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(12).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }

    private fun installedApps(): List<LaunchableApp> {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return try {
            packageManager.queryIntentActivities(launcher, 0).mapNotNull { info ->
                val activity = info.activityInfo ?: return@mapNotNull null
                val pkg = activity.packageName
                if (pkg == packageName) return@mapNotNull null
                LaunchableApp(info.loadLabel(packageManager).toString(), pkg, info,
                    activity.applicationInfo.category == ApplicationInfo.CATEGORY_GAME)
            }.distinctBy { it.packageName }.sortedBy { it.name.lowercase() }
        } catch (_: Exception) { emptyList() }
    }

    private fun showPanel() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(11))
            background = rounded(Color.rgb(8, 24, 43), Color.rgb(40, 169, 255))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "GAME STATION  •  APPS"
            setTextColor(Color.WHITE); textSize = 12f; typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, dp(8), 0)
        }
        val close = TextView(this).apply {
            text = "×"; textSize = 24f; setTextColor(Color.rgb(120, 190, 235))
            gravity = Gravity.CENTER; setPadding(dp(8), 0, dp(4), 0)
        }
        header.addView(title, LinearLayout.LayoutParams(0, dp(34), 1f))
        header.addView(close, LinearLayout.LayoutParams(dp(34), dp(34)))
        root.addView(header)

        val filters = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            setPadding(0, dp(7), 0, dp(8))
        }
        val listHolder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        fun renderList() {
            listHolder.removeAllViews()
            val favorites = getSharedPreferences("game_station", 0)
                .getStringSet("favorites", emptySet())?.toSet() ?: emptySet()
            val all = installedApps()
            val visible = when (selectedFilter) {
                "GAMES" -> all.filter { it.isGame }
                "FAVORITES" -> all.filter { it.packageName in favorites }
                else -> all
            }
            if (visible.isEmpty()) {
                listHolder.addView(TextView(this).apply {
                    text = when (selectedFilter) {
                        "GAMES" -> "Belum ada game terdeteksi."
                        "FAVORITES" -> "Belum ada aplikasi favorit."
                        else -> "Tidak ada aplikasi yang bisa dibuka."
                    }
                    setTextColor(Color.LTGRAY); textSize = 11f
                    setPadding(dp(8), dp(14), dp(8), dp(14))
                })
            } else visible.forEach { app ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    background = rounded(Color.rgb(17, 48, 76))
                    setPadding(dp(9), dp(7), dp(7), dp(7))
                }
                val icon = ImageView(this).apply {
                    try { setImageDrawable(app.info.loadIcon(packageManager)) } catch (_: Exception) {}
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
                row.addView(icon, LinearLayout.LayoutParams(dp(29), dp(29)))
                val name = TextView(this).apply {
                    text = app.name; setTextColor(Color.WHITE); textSize = 11f
                    maxLines = 1; typeface = Typeface.DEFAULT_BOLD
                    setPadding(dp(9), 0, dp(4), 0)
                }
                row.addView(name, LinearLayout.LayoutParams(0, dp(36), 1f))
                val star = TextView(this).apply {
                    text = if (app.packageName in favorites) "★" else "☆"
                    textSize = 20f; gravity = Gravity.CENTER
                    setTextColor(Color.rgb(50, 183, 255)); setPadding(dp(5), 0, dp(5), 0)
                    setOnClickListener {
                        val updated = if (app.packageName in favorites) favorites - app.packageName else favorites + app.packageName
                        getSharedPreferences("game_station", 0).edit().putStringSet("favorites", updated).apply()
                        renderList()
                    }
                }
                row.addView(star, LinearLayout.LayoutParams(dp(30), dp(36)))
                row.setOnClickListener {
                    val launch = packageManager.getLaunchIntentForPackage(app.packageName)
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try { startActivity(launch) } catch (_: Exception) {
                            Toast.makeText(this@FloatingPanelService, "Aplikasi tidak bisa dibuka", Toast.LENGTH_SHORT).show()
                        }
                    } else Toast.makeText(this@FloatingPanelService, "Aplikasi tidak bisa dibuka", Toast.LENGTH_SHORT).show()
                }
                listHolder.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(5) })
            }
        }

        listOf("ALL", "GAMES", "FAVORITES").forEach { filter ->
            val chip = TextView(this).apply {
                text = when (filter) { "ALL" -> "ALL APPS"; "GAMES" -> "GAMES"; else -> "★ SAVED" }
                textSize = 9f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
                setTextColor(if (selectedFilter == filter) Color.WHITE else Color.rgb(145, 168, 194))
                background = if (selectedFilter == filter) rounded(Color.rgb(24, 105, 158)) else rounded(Color.rgb(15, 37, 59))
                setPadding(dp(9), dp(8), dp(9), dp(8))
                setOnClickListener {
                    selectedFilter = filter
                    for (i in 0 until filters.childCount) {
                        val child = filters.getChildAt(i) as TextView
                        val key = when (child.text.toString()) {
                            "ALL APPS" -> "ALL"; "GAMES" -> "GAMES"; else -> "FAVORITES"
                        }
                        child.setTextColor(if (key == selectedFilter) Color.WHITE else Color.rgb(145, 168, 194))
                        child.background = if (key == selectedFilter) rounded(Color.rgb(24, 105, 158)) else rounded(Color.rgb(15, 37, 59))
                    }
                    renderList()
                }
            }
            filters.addView(chip, LinearLayout.LayoutParams(0, dp(31), 1f).apply {
                if (filter != "ALL") marginStart = dp(5)
            })
        }
        root.addView(filters)
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(listHolder) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, dp(300)))
        root.addView(TextView(this).apply {
            text = "TAP APP TO OPEN  •  ☆ TO SAVE  •  DRAG HEADER"
            setTextColor(Color.rgb(120, 150, 180)); textSize = 8f
            setPadding(0, dp(8), 0, 0)
        })
        renderList()

        params = WindowManager.LayoutParams(
            dp(278), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.END; x = dp(12); y = dp(90) }

        var startX = 0; var startY = 0; var touchX = 0f; var touchY = 0f
        header.setOnTouchListener { _, event ->
            val lp = params ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = lp.x; startY = lp.y; touchX = event.rawX; touchY = event.rawY; true
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = (startX - (event.rawX - touchX)).toInt()
                    lp.y = (startY + (event.rawY - touchY)).toInt()
                    windowManager?.updateViewLayout(root, lp); true
                }
                else -> false
            }
        }
        close.setOnClickListener { stopSelf() }
        panel = root
        try { windowManager?.addView(root, params) } catch (_: Exception) {
            panel = null; stopSelf()
        }
    }

    override fun onDestroy() {
        try { panel?.let { windowManager?.removeView(it) } } catch (_: Exception) {}
        panel = null
        super.onDestroy()
    }
}