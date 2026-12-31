package com.rilldudexs.gamestation

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.provider.Settings
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Locale

private data class NetworkSnapshot(
    val connected: Boolean = false,
    val transport: String = "Checking…",
    val localIp: String = "—",
    val dns: String = "—",
    val rxRate: Long = 0L,
    val txRate: Long = 0L,
    val tcpLatency: Long? = null,
    val latencyLabel: String = "Testing…"
)

@Composable
fun NetworkBoosterScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var snapshot by remember { mutableStateOf(NetworkSnapshot()) }
    var manualTest by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        var lastManualTest = 0
        var previousRx = TrafficStats.getTotalRxBytes()
        var previousTx = TrafficStats.getTotalTxBytes()
        var previousTime = SystemClock.elapsedRealtime()
        var lastLatencyCheck = 0L
        var lastLatency: Long? = null
        var lastLabel = "Testing…"

        while (true) {
            val now = SystemClock.elapsedRealtime()
            val shouldTest = manualTest != lastManualTest || now - lastLatencyCheck >= 10000L
            val result = withContext(Dispatchers.IO) {
                readNetworkSnapshot(context, previousRx, previousTx, previousTime, shouldTest)
            }
            if (!result.snapshot.connected) {
                lastLatency = null
                lastLabel = "Offline"
                lastLatencyCheck = 0L
            } else if (shouldTest) {
                lastLatency = result.snapshot.tcpLatency
                lastLabel = result.snapshot.latencyLabel
                lastLatencyCheck = now
            }
            snapshot = result.snapshot.copy(tcpLatency = lastLatency, latencyLabel = lastLabel)
            previousRx = result.rxBytes
            previousTx = result.txBytes
            previousTime = now
            lastManualTest = manualTest
            delay(2000L)
        }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NETWORK PERFORMANCE", color = Color(0xFF28A9FF), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Connection center", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Surface(color = Color(0xFF102D50), shape = RoundedCornerShape(30.dp)) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).background(if (snapshot.connected) Color(0xFF43D7A0) else Color(0xFFFF7474), RoundedCornerShape(50)))
                    Spacer(Modifier.width(7.dp))
                    Text(if (snapshot.connected) "CONNECTED" else "OFFLINE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NetworkMetricCard("TCP LATENCY", snapshot.tcpLatency?.let { "$it ms" } ?: snapshot.latencyLabel, Icons.Default.Speed, Modifier.weight(1f))
            NetworkMetricCard("DOWNLOAD", formatNetworkRate(snapshot.rxRate), Icons.Default.Wifi, Modifier.weight(1f))
            NetworkMetricCard("UPLOAD", formatNetworkRate(snapshot.txRate), Icons.Default.Bolt, Modifier.weight(1f))
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(color = Color(0xBB102D50), shape = RoundedCornerShape(15.dp), modifier = Modifier.weight(1.15f)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("CONNECTION INFO", color = Color(0xFF28A9FF), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    NetworkInfoLine("Network", snapshot.transport)
                    NetworkInfoLine("Local IP", snapshot.localIp)
                    NetworkInfoLine("DNS servers", snapshot.dns)
                }
            }
            Surface(color = Color(0xBB102D50), shape = RoundedCornerShape(15.dp), modifier = Modifier.weight(0.85f)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Dns, null, tint = Color(0xFF28A9FF), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("DNS SETTINGS", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("Atur Private DNS melalui pengaturan Android. DNS berbeda tidak selalu membuat ping lebih rendah.", color = Color(0xFF91A8C2), fontSize = 10.sp, lineHeight = 14.sp)
                    Button(
                        onClick = { openNetworkSettings(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF168FE0)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("OPEN DNS / WI-FI", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = { manualTest++ },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF168FE0)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("TEST CONNECTION", fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text("Auto monitor • refresh 2 seconds", color = Color(0xFF91A8C2), fontSize = 10.sp)
        }

        Surface(color = Color(0x772C4660), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                "Latency diukur lewat koneksi TCP ke Cloudflare (1.1.1.1:443), bukan ping ICMP. Traffic rate adalah total trafik perangkat, bukan khusus game. Booster memantau dan membantu memilih DNS; Android tidak mengizinkan aplikasi biasa memprioritaskan trafik game lain.",
                color = Color(0xFFB1C2D4), fontSize = 9.sp, lineHeight = 13.sp, modifier = Modifier.padding(11.dp)
            )
        }
    }
}

@Composable
private fun NetworkMetricCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Surface(color = Color(0xBB102D50), shape = RoundedCornerShape(14.dp), modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = Color(0xFF28A9FF), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(label, color = Color(0xFF91A8C2), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .5.sp)
            }
            Spacer(Modifier.height(7.dp))
            Text(value, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, maxLines = 1)
        }
    }
}

@Composable
private fun NetworkInfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(label, color = Color(0xFF91A8C2), fontSize = 10.sp, modifier = Modifier.width(82.dp))
        Text(value, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 2)
    }
}

private data class NetworkReadResult(
    val snapshot: NetworkSnapshot,
    val rxBytes: Long,
    val txBytes: Long
)

private fun readNetworkSnapshot(
    context: Context,
    previousRx: Long,
    previousTx: Long,
    previousTime: Long,
    testLatency: Boolean
): NetworkReadResult {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = cm.activeNetwork
    val caps = network?.let { cm.getNetworkCapabilities(it) }
    val connected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    val transport = when {
        caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi"
        caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Mobile data"
        caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Ethernet"
        connected -> "Other"
        else -> "No connection"
    }
    val links = network?.let { cm.getLinkProperties(it) }
    val localIp = links?.linkAddresses
        ?.mapNotNull { it.address as? Inet4Address }
        ?.firstOrNull()?.hostAddress ?: "Unavailable"
    val dns = links?.dnsServers?.take(3)?.joinToString(", ") { it.hostAddress ?: "" }?.ifBlank { null } ?: "Unavailable"

    val rx = TrafficStats.getTotalRxBytes()
    val tx = TrafficStats.getTotalTxBytes()
    val elapsed = (SystemClock.elapsedRealtime() - previousTime).coerceAtLeast(1L)
    val rxRate = if (rx >= 0 && previousRx >= 0) (((rx - previousRx).coerceAtLeast(0L) * 1000L) / elapsed) else 0L
    val txRate = if (tx >= 0 && previousTx >= 0) (((tx - previousTx).coerceAtLeast(0L) * 1000L) / elapsed) else 0L

    var latency: Long? = null
    var latencyLabel = if (connected) "Waiting…" else "Offline"
    if (testLatency && connected) {
        val start = SystemClock.elapsedRealtime()
        latency = try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress("1.1.1.1", 443), 1400)
            }
            (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
        } catch (_: Exception) {
            null
        }
        latencyLabel = if (latency == null) "No response" else "TCP test"
    }

    return NetworkReadResult(
        NetworkSnapshot(connected, transport, localIp, dns, rxRate, txRate, latency, latencyLabel),
        rx,
        tx
    )
}

private fun formatNetworkRate(bytesPerSecond: Long): String {
    val kb = bytesPerSecond / 1024.0
    return if (kb >= 1024.0) String.format(Locale.US, "%.1f MB/s", kb / 1024.0)
    else String.format(Locale.US, "%.0f KB/s", kb)
}

private fun openNetworkSettings(context: Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
