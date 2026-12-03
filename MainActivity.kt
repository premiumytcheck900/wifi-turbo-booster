package com.wifiturbo.booster

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.URL
import kotlin.system.measureTimeMillis

private val Bg = Color(0xFF080D12)
private val Panel = Color(0xFF121C24)
private val Neon = Color(0xFF7CFF6B)
private val Muted = Color(0xFF9BAAB5)

class MainActivity : ComponentActivity() {
    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val permissions = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33) permissions.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        permissionLauncher.launch(permissions.toTypedArray())
        setContent { MaterialTheme(colorScheme = darkColorScheme(
            primary = Neon, background = Bg, surface = Panel,
            onBackground = Color.White, onSurface = Color.White
        )) { TurboApp(this) } }
    }
}

@Composable
fun TurboApp(context: Context) {
    var screen by remember { mutableStateOf("Home") }
    var status by remember { mutableStateOf("Ready to analyze your Wi-Fi") }
    var ping by remember { mutableStateOf("--") }
    var signal by remember { mutableStateOf("--") }
    var band by remember { mutableStateOf("--") }
    var link by remember { mutableStateOf("--") }
    var download by remember { mutableStateOf("--") }
    var testing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun wifiInfo() {
        try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val info = wm.connectionInfo
            signal = "${info.rssi} dBm"
            link = "${info.linkSpeed} Mbps"
            band = when {
                info.frequency in 2400..2500 -> "2.4 GHz"
                info.frequency in 4900..5900 -> "5 GHz"
                else -> "Unknown"
            }
            status = if (info.networkId != -1) "Wi-Fi connected" else "Wi-Fi not connected"
        } catch (_: SecurityException) {
            status = "Allow Nearby devices / Location permission to read Wi-Fi details"
        } catch (_: Exception) {
            status = "Could not read Wi-Fi details"
        }
    }

    fun runPing() {
        testing = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val samples = (1..4).map {
                        val start = System.nanoTime()
                        val ok = InetAddress.getByName("1.1.1.1").isReachable(1800)
                        val ms = (System.nanoTime() - start) / 1_000_000
                        if (ok) ms else -1L
                    }.filter { it >= 0 }
                    if (samples.isEmpty()) "No reply" else "${samples.average().toLong()} ms"
                } catch (_: Exception) { "Test failed" }
            }
            ping = result
            testing = false
            status = "Ping test completed (1.1.1.1)"
        }
    }

    fun runDownloadTest() {
        testing = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val bytes = 5_000_000
                    val connection = URL("https://speed.cloudflare.com/__down?bytes=$bytes")
                        .openConnection()
                    connection.connectTimeout = 10000
                    connection.readTimeout = 20000
                    val start = System.nanoTime()
                    var total = 0L
                    connection.getInputStream().use { input ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            total += n
                        }
                    }
                    val seconds = (System.nanoTime() - start) / 1_000_000_000.0
                    if (seconds <= 0) "--" else "%.1f Mbps".format((total * 8.0 / seconds) / 1_000_000.0)
                } catch (_: Exception) { "Test unavailable" }
            }
            download = result
            testing = false
            status = "Download test completed; results vary by server and network"
        }
    }

    Surface(color = Bg, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Wifi, null, tint = Neon, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("WiFi Turbo Booster", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("ADVANCED NETWORK OPTIMIZER", color = Muted, fontSize = 10.sp)
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Home", "Range", "Gaming", "Tools").forEach {
                    FilterChip(selected = screen == it, onClick = { screen = it }, label = { Text(it) })
                }
            }
            LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                item {
                    Spacer(Modifier.height(12.dp))
                    when (screen) {
                        "Home" -> {
                            Text("Network overview", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text(status, color = Muted, modifier = Modifier.padding(top = 5.dp, bottom = 14.dp))
                            MetricCard("Wi-Fi Signal", signal, "Received signal strength")
                            MetricCard("Connected Band", band, "2.4 GHz / 5 GHz")
                            MetricCard("Wi-Fi Link Speed", link, "Phone-to-router link rate, not internet speed")
                            MetricCard("Download Speed", download, "Last measured download test")
                            MetricCard("Ping Test", ping, "Reachability test to 1.1.1.1")
                            Button(onClick = { wifiInfo(); runPing() }, enabled = !testing,
                                colors = ButtonDefaults.buttonColors(containerColor = Neon, contentColor = Bg),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                Text(if (testing) "Testing…" else "ANALYZE NETWORK", fontWeight = FontWeight.Bold)
                            }
                        }
                        "Range" -> {
                            Text("Whole-home Range Optimizer", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                            Text("Walk through each room and refresh signal readings to identify weak areas.", color = Muted, modifier = Modifier.padding(vertical = 10.dp))
                            MetricCard("Current Signal", signal, "RSSI in dBm; closer to 0 is stronger")
                            MetricCard("Current Band", band, "5 GHz is faster nearby; 2.4 GHz often reaches farther")
                            Button(onClick = { wifiInfo() }, modifier = Modifier.fillMaxWidth()) { Text("SCAN CURRENT LOCATION") }
                            Text("Tips", color = Neon, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp))
                            Text("• Place the router high and near the centre of the home.\n• Keep it away from metal, thick walls and appliances.\n• Use 2.4 GHz for distant rooms when 5 GHz is weak.\n• For persistent dead zones, consider a mesh node or access point.", color = Color.White, lineHeight = 24.sp)
                        }
                        "Gaming" -> {
                            Text("Free Fire Gaming Monitor", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                            Text("Measure connection quality before a match. This app does not modify Free Fire or guarantee lower game-server ping.", color = Muted, modifier = Modifier.padding(vertical = 10.dp))
                            MetricCard("Ping to test host", ping, "1.1.1.1 reachability; not Free Fire server ping")
                            MetricCard("Wi-Fi Signal", signal, "Weak signal can cause instability")
                            Button(onClick = { wifiInfo(); runPing() }, enabled = !testing, modifier = Modifier.fillMaxWidth()) { Text("RUN GAMING CONNECTION CHECK") }
                            Text("Gaming tips", color = Neon, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp))
                            Text("• Prefer 5 GHz when near the router and signal is strong.\n• Use 2.4 GHz if walls or distance weaken 5 GHz.\n• Pause large downloads and cloud backups during matches.\n• Avoid VPN unless testing proves its route is better.", color = Color.White, lineHeight = 24.sp)
                        }
                        else -> {
                            Text("Network Tools", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            MetricCard("Download Speed", download, "Measured using a remote test server")
                            Button(onClick = { runDownloadTest() }, enabled = !testing, modifier = Modifier.fillMaxWidth()) { Text("TEST DOWNLOAD SPEED") }
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = { runPing() }, enabled = !testing, modifier = Modifier.fillMaxWidth()) { Text("TEST PING") }
                            Text("DNS settings are managed by Android. Open Settings > Network & Internet > Private DNS to configure a provider.", color = Muted, modifier = Modifier.padding(top = 16.dp))
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text("No fake speed boosts • No root required", color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
fun MetricCard(title: String, value: String, hint: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = Muted, fontSize = 13.sp)
            Text(value, color = Neon, fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp))
            Text(hint, color = Muted, fontSize = 11.sp)
        }
    }
}
