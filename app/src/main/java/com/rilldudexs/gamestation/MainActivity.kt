package com.rilldudexs.gamestation

import android.app.ActivityManager
import android.provider.Settings
import android.net.Uri
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.StatFs
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF10110F)
private val Panel = Color(0xFF1B1D19)
private val Blue = Color(0xFFD7FF4A)
private val Muted = Color(0xFF96998D)

private data class GameApp(val name: String, val packageName: String, val icon: Drawable, val hero: Drawable)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(16, 17, 15)
        window.navigationBarColor = android.graphics.Color.rgb(16, 17, 15)
        setContent { GameStationApp() }
    }
}

@Composable
private fun GameStationApp() {
    val context = LocalContext.current
    val pm = context.packageManager
    val games = remember { loadGames(pm, context.packageName) }
    var tab by remember { mutableStateOf("Home") }
    var favorites by remember { mutableStateOf(context.getSharedPreferences("game_station", 0).getStringSet("favorites", emptySet())?.toSet() ?: emptySet()) }
    var query by remember { mutableStateOf("") }
    val prefs = remember { context.getSharedPreferences("game_station", 0) }
    var sfxEnabled by remember { mutableStateOf(prefs.getBoolean("sfx_enabled", true)) }
    var showBackground by remember { mutableStateOf(prefs.getBoolean("show_background", true)) }
    var showDeviceInfo by remember { mutableStateOf(prefs.getBoolean("show_device_info", true)) }
    var selectedGame by remember { mutableStateOf(games.firstOrNull()) }
    val featured = selectedGame ?: games.firstOrNull()
    val filtered = games.filter { it.name.contains(query, ignoreCase = true) }
    val tabs = listOf("Home", "Library", "Favorites", "Booster", "Network", "Settings")

    BackHandler(enabled = tab != "Home") {
        playUiSfx(context, sfxEnabled, "back")
        tab = "Home"
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Blue, background = Navy, surface = Panel)) {
        Box(Modifier.fillMaxSize()) {
            if (showBackground) DynamicBackground() else Box(Modifier.fillMaxSize().background(Navy))
            Row(Modifier.fillMaxSize()) {
                // Desktop-inspired navigation rail.
                Column(
                    Modifier.width(76.dp).fillMaxHeight()
                        .background(Color(0xCC10120F))
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.size(34.dp).background(Blue), contentAlignment = Alignment.Center) {
                        Text("G", color = Navy, fontSize = 21.sp, fontWeight = FontWeight.Black)
                    }
                    Spacer(Modifier.height(7.dp))
                    Text("STATION", color = Muted, fontSize = 7.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    Spacer(Modifier.height(22.dp))
                    val navIcons = listOf(Icons.Default.Home, Icons.Default.Apps, Icons.Default.Favorite, Icons.Default.Speed, Icons.Default.Wifi, Icons.Default.Settings)
                    tabs.forEachIndexed { index, item ->
                        val active = tab == item
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                .background(if (active) Color(0x332D351F) else Color.Transparent, RoundedCornerShape(3.dp))
                                .clickable { playUiSfx(context, sfxEnabled, "nav"); tab = item }
                                .padding(vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(navIcons[index], contentDescription = item, tint = if (active) Blue else Muted, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.height(4.dp))
                            Text(item.uppercase(), color = if (active) Color.White else Muted, fontSize = 7.sp, fontWeight = if (active) FontWeight.Black else FontWeight.Medium, letterSpacing = .3.sp)
                            if (active) {
                                Spacer(Modifier.height(4.dp))
                                Box(Modifier.width(18.dp).height(2.dp).background(Blue))
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Text("01", color = Blue, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    Text("SYSTEM", color = Muted, fontSize = 6.sp, letterSpacing = 1.sp)
                }
                Column(Modifier.weight(1f).fillMaxHeight().padding(start = 20.dp, end = 22.dp, top = 12.dp, bottom = 9.dp)) {
                    // Desktop command bar / system status.
                    Row(Modifier.fillMaxWidth().height(38.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("GAME STATION", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.7.sp)
                            Text("CONSOLE INTERFACE  /  ${tab.uppercase()}", color = Muted, fontSize = 7.sp, letterSpacing = 1.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        if (showDeviceInfo) {
                            val manager = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as ActivityManager
                            val memory = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
                            Text("${memory.availMem / (1024 * 1024)} MB RAM", color = Muted, fontSize = 8.sp)
                            Spacer(Modifier.width(10.dp))
                        }
                        Icon(Icons.Default.Wifi, null, tint = Blue, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(9.dp))
                        Icon(Icons.Default.BatteryFull, null, tint = Muted, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(9.dp))
                        Box(Modifier.size(5.dp).background(Blue))
                    }
                    Spacer(Modifier.height(10.dp))

                if (tab == "Home") {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        if (featured != null) {
                            Image(
                                bitmap = remember(featured.packageName) { drawableToBitmap(featured.hero).asImageBitmap() },
                                contentDescription = featured.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                alpha = .10f
                            )
                        }
                        Column(Modifier.fillMaxSize()) {
                            Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).padding(end = 18.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.width(24.dp).height(2.dp).background(Blue))
                                        Spacer(Modifier.width(8.dp))
                                        Text("YOUR PLAY SPACE     /     HOME", color = Blue, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.6.sp)
                                    }
                                    Spacer(Modifier.height(13.dp))
                                    Text(featured?.name ?: "NO GAMES FOUND", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black, maxLines = 1)
                                    Spacer(Modifier.height(5.dp))
                                    Text(if (featured != null) "SELECTED TITLE   •   READY TO LAUNCH" else "Install a game and it will appear in your library.", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
                                    Spacer(Modifier.height(18.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (featured != null) {
                                            Button(
                                                onClick = { launchGame(context, featured.packageName) },
                                                colors = ButtonDefaults.buttonColors(containerColor = Blue, contentColor = Navy),
                                                shape = RoundedCornerShape(2.dp),
                                                contentPadding = PaddingValues(horizontal = 19.dp, vertical = 9.dp)
                                            ) {
                                                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(17.dp))
                                                Spacer(Modifier.width(5.dp))
                                                Text("PLAY NOW", fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            OutlinedButton(
                                                onClick = { favorites = toggleFavorite(context, favorites, featured.packageName) },
                                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = .35f)),
                                                shape = RoundedCornerShape(2.dp),
                                                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp)
                                            ) {
                                                Icon(if (featured.packageName in favorites) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = if (featured.packageName in favorites) Blue else Color.White, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(5.dp))
                                                Text(if (featured.packageName in favorites) "IN COLLECTION" else "ADD TO COLLECTION", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                                if (featured != null) {
                                    Box(Modifier.width(220.dp).fillMaxHeight(.82f), contentAlignment = Alignment.Center) {
                                        Box(Modifier.fillMaxSize().background(Blue.copy(alpha = .08f)))
                                        Image(
                                            bitmap = remember(featured.packageName + "_hero") { drawableToBitmap(featured.hero).asImageBitmap() },
                                            contentDescription = null,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize().padding(17.dp)
                                        )
                                        Text("01", color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Black, modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp))
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("COLLECTION", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.8.sp)
                                Spacer(Modifier.width(9.dp))
                                Text("/  ${games.size.toString().padStart(2, '0')} TITLES", color = Muted, fontSize = 9.sp)
                                Spacer(Modifier.weight(1f))
                                Text("OPEN LIBRARY  ↗", color = Blue, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { tab = "Library" })
                            }
                            Spacer(Modifier.height(9.dp))
                            if (games.isEmpty()) {
                                Box(Modifier.fillMaxWidth().height(105.dp).background(Panel), contentAlignment = Alignment.Center) {
                                    Text("YOUR COLLECTION IS EMPTY", color = Muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
                                }
                            } else {
                                LazyRow(
                                    contentPadding = PaddingValues(bottom = 5.dp, end = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth().height(112.dp)
                                ) {
                                    items(games, key = { it.packageName }) { game ->
                                        val active = featured?.packageName == game.packageName
                                        Column(
                                            Modifier.width(112.dp).fillMaxHeight()
                                                .clickable { selectedGame = game; playUiSfx(context, sfxEnabled, "select") }
                                        ) {
                                            Box(Modifier.fillMaxWidth().weight(1f).background(if (active) Blue else Color(0xFF292C25))) {
                                                Image(
                                                    bitmap = remember(game.packageName) { drawableToBitmap(game.hero).asImageBitmap() },
                                                    contentDescription = game.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                    alpha = if (active) .82f else .48f
                                                )
                                                if (active) Box(Modifier.fillMaxSize().padding(3.dp).background(Color.Transparent, RoundedCornerShape(0.dp)).then(Modifier))
                                                Image(bitmap = remember(game.packageName + "_icon") { drawableToBitmap(game.icon).asImageBitmap() }, contentDescription = null, modifier = Modifier.size(27.dp).align(Alignment.Center))
                                                if (active) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Blue))
                                            }
                                            Spacer(Modifier.height(5.dp))
                                            Text(game.name.uppercase(), color = if (active) Blue else Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }                } else if (tab == "Booster") {
                    Column(Modifier.weight(1f)) {
                        Text("PERFORMANCE", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light)
                        Spacer(Modifier.height(12.dp))
                        BoosterScreen(
                            onOpenStorage = { openSystemScreen(context, Settings.ACTION_INTERNAL_STORAGE_SETTINGS) },
                            onOpenApps = { openSystemScreen(context, Settings.ACTION_APPLICATION_SETTINGS) },
                            onOpenBattery = { openSystemScreen(context, Settings.ACTION_BATTERY_SAVER_SETTINGS) }
                        )
                    }
                } else if (tab == "Network") {
                    Column(Modifier.weight(1f)) {
                        Text("NETWORK", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light)
                        Spacer(Modifier.height(12.dp))
                        NetworkBoosterScreen()
                    }
                } else if (tab == "Settings") {
                    Column(Modifier.weight(1f)) {
                        Text("SYSTEM SETTINGS", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light)
                        Spacer(Modifier.height(12.dp))
                        SettingsScreen(
                            showBackground, { showBackground = it; prefs.edit().putBoolean("show_background", it).apply() },
                            showDeviceInfo, { showDeviceInfo = it; prefs.edit().putBoolean("show_device_info", it).apply() },
                            sfxEnabled, { sfxEnabled = it; prefs.edit().putBoolean("sfx_enabled", it).apply(); if (it) playUiSfx(context, true, "select") },
                            {
                                playUiSfx(context, sfxEnabled, "select")
                                context.startActivity(Intent(context, PipPanelActivity::class.java))
                            }
                        )
                    }
                } else {
                    Column(Modifier.weight(1f)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (tab == "Favorites") "FAVORITES" else "GAME LIBRARY", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light)
                                Text("Select a title to feature it on your dashboard.", color = Muted, fontSize = 10.sp)
                            }
                            OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.width(220.dp), placeholder = { Text("Search games", fontSize = 11.sp) }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, shape = RoundedCornerShape(5.dp))
                        }
                        Spacer(Modifier.height(14.dp))
                        val list = if (tab == "Favorites") filtered.filter { it.packageName in favorites } else filtered
                        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            list.forEach { game ->
                                Surface(color = Color(0xAA10243D), shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth().clickable { selectedGame = game; tab = "Home"; playUiSfx(context, sfxEnabled, "select") }) {
                                    Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                        GameGlyph(game)
                                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                            Text(game.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                            Text(game.packageName, color = Muted, fontSize = 9.sp)
                                        }
                                        IconButton(onClick = { favorites = toggleFavorite(context, favorites, game.packageName) }) {
                                            Icon(if (game.packageName in favorites) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = Blue)
                                        }
                                        IconButton(onClick = { launchGame(context, game.packageName) }) { Icon(Icons.Default.PlayArrow, null, tint = Color.White) }
                                    }
                                }
                            }
                            if (list.isEmpty()) Text("No titles found.", color = Muted, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text("GS / SYSTEM INTERFACE     •     BUILT FOR PLAY", color = Muted.copy(alpha = .55f), fontSize = 7.sp, letterSpacing = 1.sp, modifier = Modifier.align(Alignment.End))
                }
            }
        }
    }
}

@Composable
private fun BoosterScreen(onOpenStorage: () -> Unit, onOpenApps: () -> Unit, onOpenBattery: () -> Unit) {
    val context = LocalContext.current
    val manager = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as ActivityManager
    val memory = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
    val stat = StatFs(Environment.getDataDirectory().absolutePath)
    val freeGb = stat.availableBytes / (1024.0 * 1024 * 1024)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = Color(0xBB102D50), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text("DEVICE PERFORMANCE", color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(8.dp))
                Text("RAM tersedia", color = Muted, fontSize = 11.sp)
                Text(String.format("%.0f MB", memory.availMem / (1024.0 * 1024)), color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
                Text("Dari ${memory.totalMem / (1024 * 1024)} MB total RAM", color = Muted, fontSize = 10.sp)
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(progress = { (1f - memory.availMem.toFloat() / memory.totalMem.toFloat()).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(6.dp), color = Blue, trackColor = Color(0xFF29415A))
                Spacer(Modifier.height(10.dp))
                Text("Penyimpanan kosong: ${String.format("%.1f", freeGb)} GB", color = Color.White, fontSize = 12.sp)
            }
        }
        Text("QUICK TOOLS", color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        BoosterAction("Storage Manager", "Buka pengaturan penyimpanan Android", Icons.Default.Storage, onOpenStorage)
        BoosterAction("App Manager", "Kelola aplikasi dan penggunaan ruang", Icons.Default.Apps, onOpenApps)
        BoosterAction("Battery & Performance", "Buka pengaturan baterai perangkat", Icons.Default.BatteryChargingFull, onOpenBattery)
        Surface(color = Color(0x882C4660), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Text("Android mengatur RAM secara otomatis. Game Station memantau memori dan membuka alat sistem; tidak memaksa menutup proses atau menjanjikan tambahan FPS.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp, modifier = Modifier.padding(13.dp))
        }
    }
}

@Composable
private fun BoosterAction(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(color = Color(0xAA10243D), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Blue, modifier = Modifier.size(25.dp))
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Muted, fontSize = 10.sp)
            }
            Icon(Icons.Default.ChevronRight, null, tint = Muted)
        }
    }
}

@Composable
private fun SettingsScreen(showBackground: Boolean, onBackgroundChange: (Boolean) -> Unit, showDeviceInfo: Boolean, onDeviceInfoChange: (Boolean) -> Unit, sfxEnabled: Boolean, onSfxChange: (Boolean) -> Unit, onPipClick: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("PERSONALIZATION", color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        SettingsToggle("Dynamic background", "Gelombang biru ala PS4 di dashboard.", showBackground, onBackgroundChange)
        SettingsToggle("Device information", "Tampilkan informasi RAM dan penyimpanan di Home.", showDeviceInfo, onDeviceInfoChange)
        Text("AUDIO", color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        SettingsToggle("Interface sound effects", "Suara pendek saat memilih menu.", sfxEnabled, onSfxChange)
        Text("PICTURE-IN-PICTURE", color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        BoosterAction("Start PiP App Panel", "Buka panel mini Game Station di atas aplikasi lain.", Icons.Default.PictureInPictureAlt, onPipClick)
        Text("PiP menampilkan panel Game Station. Aplikasi lain hanya bisa tampil dalam PiP jika aplikasi tersebut menyediakan dukungan PiP sendiri.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
        Text("ABOUT", color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Surface(color = Color(0xAA10243D), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(15.dp)) {
                Text("GAME STATION", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Version 0.1.0 • Android 9+", color = Muted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun SettingsToggle(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Surface(color = Color(0xAA10243D), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 10.dp)) {
                Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(description, color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

private fun openSystemScreen(context: android.content.Context, action: String) {
    try {
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        context.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

private fun playUiSfx(context: android.content.Context, enabled: Boolean, action: String = "nav") {
    if (!enabled) return
    try {
        val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 42)
        val handler = Handler(Looper.getMainLooper())
        when (action) {
            "select" -> {
                tone.startTone(ToneGenerator.TONE_PROP_PROMPT, 85)
                handler.postDelayed({ tone.release() }, 130)
            }
            "back" -> {
                tone.startTone(ToneGenerator.TONE_PROP_NACK, 75)
                handler.postDelayed({ tone.release() }, 120)
            }
            "launch" -> {
                tone.startTone(ToneGenerator.TONE_PROP_PROMPT, 95)
                handler.postDelayed({
                    tone.startTone(ToneGenerator.TONE_PROP_ACK, 105)
                    handler.postDelayed({ tone.release() }, 140)
                }, 105)
            }
            else -> {
                tone.startTone(ToneGenerator.TONE_PROP_ACK, 48)
                handler.postDelayed({ tone.release() }, 90)
            }
        }
    } catch (_: Exception) { }
}

@Composable
private fun DynamicBackground() {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF102F55), Color(0xFF081A30), Color(0xFF030A14)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x5531A9FF), Color(0x00218BFF)),
                center = Offset(w * .78f, h * .18f),
                radius = w * .48f
            ),
            radius = w * .48f,
            center = Offset(w * .78f, h * .18f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x33265CBA), Color(0x00265CBA)),
                center = Offset(w * .18f, h * .92f),
                radius = w * .55f
            ),
            radius = w * .55f,
            center = Offset(w * .18f, h * .92f)
        )
        val upperWave = Path().apply {
            moveTo(w * .34f, h)
            cubicTo(w * .48f, h * .58f, w * .70f, h * .78f, w, h * .30f)
            lineTo(w, h * .58f)
            cubicTo(w * .73f, h * .96f, w * .52f, h * .72f, w * .34f, h)
            close()
        }
        drawPath(
            upperWave,
            Brush.linearGradient(
                listOf(Color(0x222B9FEA), Color(0x083B72C5), Color.Transparent),
                start = Offset(w * .45f, h * .55f),
                end = Offset(w, h)
            )
        )
        val lowerWave = Path().apply {
            moveTo(0f, h * .72f)
            cubicTo(w * .25f, h * .48f, w * .43f, h * .88f, w * .70f, h * .70f)
            cubicTo(w * .83f, h * .62f, w * .92f, h * .55f, w, h * .50f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            lowerWave,
            Brush.linearGradient(
                listOf(Color(0x102A8ED0), Color(0x26306EAD), Color(0x083C8BCB)),
                start = Offset(0f, h * .62f),
                end = Offset(w, h)
            )
        )
        // Subtle static light trails; intentionally no particle animation to keep low-end devices smooth.
        val trail = Path().apply {
            moveTo(w * .42f, h * .04f)
            cubicTo(w * .58f, h * .30f, w * .76f, h * .24f, w, h * .08f)
        }
        drawPath(
            trail,
            color = Color(0x183AAFFF),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
        )
    }
}

@Composable
private fun DevicePanelCompact() {
    val context = LocalContext.current
    val manager = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as ActivityManager
    val memory = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
    val stat = StatFs(Environment.getDataDirectory().absolutePath)
    val freeGb = stat.availableBytes / (1024.0 * 1024 * 1024)
    Surface(color = Color(0x9910243D), shape = RoundedCornerShape(13.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 15.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Memory, null, tint = Blue, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(9.dp))
            Text("DEVICE", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            Text("RAM  ${memory.totalMem / (1024 * 1024)} MB", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(18.dp))
            Text("FREE  ${String.format("%.1f", freeGb)} GB", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SectionTitle(title: String, trailing: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text(trailing, color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun GameGlyph(game: GameApp) {
    val bitmap = remember(game.packageName) { drawableToBitmap(game.icon).asImageBitmap() }
    Surface(color = Color(0xFF152C4B), shape = RoundedCornerShape(13.dp), modifier = Modifier.size(54.dp)) {
        Image(bitmap = bitmap, contentDescription = game.name, contentScale = ContentScale.Fit, modifier = Modifier.padding(5.dp))
    }
}

private fun drawableToBitmap(drawable: Drawable): Bitmap {
    val width = drawable.intrinsicWidth.coerceAtLeast(1).coerceAtMost(256)
    val height = drawable.intrinsicHeight.coerceAtLeast(1).coerceAtMost(256)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    drawable.setBounds(0, 0, width, height)
    drawable.draw(canvas)
    return bitmap
}

@Composable
private fun GameRail(games: List<GameApp>, favorites: Set<String>, onFavorite: (String) -> Unit, onLaunch: (GameApp) -> Unit) {
    if (games.isEmpty()) {
        Text("No launchable games detected yet.", color = Muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
    } else {
        LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(games, key = { it.packageName }) { game ->
                Surface(color = Panel, shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.width(148.dp).clickable { onLaunch(game) }) {
                    Column(Modifier.padding(12.dp)) {
                        Box(Modifier.fillMaxWidth().height(92.dp)
                            .background(Brush.linearGradient(listOf(Color(0xFF1B6FA7), Color(0xFF14243A))), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center) {
                            Text(game.name.take(1).uppercase(), color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Black)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(game.name, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("OPEN GAME", color = Blue, fontSize = 9.sp, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onFavorite(game.packageName) }, modifier = Modifier.size(28.dp)) {
                                Icon(if (game.packageName in favorites) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    null, tint = Blue, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DevicePanel() {
    val context = LocalContext.current
    val manager = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as ActivityManager
    val memory = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
    val stat = StatFs(Environment.getDataDirectory().absolutePath)
    val freeGb = stat.availableBytes / (1024.0 * 1024 * 1024)
    Surface(color = Panel.copy(alpha = .85f), shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("DEVICE STATUS", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DeviceStat("RAM TOTAL", "${memory.totalMem / (1024 * 1024)} MB", Modifier.weight(1f))
                DeviceStat("STORAGE FREE", String.format("%.1f GB", freeGb), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DeviceStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Color(0xFF0A1A2D), RoundedCornerShape(12.dp)).padding(12.dp)) {
        Text(label, color = Muted, fontSize = 9.sp)
        Text(value, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

private fun loadGames(pm: PackageManager, ownPackage: String): List<GameApp> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0).mapNotNull { info ->
        val packageName = info.activityInfo?.packageName ?: return@mapNotNull null
        if (packageName == ownPackage) return@mapNotNull null
        val appInfo = info.activityInfo.applicationInfo
        if (appInfo.category != ApplicationInfo.CATEGORY_GAME) return@mapNotNull null
        GameApp(info.loadLabel(pm).toString(), packageName, info.loadIcon(pm), pm.getApplicationBanner(appInfo) ?: info.loadIcon(pm))
    }.distinctBy { it.packageName }.sortedBy { it.name.lowercase() }
}

private fun launchGame(context: android.content.Context, packageName: String) {
    val sfxEnabled = context.getSharedPreferences("game_station", 0).getBoolean("sfx_enabled", true)
    playUiSfx(context, sfxEnabled, "launch")
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
    context.startActivity(intent)
}

private fun toggleFavorite(context: android.content.Context, current: Set<String>, packageName: String): Set<String> {
    val updated = if (packageName in current) current - packageName else current + packageName
    context.getSharedPreferences("game_station", 0).edit().putStringSet("favorites", updated).apply()
    return updated
}
