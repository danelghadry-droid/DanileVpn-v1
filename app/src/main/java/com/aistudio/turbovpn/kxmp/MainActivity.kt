package com.aistudio.turbovpn.kxmp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class VpnServer(
    val name: String,
    val protocol: String,
    val pingMs: Int,
    val loadPct: Int,
    val favorite: Boolean = false,
    val special: Boolean = false,
    val config: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DaniVpnApp() }
    }
}

@Composable
fun DaniVpnApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) {
        context.getSharedPreferences("danivpn_v2_prefs", Context.MODE_PRIVATE)
    }

    val bgTop = Color(0xFF0E1418)
    val bgBottom = Color(0xFF070A0D)
    val cardBg = Color(0xFF151D23)
    val borderSilver = Color(0xFF3A4A54)
    val accentCyan = Color(0xFF67E8F9)
    val accentGreen = Color(0xFF22C55E)
    val silverText = Color(0xFFE5EDF2)
    val mutedText = Color(0xFF94A3B8)

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var isConnected by rememberSaveable { mutableStateOf(true) }
    var isConnecting by remember { mutableStateOf(false) }
    var elapsedSec by rememberSaveable { mutableIntStateOf(11682) }

    var killSwitch by rememberSaveable { mutableStateOf(true) }
    var splitTunneling by rememberSaveable { mutableStateOf(false) }
    var doubleVpn by rememberSaveable { mutableStateOf(true) }
    var adBlock by rememberSaveable { mutableStateOf(true) }
    var dnsLeakProtect by rememberSaveable { mutableStateOf(true) }
    var stealthMode by rememberSaveable { mutableStateOf(false) }
    var activeProtocol by rememberSaveable { mutableStateOf("WireGuard Ultra") }

    var downloadMbps by remember { mutableStateOf(184.2f) }
    var uploadMbps by remember { mutableStateOf(92.6f) }
    var jitterMs by remember { mutableIntStateOf(2) }
    var packetLoss by remember { mutableStateOf(0.0f) }

    var servers by remember {
        mutableStateOf(
            listOf(
                VpnServer("Germany - Frankfurt #4", "WireGuard", 18, 28, true, false, "wg://de4.danivpn.io:51820"),
                VpnServer("Germany - Frankfurt #1", "VLESS", 18, 24, true, true, "vless://de1.danivpn.io:443"),
                VpnServer("Netherlands - Amsterdam", "WireGuard", 26, 31, false, false, "wg://nl1.danivpn.io:51820"),
                VpnServer("United Kingdom - London", "Trojan", 32, 40, false, true, "trojan://uk1.danivpn.io:443"),
                VpnServer("United States - New York", "Shadowsocks", 88, 18, false, false, "ss://us1.danivpn.io:8388"),
                VpnServer("Switzerland - Zurich", "VLESS", 22, 15, true, true, "vless://ch1.danivpn.io:443"),
                VpnServer("Singapore - SG Premium", "V2Ray", 145, 52, false, true, "vmess://sg1.danivpn.io:443")
            )
        )
    }
    var selectedServerIdx by rememberSaveable { mutableIntStateOf(0) }
    val currentServer = servers[selectedServerIdx]

    var showImportDialog by remember { mutableStateOf(false) }
    var importText by rememberSaveable { mutableStateOf("") }
    var diagMessage by remember { mutableStateOf("Ready for diagnostics") }

    LaunchedEffect(isConnected) {
        while (isConnected) {
            delay(1000L)
            elapsedSec += 1
        }
    }

    fun runSpeedTest() {
        scope.launch {
            diagMessage = "Running speed test..."
            delay(500L)
            downloadMbps = Random.nextInt(140, 290) + Random.nextInt(0, 9) / 10f
            uploadMbps = Random.nextInt(70, 150) + Random.nextInt(0, 9) / 10f
            jitterMs = Random.nextInt(1, 7)
            packetLoss = if (Random.nextInt(10) == 0) 0.1f else 0.0f
            diagMessage = "Speed test complete: ${downloadMbps} Mbps down"
        }
    }

    fun pingAllNodes() {
        scope.launch {
            diagMessage = "Pinging all nodes..."
            delay(400L)
            servers = servers.map { it.copy(pingMs = Random.nextInt(12, 160)) }
            diagMessage = "Ping updated for ${servers.size} nodes"
        }
    }

    fun toggleConnection() {
        if (isConnecting) return
        if (isConnected) {
            isConnected = false
            elapsedSec = 0
        } else {
            scope.launch {
                isConnecting = true
                delay(650L)
                isConnecting = false
                isConnected = true
            }
        }
    }

    val hh = (elapsedSec / 3600).toString().padStart(2, '0')
    val mm = ((elapsedSec % 3600) / 60).toString().padStart(2, '0')
    val ss = (elapsedSec % 60).toString().padStart(2, '0')

    Scaffold(
        containerColor = bgBottom,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0C1115)) {
                val items = listOf(
                    Triple(0, "Home", Icons.Default.Home),
                    Triple(1, "Servers", Icons.Default.Storage),
                    Triple(2, "Tools", Icons.Default.Speed),
                    Triple(3, "Settings", Icons.Default.Settings)
                )
                items.forEach { (idx, label, icon) ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = accentCyan,
                            selectedTextColor = accentCyan,
                            unselectedIconColor = mutedText,
                            unselectedTextColor = mutedText,
                            indicatorColor = Color(0xFF1B2932)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
                .padding(innerPadding)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Shield, contentDescription = null, tint = silverText)
                                    Spacer(Modifier.width(8.dp))
                                    Text("DaniVpn", color = silverText, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    Spacer(Modifier.width(6.dp))
                                    Surface(color = Color(0xFF26333D), shape = RoundedCornerShape(6.dp)) {
                                        Text("PRO", color = accentCyan, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconButton(onClick = { showImportDialog = true }) {
                                        Icon(Icons.Default.QrCodeScanner, contentDescription = "Import", tint = silverText)
                                    }
                                    IconButton(onClick = { showImportDialog = true }) {
                                        Icon(Icons.Default.Add, contentDescription = "Add", tint = silverText)
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                color = cardBg,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, borderSilver, RoundedCornerShape(14.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                Modifier.size(8.dp).clip(CircleShape)
                                                    .background(if (isConnected) accentGreen else mutedText)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                if (isConnecting) "CONNECTING..." else if (isConnected) "CONNECTED • SECURE PROTOCOL" else "DISCONNECTED",
                                                color = if (isConnected) accentGreen else mutedText,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            "IP: 85.203.118.42 • $activeProtocol",
                                            color = mutedText,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Text("$hh:$mm:$ss", color = silverText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                            }
                        }

                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(180.dp)
                                        .clip(CircleShape)
                                        .clickable { toggleConnection() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(Modifier.fillMaxSize()) {
                                        val r = size.minDimension / 2f
                                        drawCircle(
                                            color = if (isConnected) accentCyan.copy(alpha = 0.25f) else borderSilver.copy(alpha = 0.35f),
                                            radius = r - 6f,
                                            style = Stroke(width = 3f)
                                        )
                                        for (i in 0 until 36) {
                                            val angle = Math.toRadians((i * 10).toDouble())
                                            val inner = r - if (i % 3 == 0) 22f else 14f
                                            val p1 = Offset(center.x + (cos(angle) * inner).toFloat(), center.y + (sin(angle) * inner).toFloat())
                                            val p2 = Offset(center.x + (cos(angle) * (r - 8f)).toFloat(), center.y + (sin(angle) * (r - 8f)).toFloat())
                                            drawLine(silverText.copy(alpha = 0.45f), p1, p2, strokeWidth = 2f)
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF222D36),
                                        modifier = Modifier.size(110.dp).border(2.dp, silverText.copy(alpha = 0.6f), CircleShape)
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                            Icon(Icons.Default.Security, contentDescription = null, tint = silverText, modifier = Modifier.size(34.dp))
                                            Text("DaniVpn", color = silverText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    if (isConnected) "TAP TO DISCONNECT" else "TAP TO CONNECT",
                                    color = silverText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    if (isConnected) "PROTECTION ACTIVE" else "SHIELD STANDBY",
                                    color = mutedText,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    color = cardBg,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1.6f).border(1.dp, borderSilver, RoundedCornerShape(12.dp))
                                        .clickable { selectedTab = 1 }
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(currentServer.name, color = silverText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text("Ping: ${currentServer.pingMs} ms • Load: ${currentServer.loadPct}%", color = mutedText, fontSize = 11.sp)
                                    }
                                }
                                Surface(
                                    color = cardBg,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(0.7f).border(1.dp, borderSilver, RoundedCornerShape(12.dp))
                                        .clickable { runSpeedTest() }
                                ) {
                                    Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Default.Speed, contentDescription = null, tint = accentCyan)
                                        Text("Speed", color = silverText, fontSize = 11.sp)
                                    }
                                }
                                Surface(
                                    color = cardBg,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(0.7f).border(1.dp, borderSilver, RoundedCornerShape(12.dp))
                                        .clickable { pingAllNodes() }
                                ) {
                                    Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Default.NetworkPing, contentDescription = null, tint = accentCyan)
                                        Text("Ping", color = silverText, fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                GraphCard("Download: $downloadMbps Mbps", listOf(0.3f, 0.6f, 0.45f, 0.85f, 0.7f, 0.9f), cardBg, borderSilver, accentCyan, Modifier.weight(1f))
                                GraphCard("Upload: $uploadMbps Mbps", listOf(0.2f, 0.4f, 0.35f, 0.55f, 0.48f, 0.65f), cardBg, borderSilver, silverText, Modifier.weight(1f))
                            }
                        }

                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                QuickToggleTile("Kill Switch", killSwitch, { killSwitch = it }, cardBg, borderSilver, accentCyan, Modifier.weight(1f))
                                QuickToggleTile("Split", splitTunneling, { splitTunneling = it }, cardBg, borderSilver, accentCyan, Modifier.weight(1f))
                                QuickToggleTile("Double VPN", doubleVpn, { doubleVpn = it }, cardBg, borderSilver, accentCyan, Modifier.weight(1f))
                                QuickToggleTile("Ad Block", adBlock, { adBlock = it }, cardBg, borderSilver, accentCyan, Modifier.weight(1f))
                            }
                        }
                    }
                }

                1 -> {
                    var query by rememberSaveable { mutableStateOf("") }
                    var filter by rememberSaveable { mutableStateOf("All") }
                    val filtered = servers.filter { s ->
                        (query.isBlank() || s.name.contains(query, true) || s.protocol.contains(query, true)) &&
                            when (filter) {
                                "Fav" -> s.favorite
                                "Low" -> s.pingMs <= 35
                                "Special" -> s.special
                                else -> true
                            }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Servers & Nodes", color = silverText, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search country, node or protocol...", color = mutedText, fontSize = 12.sp) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("All", "Fav", "Low", "Special").forEach { tag ->
                                FilterChip(
                                    selected = filter == tag,
                                    onClick = { filter = tag },
                                    label = { Text(tag, fontSize = 11.sp) }
                                )
                            }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            itemsIndexed(filtered) { _, node ->
                                val realIdx = servers.indexOf(node)
                                Surface(
                                    color = if (realIdx == selectedServerIdx) Color(0xFF1C2B36) else cardBg,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                        .border(1.dp, if (realIdx == selectedServerIdx) accentCyan else borderSilver, RoundedCornerShape(12.dp))
                                        .clickable {
                                            if (realIdx >= 0) selectedServerIdx = realIdx
                                            selectedTab = 0
                                        }
                                ) {
                                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text(node.name, color = silverText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                            Text("${node.protocol} • Load ${node.loadPct}%", color = mutedText, fontSize = 11.sp)
                                        }
                                        Text("${node.pingMs} ms", color = accentGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val best = servers.indices.minByOrNull { servers[it].pingMs } ?: 0
                                    selectedServerIdx = best
                                    selectedTab = 0
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Auto-Select Fastest", fontSize = 12.sp) }
                            OutlinedButton(onClick = { showImportDialog = true }, modifier = Modifier.weight(1f)) {
                                Text("Import Config", fontSize = 12.sp)
                            }
                        }
                    }
                }

                2 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Speed & Network Diagnostics", color = silverText, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Surface(color = cardBg, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().border(1.dp, borderSilver, RoundedCornerShape(16.dp))) {
                            Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$downloadMbps Mbps", color = accentCyan, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                                Text("EXCELLENT CONNECTION", color = accentGreen, fontSize = 11.sp)
                                Spacer(Modifier.height(10.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    Text("Ping: ${currentServer.pingMs} ms", color = silverText, fontSize = 12.sp)
                                    Text("Jitter: $jitterMs ms", color = silverText, fontSize = 12.sp)
                                    Text("Loss: $packetLoss%", color = silverText, fontSize = 12.sp)
                                }
                            }
                        }
                        Button(onClick = { runSpeedTest() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Run Full Speed Test")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { pingAllNodes() }, modifier = Modifier.weight(1f)) { Text("Ping All Nodes", fontSize = 11.sp) }
                            OutlinedButton(onClick = { diagMessage = "MTR: 0 hops dropped" }, modifier = Modifier.weight(1f)) { Text("MTR Diagnostics", fontSize = 11.sp) }
                            OutlinedButton(onClick = { diagMessage = "DNS Leak: Protected" }, modifier = Modifier.weight(1f)) { Text("DNS Leak Test", fontSize = 11.sp) }
                        }
                        Text(diagMessage, color = mutedText, fontSize = 12.sp)
                    }
                }

                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item { Text("Advanced Tools & Settings", color = silverText, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                        item { SettingSwitchRow("Kill Switch", "Prevents data leak on disconnect", killSwitch) { killSwitch = it } }
                        item { SettingSwitchRow("Split Tunneling", "App bypass routing", splitTunneling) { splitTunneling = it } }
                        item { SettingSwitchRow("Double VPN / Multi-Hop", "Routes through two encrypted hops", doubleVpn) { doubleVpn = it } }
                        item { SettingSwitchRow("Ad & Tracker Blocker", "Blocks ads and trackers", adBlock) { adBlock = it } }
                        item { SettingSwitchRow("DNS Leak Protection", "Encrypted custom DNS", dnsLeakProtect) { dnsLeakProtect = it } }
                        item { SettingSwitchRow("Stealth Obfuscation", "Bypass deep packet inspection", stealthMode) { stealthMode = it } }
                        item {
                            Text("Protocol Selection", color = silverText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                                listOf("WireGuard Ultra", "VLESS", "Trojan", "Shadowsocks").forEach { proto ->
                                    FilterChip(
                                        selected = activeProtocol == proto,
                                        onClick = { activeProtocol = proto },
                                        label = { Text(proto, fontSize = 10.sp) }
                                    )
                                }
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Config", currentServer.config))
                                    Toast.makeText(context, "Config copied", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Copy Active Config") }
                        }
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = cardBg,
            title = { Text("Import Config", color = silverText) },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    placeholder = { Text("Paste vless://, wg:// or trojan://", fontSize = 12.sp) }
                )
            },
            confirmButton = {
                Button(onClick = {
                    val trimmed = importText.trim()
                    if (trimmed.isNotEmpty()) {
                        val existing = prefs.getStringSet("custom_configs", emptySet()) ?: emptySet()
                        prefs.edit().putStringSet("custom_configs", existing + trimmed).apply()
                        servers = servers + VpnServer("Custom Node", "Custom", 20, 10, true, true, trimmed)
                        importText = ""
                        Toast.makeText(context, "Config added", Toast.LENGTH_SHORT).show()
                    }
                    showImportDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel", color = mutedText) }
            }
        )
    }
}

@Composable
private fun GraphCard(
    title: String,
    points: List<Float>,
    cardBg: Color,
    border: Color,
    strokeColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(color = cardBg, shape = RoundedCornerShape(12.dp), modifier = modifier.border(1.dp, border, RoundedCornerShape(12.dp))) {
        Column(Modifier.padding(10.dp)) {
            Text(title, color = Color(0xFFE5EDF2), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Canvas(Modifier.fillMaxWidth().height(48.dp)) {
                if (points.size < 2) return@Canvas
                val stepX = size.width / (points.size - 1)
                val path = Path()
                points.forEachIndexed { i, v ->
                    val x = i * stepX
                    val y = size.height * (1f - v.coerceIn(0.1f, 0.95f))
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, strokeColor, style = Stroke(width = 3f, cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
private fun QuickToggleTile(
    label: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
    cardBg: Color,
    border: Color,
    activeColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = cardBg,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .border(1.dp, if (checked) activeColor.copy(alpha = 0.6f) else border, RoundedCornerShape(12.dp))
            .clickable { onChecked(!checked) }
    ) {
        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = Color(0xFFE5EDF2), fontSize = 10.sp, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(if (checked) "ON" else "OFF", color = if (checked) activeColor else Color(0xFF94A3B8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SettingSwitchRow(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Surface(color = Color(0xFF151D23), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color(0xFFE5EDF2), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Color(0xFF94A3B8), fontSize = 11.sp)
            }
            Switch(checked = checked, onCheckedChange = onChecked)
        }
    }
}
