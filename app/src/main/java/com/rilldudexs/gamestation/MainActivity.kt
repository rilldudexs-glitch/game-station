package com.rilldudexs.gamestation

import android.app.ActivityManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.os.StatFs
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF071426)
private val Panel = Color(0xFF10243D)
private val Blue = Color(0xFF28A9FF)
private val Muted = Color(0xFF91A8C2)

private data class GameApp(val name: String, val packageName: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 20, 38)
        window.navigationBarColor = android.graphics.Color.rgb(7, 20, 38)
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
    val filtered = games.filter { it.name.contains(query, ignoreCase = true) }
    val featured = games.firstOrNull()

    MaterialTheme(colorScheme = darkColorScheme(primary = Blue, background = Navy, surface = Panel)) {
        Row(
            Modifier.fillMaxSize()
                .background(Brush.linearGradient(listOf(Color(0xFF102D50), Color(0xFF071426), Color(0xFF040B14))))
        ) {
            // Console-style navigation rail
            Column(
                Modifier.width(154.dp).fillMaxHeight()
                    .background(Color(0xCC061321))
                    .padding(horizontal = 14.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("GS", color = Blue, fontSize = 27.sp, fontWeight = FontWeight.Black)
                Text("GAME\nSTATION", color = Color.White, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(18.dp))
                listOf("Home", "Library", "Favorites").forEach { item ->
                    val selected = tab == item
                    Surface(
                        color = if (selected) Blue.copy(alpha = .20f) else Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable { tab = item }
                    ) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                when (item) {
                                    "Home" -> Icons.Default.Home
                                    "Library" -> Icons.Default.GridView
                                    else -> Icons.Default.Favorite
                                }, null, tint = if (selected) Blue else Muted, modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(item, color = if (selected) Color.White else Muted, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Column(Modifier.fillMaxWidth().background(Color(0xFF0B1D31), RoundedCornerShape(12.dp)).padding(10.dp)) {
                    Icon(Icons.Default.Settings, null, tint = Muted, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.height(5.dp))
                    Text("SYSTEM", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
                    Text("v0.1.0", color = Color.White, fontSize = 11.sp)
                }
            }

            Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 24.dp, vertical = 17.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (tab == "Home") "Good to see you." else tab.uppercase(), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(if (tab == "Home") "Your games, all in one place." else "MANAGE YOUR PLAY SPACE", color = Muted, fontSize = 10.sp, letterSpacing = 1.4.sp)
                    }
                    Surface(color = Color(0xFF10243D), shape = RoundedCornerShape(30.dp)) {
                        Row(Modifier.padding(horizontal = 13.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(7.dp).background(Color(0xFF43D7A0), RoundedCornerShape(50)))
                            Spacer(Modifier.width(8.dp))
                            Text("${games.size} GAMES INSTALLED", color = Muted, fontSize = 10.sp, letterSpacing = .8.sp)
                        }
                    }
                }
                Spacer(Modifier.height(17.dp))

                if (tab == "Home") {
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Featured game hero
                        Surface(Modifier.weight(1.45f).fillMaxHeight(), shape = RoundedCornerShape(22.dp), color = Panel) {
                            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF1766A0), Color(0xFF102D4B), Color(0xFF091727))))) {
                                Box(Modifier.align(Alignment.TopEnd).padding(24.dp).size(150.dp).background(Color.White.copy(alpha = .035f), RoundedCornerShape(30.dp)))
                                Column(Modifier.align(Alignment.BottomStart).padding(25.dp)) {
                                    Text("FEATURED GAME", color = Color(0xFF73CEFF), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                                    Spacer(Modifier.height(7.dp))
                                    Text(featured?.name ?: "No games detected", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black, maxLines = 1)
                                    Text(if (featured != null) "Ready to jump back in?" else "Install a game and it will appear here.", color = Color(0xFFB6CBE0), fontSize = 12.sp)
                                    if (featured != null) {
                                        Spacer(Modifier.height(15.dp))
                                        Button(onClick = { launchGame(context, featured.packageName) }, colors = ButtonDefaults.buttonColors(containerColor = Blue), shape = RoundedCornerShape(10.dp)) {
                                            Icon(Icons.Default.PlayArrow, null)
                                            Spacer(Modifier.width(6.dp))
                                            Text("PLAY NOW", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                        }
                                    }
                                }
                            }
                        }

                        // Quick launch column
                        Column(Modifier.weight(1f).fillMaxHeight()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("QUICK ACCESS", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), letterSpacing = 1.sp)
                                Text("VIEW ALL  ›", color = Blue, fontSize = 9.sp, modifier = Modifier.clickable { tab = "Library" })
                            }
                            Spacer(Modifier.height(10.dp))
                            if (games.isEmpty()) {
                                Box(Modifier.fillMaxSize().background(Color(0x6610243D), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                                    Text("Your library is empty", color = Muted, fontSize = 12.sp)
                                }
                            } else {
                                games.take(3).forEach { game ->
                                    Surface(color = Color(0x9910243D), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = 7.dp).clickable { launchGame(context, game.packageName) }) {
                                        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            GameGlyph(game.name)
                                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                                Text(game.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                                Text("READY TO PLAY", color = Muted, fontSize = 9.sp, letterSpacing = .7.sp)
                                            }
                                            Icon(Icons.Default.PlayArrow, null, tint = Blue)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DevicePanelCompact()
                    }
                } else {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search games...", color = Muted) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = Muted) },
                        singleLine = true, shape = RoundedCornerShape(13.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    val list = if (tab == "Favorites") filtered.filter { it.packageName in favorites } else filtered
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (tab == "Favorites") "Your favorites" else "All games", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("${list.size} ITEMS", color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        list.forEach { game ->
                            Surface(color = Color(0x9910243D), shape = RoundedCornerShape(13.dp), modifier = Modifier.fillMaxWidth().clickable { launchGame(context, game.packageName) }) {
                                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    GameGlyph(game.name)
                                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                        Text(game.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                        Text(game.packageName, color = Muted, fontSize = 9.sp)
                                    }
                                    IconButton(onClick = { favorites = toggleFavorite(context, favorites, game.packageName) }) {
                                        Icon(if (game.packageName in favorites) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = Blue)
                                    }
                                    Icon(Icons.Default.PlayArrow, null, tint = Blue)
                                }
                            }
                        }
                        if (list.isEmpty()) Text("Nothing here yet.", color = Muted, modifier = Modifier.padding(12.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("GAME STATION  •  BUILT FOR PLAY", color = Muted.copy(alpha = .55f), fontSize = 9.sp, modifier = Modifier.align(Alignment.End))
            }
        }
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
private fun GameGlyph(name: String) {
    Box(Modifier.size(54.dp).background(Brush.linearGradient(listOf(Color(0xFF1678B9), Color(0xFF152C4B))), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center) {
        Text(name.take(1).uppercase(), color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black)
    }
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
        GameApp(info.loadLabel(pm).toString(), packageName)
    }.distinctBy { it.packageName }.sortedBy { it.name.lowercase() }
}

private fun launchGame(context: android.content.Context, packageName: String) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
    context.startActivity(intent)
}

private fun toggleFavorite(context: android.content.Context, current: Set<String>, packageName: String): Set<String> {
    val updated = if (packageName in current) current - packageName else current + packageName
    context.getSharedPreferences("game_station", 0).edit().putStringSet("favorites", updated).apply()
    return updated
}
