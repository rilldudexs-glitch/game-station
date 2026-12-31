package com.rilldudexs.gamestation

import android.app.ActivityOptions
import android.app.Service
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.os.Build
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
    private var dock: View? = null
    private var panel: View? = null
    private var dockParams: WindowManager.LayoutParams? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var selectedFilter = "ALL"

    private data class LaunchableApp(val name: String, val packageName: String, val info: ResolveInfo, val isGame: Boolean)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (dock == null && panel == null) showDock()
        return START_NOT_STICKY
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, stroke: Int? = null, radius: Int = 14) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }

    private fun overlayParams(width: Int, height: Int): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            width, height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.END; x = 0; y = dp(180) }

    private fun makeDraggable(
        handle: View,
        getParams: () -> WindowManager.LayoutParams?,
        window: View = handle,
        onTap: (() -> Unit)? = null
    ) {
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false
        handle.setOnTouchListener { _, event ->
            val lp = getParams() ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = lp.x; startY = lp.y
                    touchX = event.rawX; touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - touchX
                    val dy = event.rawY - touchY
                    if (kotlin.math.abs(dx) > dp(5) || kotlin.math.abs(dy) > dp(5)) moved = true
                    lp.x = (startX - dx).toInt().coerceAtLeast(0)
                    lp.y = (startY + dy).toInt().coerceAtLeast(dp(45))
                    try { windowManager?.updateViewLayout(window, lp) } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) onTap?.invoke()
                    true
                }
                else -> true
            }
        }
    }

    private fun showDock() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val handle = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(9), dp(12), dp(9), dp(12))
            background = rounded(Color.rgb(8, 29, 50), Color.rgb(55, 177, 255), 18)
            elevation = dp(8).toFloat()
        }
        val mark = TextView(this).apply {
            text = "GS"
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        handle.addView(mark, LinearLayout.LayoutParams(dp(28), dp(30)))
        dockParams = overlayParams(dp(48), dp(58))
        dock = handle
        try {
            windowManager?.addView(handle, dockParams)
            makeDraggable(handle, { dockParams }) { showPanel() }
        } catch (_: Exception) {
            dock = null
            stopSelf()
        }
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
        if (panel != null) return
        try { dock?.let { windowManager?.removeView(it) } } catch (_: Exception) {}
        dock = null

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
        val collapse = TextView(this).apply {
            text = "−"; textSize = 25f; setTextColor(Color.rgb(120, 190, 235))
            gravity = Gravity.CENTER; setPadding(dp(7), 0, dp(5), 0)
            contentDescription = "Minimize floating app"
        }
        val close = TextView(this).apply {
            text = "×"; textSize = 22f; setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER; setPadding(dp(7), 0, dp(3), 0)
            contentDescription = "Close floating app"
        }
        header.addView(title, LinearLayout.LayoutParams(0, dp(34), 1f))
        header.addView(collapse, LinearLayout.LayoutParams(dp(32), dp(34)))
        header.addView(close, LinearLayout.LayoutParams(dp(30), dp(34)))
        root.addView(header)

        val floatingSupported = packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
        val isXiaomi = Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true) ||
            Build.MANUFACTURER.equals("Redmi", ignoreCase = true)
        val systemStatus = TextView(this).apply {
            text = when {
                floatingSupported && isXiaomi -> "MIUI FLOATING WINDOW  •  READY"
                floatingSupported -> "SYSTEM FREEFORM WINDOW  •  READY"
                isXiaomi -> "MIUI FLOATING WINDOW  •  NOT AVAILABLE ON THIS BUILD"
                else -> "SYSTEM FLOATING WINDOW  •  NOT SUPPORTED"
            }
            setTextColor(if (floatingSupported) Color.rgb(95, 220, 170) else Color.rgb(255, 183, 95))
            textSize = 8f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(2), dp(3), 0, dp(5))
        }
        root.addView(systemStatus)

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
                    background = rounded(Color.rgb(17, 48, 76), radius = 9)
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
                    if (!floatingSupported) {
                        Toast.makeText(
                            this@FloatingPanelService,
                            "Floating window sistem tidak tersedia di versi MIUI/Android ini",
                            Toast.LENGTH_LONG
                        ).show()
                        return@setOnClickListener
                    }
                    val launch = packageManager.getLaunchIntentForPackage(app.packageName)
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try {
                            // Launch through the OS freeform window manager. Never silently
                            // fall back to fullscreen: that is not the requested floating mode.
                            val metrics = resources.displayMetrics
                            val left = (metrics.widthPixels * 0.08f).toInt()
                            val top = (metrics.heightPixels * 0.06f).toInt()
                            val right = (metrics.widthPixels * 0.92f).toInt()
                            val bottom = (metrics.heightPixels * 0.94f).toInt()
                            val bounds = Rect(left, top, right, bottom)
                            val options = ActivityOptions.makeBasic().setLaunchBounds(bounds)
                            startActivity(launch, options.toBundle())
                        } catch (_: Exception) {
                            Toast.makeText(
                                this@FloatingPanelService,
                                "Android menolak mode floating untuk aplikasi ini",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    } else {
                        Toast.makeText(this@FloatingPanelService, "Aplikasi tidak bisa dibuka", Toast.LENGTH_SHORT).show()
                    }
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

        panelParams = overlayParams(dp(278), WindowManager.LayoutParams.WRAP_CONTENT).apply {
            x = dp(10); y = dp(90)
        }
        panel = root
        try {
            windowManager?.addView(root, panelParams)
            makeDraggable(header, { panelParams }, window = root)
        } catch (_: Exception) {
            panel = null
            stopSelf()
        }
        collapse.setOnClickListener { collapseToDock() }
        close.setOnClickListener { stopSelf() }
    }

    private fun collapseToDock() {
        try { panel?.let { windowManager?.removeView(it) } } catch (_: Exception) {}
        panel = null
        panelParams = null
        showDock()
    }

    override fun onDestroy() {
        try { panel?.let { windowManager?.removeView(it) } } catch (_: Exception) {}
        try { dock?.let { windowManager?.removeView(it) } } catch (_: Exception) {}
        panel = null
        dock = null
        super.onDestroy()
    }
}