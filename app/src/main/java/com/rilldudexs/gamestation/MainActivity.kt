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
        Column(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF102D50), Navy, Color(0xFF050D18))))
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("GAME STATION", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("YOUR PLAY SPACE", color = Blue, fontSize = 10.sp, letterSpacing = 3.sp)
                }
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Muted)
            }
            Row(Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Home", "Library", "Favorites").forEach { item ->
                    Surface(
                        color = if (tab == item) Blue.copy(alpha = .18f) else Color.Transparent,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.clickable { tab = item }
                    ) {
                        Text(item, color = if (tab == item) Blue else Muted,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (tab == "Home") {
                Spacer(Modifier.height(22.dp))
                Surface(Modifier.fillMaxWidth().padding(horizontal = 18.dp), shape = RoundedCornerShape(24.dp), color = Panel) {
                    Column(Modifier.background(Brush.linearGradient(listOf(Color(0xFF174B79), Color(0xFF10243D), Color(0xFF0A1728)))).padding(22.dp)) {
                        Text("READY WHEN YOU ARE", color = Blue, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(featured?.name ?: "No games found", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        Text(if (featured != null) "Pick up where the fun starts." else "Install a game and it will appear here.", color = Muted, fontSize = 12.sp)
                        if (featured != null) {
                            Spacer(Modifier.height(18.dp))
                            Button(onClick = { launchGame(context, featured.packageName) },
                                colors = ButtonDefaults.buttonColors(containerColor = Blue), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("PLAY NOW", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(26.dp))
                SectionTitle("Recently added", "${games.size} GAMES")
                GameRail(games.take(12), favorites,
                    onFavorite = { id -> favorites = toggleFavorite(context, favorites, id) },
                    onLaunch = { launchGame(context, it.packageName) })
                Spacer(Modifier.height(24.dp))
                DevicePanel()
            } else {
                Spacer(Modifier.height(22.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                    placeholder = { Text("Search games...", color = Muted) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = Muted) },
                    singleLine = true, shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(18.dp))
                val list = if (tab == "Favorites") filtered.filter { it.packageName in favorites } else filtered
                SectionTitle(if (tab == "Favorites") "Your favorites" else "Game library", "${list.size} ITEMS")
                Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    list.forEach { game ->
                        Surface(color = Panel, shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().clickable { launchGame(context, game.packageName) }) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                GameGlyph(game.name)
                                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                    Text(game.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                                    Text(game.packageName, color = Muted, fontSize = 10.sp)
                                }
                                IconButton(onClick = {
                                    favorites = toggleFavorite(context, favorites, game.packageName)
                                }) {
                                    Icon(if (game.packageName in favorites) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        null, tint = Blue)
                                }
                                Icon(Icons.Default.PlayArrow, null, tint = Blue)
                            }
                        }
                    }
                    if (list.isEmpty()) Text("Nothing here yet.", color = Muted, modifier = Modifier.padding(12.dp))
                }
            }
            Spacer(Modifier.height(26.dp))
            Text("GAME STATION  •  v0.1.0", color = Muted.copy(alpha = .6f), fontSize = 10.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally))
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
