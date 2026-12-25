package com.rilldudexs.gamestation

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * A lightweight Game Station app-picker that can be kept above other apps using Android PiP.
 * PiP cannot host another app's Activity UI; rows launch apps normally while this panel remains
 * the PiP activity where Android permits it.
 */
class PipPanelActivity : Activity() {
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            Toast.makeText(this, "Picture-in-Picture membutuhkan Android 8 atau lebih baru", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.rgb(8, 24, 43))
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.rgb(40, 169, 255))
            }
        }
        val header = TextView(this).apply {
            text = "GAME STATION  •  PiP"
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(0, 0, 0, dp(7))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        root.addView(header)

        val hint = TextView(this).apply {
            text = "Pilih aplikasi • panel tetap mini"
            setTextColor(Color.rgb(145, 168, 194))
            textSize = 10f
            setPadding(0, 0, 0, dp(8))
        }
        root.addView(hint)

        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(list)
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val appsIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(appsIntent, 0)
            .filter { it.activityInfo?.packageName != packageName }
            .distinctBy { it.activityInfo?.packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
            .take(80)

        apps.forEach { info ->
            val activityInfo = info.activityInfo ?: return@forEach
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(7), dp(6), dp(7), dp(6))
                background = GradientDrawable().apply {
                    setColor(Color.rgb(17, 48, 76))
                    cornerRadius = dp(8).toFloat()
                }
                isClickable = true
                isFocusable = true
            }
            val icon = ImageView(this).apply {
                try { setImageDrawable(info.loadIcon(packageManager)) } catch (_: Exception) {}
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            row.addView(icon, LinearLayout.LayoutParams(dp(27), dp(27)))
            val label = TextView(this).apply {
                text = info.loadLabel(packageManager).toString()
                setTextColor(Color.WHITE)
                textSize = 11f
                maxLines = 1
                setPadding(dp(9), 0, 0, 0)
            }
            row.addView(label, LinearLayout.LayoutParams(0, dp(34), 1f))
            row.addView(TextView(this).apply {
                text = "OPEN"
                setTextColor(Color.rgb(120, 205, 255))
                textSize = 9f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            })
            row.setOnClickListener {
                val launch = packageManager.getLaunchIntentForPackage(activityInfo.packageName)
                if (launch == null) {
                    Toast.makeText(this, "Aplikasi tidak bisa dibuka", Toast.LENGTH_SHORT).show()
                } else {
                    try {
                        enterPictureInPictureMode(
                            PictureInPictureParams.Builder()
                                .setAspectRatio(Rational(16, 9))
                                .build()
                        )
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(launch)
                    } catch (_: Exception) {
                        Toast.makeText(this, "PiP tidak tersedia atau ditolak sistem", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            list.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(5) })
        }

        setContentView(root)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                setPictureInPictureParams(
                    PictureInPictureParams.Builder()
                        .setAspectRatio(Rational(16, 9))
                        .build()
                )
            } catch (_: Exception) {}
        }
    }

    override fun onBackPressed() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode) {
            finish()
        } else {
            super.onBackPressed()
        }
    }
}
