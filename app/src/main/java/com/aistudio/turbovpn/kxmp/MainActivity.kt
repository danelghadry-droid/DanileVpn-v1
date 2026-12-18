package com.aistudio.turbovpn.kxmp

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.KeyframesSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AuraSlide01OverlayApp()
        }
    }
}

private enum class Slide01Phase {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

private data class Slide01Node(
    val id: String,
    val name: String,
    val ping: String,
    val load: String,
    val config: String
)

private fun resolveSlide01DrawableId(context: Context): Int {
    val candidates = listOf(
        "slide_01_bg",
        "slide01_bg",
        "slide_1_bg",
        "img_1797528287738"
    )
    for (name in candidates) {
        val id = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (id != 0) return id
    }
    return 0
}

@Composable
fun AuraSlide01OverlayApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) {
        context.getSharedPreferences("danile_slide01_prefs", Context.MODE_PRIVATE)
    }

    val neonGreen = Color(0xFF00FF66)
    val pureWhite = Color(0xFFFFFFFF)
    val bgDark = Color(0xFF040A07)

    val nodes = remember {
        listOf(
            Slide01Node("ch-01", "Zürich, CH #01", "14ms", "28% Load", "vless://ch01@142.250.190.46:443#Zurich-CH-01"),
            Slide01Node("de-01", "Frankfurt, DE #01", "12ms", "18% Load", "vless://de01@185.112.44.88:443#Frankfurt-DE-01"),
            Slide01Node("nl-02", "Amsterdam, NL #02", "19ms", "25% Load", "vless://nl02@194.126.18.12:443#Amsterdam-NL-02"),
            Slide01Node("gb-03", "London, UK #03", "24ms", "22% Load", "vless://gb03@51.140.28.74:443#London-UK-03"),
            Slide01Node("fr-01", "Paris, FR #01", "26ms", "19% Load", "vless://fr01@163.172.88.14:443#Paris-FR-01")
        )
    }

    var selectedNodeIndex by rememberSaveable { mutableIntStateOf(0) }
    val currentNode = nodes[selectedNodeIndex]

    var phase by remember { mutableStateOf(Slide01Phase.DISCONNECTED) }
    var progress by rememberSaveable { mutableIntStateOf(0) }
    var elapsedSeconds by rememberSaveable { mutableIntStateOf(0) }

    var multiHopEnabled by rememberSaveable { mutableStateOf(true) }
    var activeProtocol by rememberSaveable { mutableStateOf("VLESS") }
    var isTestingNodes by remember { mutableStateOf(false) }
    var showConfigDialog by remember { mutableStateOf(false) }

    val protocols = remember {
        listOf("VLESS", "ShadowTLS", "TUIC", "Reality", "Trojan", "WireGuard")
    }

    val saveAndConnectConfig: (String) -> Unit = { raw ->
        val cleaned = raw.trim()
        if (cleaned.isNotEmpty()) {
            val existing = prefs.getStringSet("configs", emptySet()) ?: emptySet()
            prefs.edit().putStringSet("configs", (existing + cleaned).toSet()).apply()
            phase = Slide01Phase.CONNECTING
            Toast.makeText(context, "کانفیگ ثبت و اتصال آغاز شد", Toast.LENGTH_SHORT).show()
        }
    }

    val qrLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val contents = result.contents
        if (!contents.isNullOrBlank()) {
            saveAndConnectConfig(contents)
        } else {
            Toast.makeText(context, "اسکن لغو شد", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            qrLauncher.launch(
                ScanOptions().apply {
                    setPrompt("بارکد کانفیگ را داخل کادر قرار دهید")
                    setBeepEnabled(true)
                    setOrientationLocked(false)
                }
            )
        } else {
            Toast.makeText(context, "مجوز دوربین برای اسکن QR لازم است", Toast.LENGTH_SHORT).show()
        }
    }

    val launchCameraScan: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            qrLauncher.launch(
                ScanOptions().apply {
                    setPrompt("بارکد کانفیگ را داخل کادر قرار دهید")
                    setBeepEnabled(true)
                    setOrientationLocked(false)
                }
            )
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(phase) {
        when (phase) {
            Slide01Phase.DISCONNECTED -> {
                progress = 0
                elapsedSeconds = 0
            }
            Slide01Phase.CONNECTING -> {
                progress = 6
                while (phase == Slide01Phase.CONNECTING && progress < 100) {
                    delay(70L)
                    progress = (progress + 8).coerceAtMost(100)
                }
                if (phase == Slide01Phase.CONNECTING) {
                    phase = Slide01Phase.CONNECTED
                }
            }
            Slide01Phase.CONNECTED -> {
                progress = 100
                while (phase == Slide01Phase.CONNECTED) {
                    delay(1000L)
                    elapsedSeconds += 1
                }
            }
        }
    }

    val isConnected = phase == Slide01Phase.CONNECTED
    val isConnecting = phase == Slide01Phase.CONNECTING

    val pulseTransition = rememberInfiniteTransition(label = "slide01_heartbeat")
    val heartbeatScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = KeyframesSpec(
                config = KeyframesSpec.KeyframesSpecConfig<Float>().apply {
                    durationMillis = 1000
                    1.00f at 0
                    1.12f at 120 using FastOutSlowInEasing
                    0.98f at 240 using FastOutSlowInEasing
                    1.08f at 360 using FastOutSlowInEasing
                    1.00f at 520 using FastOutSlowInEasing
                    1.00f at 1000
                }
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "heartbeat_scale"
    )
    val activePowerScale = if (isConnected) heartbeatScale else if (isConnecting) 1.04f else 1.0f

    val hh = (elapsedSeconds / 3600).toString().padStart(2, '0')
    val mm = ((elapsedSeconds % 3600) / 60).toString().padStart(2, '0')
    val ss = (elapsedSeconds % 60).toString().padStart(2, '0')
    val uptimeText = "$hh:$mm:$ss"

    val bgResId = remember(context) { resolveSlide01DrawableId(context) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF091B12), bgDark, Color(0xFF020604))
                )
            )
    ) {
        val w = maxWidth
        val h = maxHeight

        if (bgResId != 0) {
            Image(
                painter = painterResource(id = bgResId),
                contentDescription = "Slide 01 Background",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // دکمه اسکنر QR دوربین
        Box(
            modifier = Modifier
                .offset(x = w * 0.78f, y = h * 0.068f)
                .size(width = w * 0.11f, height = h * 0.042f)
                .clip(RoundedCornerShape(10.dp))
                .background(neonGreen.copy(alpha = 0.14f))
                .border(1.dp, neonGreen.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                .clickable { launchCameraScan() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR", tint = neonGreen, modifier = Modifier.size(18.dp))
        }

        // دکمه Config
        Box(
            modifier = Modifier
                .offset(x = w * 0.62f, y = h * 0.068f)
                .size(width = w * 0.15f, height = h * 0.042f)
                .clip(RoundedCornerShape(10.dp))
                .clickable { showConfigDialog = true }
        )

        // دکمه Update / تست سریع نودها
        Box(
            modifier = Modifier
                .offset(x = w * 0.46f, y = h * 0.068f)
                .size(width = w * 0.15f, height = h * 0.042f)
                .clickable {
                    if (!isTestingNodes) {
                        scope.launch {
                            isTestingNodes = true
                            delay(300L)
                            selectedNodeIndex = Random.nextInt(nodes.size)
                            isTestingNodes = false
                            Toast.makeText(context, "پینگ نودها به‌روز شد", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
        )

        // دکمه پاور مرکزی با ضربان قلب
        Box(
            modifier = Modifier
                .offset(x = w * 0.365f, y = h * 0.225f)
                .size(w * 0.27f)
                .scale(activePowerScale)
                .clip(CircleShape)
                .background(if (isConnected) neonGreen.copy(alpha = 0.18f) else Color.Transparent)
                .border(
                    width = if (isConnected) 2.dp else 1.dp,
                    color = if (isConnected) neonGreen else Color.Transparent,
                    shape = CircleShape
                )
                .clickable {
                    phase = when (phase) {
                        Slide01Phase.DISCONNECTED -> Slide01Phase.CONNECTING
                        Slide01Phase.CONNECTING,
                        Slide01Phase.CONNECTED -> Slide01Phase.DISCONNECTED
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.PowerSettingsNew, contentDescription = "Connect", tint = neonGreen, modifier = Modifier.size(26.dp))
                Text(
                    text = when (phase) {
                        Slide01Phase.DISCONNECTED -> "CONNECT"
                        Slide01Phase.CONNECTING -> "$progress%"
                        Slide01Phase.CONNECTED -> "ACTIVE"
                    },
                    color = pureWhite,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // وضعیت زنده Uptime و Speed
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = h * 0.135f),
            shape = RoundedCornerShape(12.dp),
            color = bgDark.copy(alpha = 0.72f)
        ) {
            Text(
                text = if (isConnected) "CONNECTED • $uptimeText • 142.8 Mbps"
                else if (isConnecting) "CONNECTING • $progress%"
                else "READY • ${currentNode.name} • ${currentNode.ping}",
                color = neonGreen,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        // سوئیچ Multi-Hop
        Box(
            modifier = Modifier
                .offset(x = w * 0.78f, y = h * 0.495f)
                .width(56.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (multiHopEnabled) neonGreen.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.15f))
                .clickable {
                    multiHopEnabled = !multiHopEnabled
                    Toast.makeText(
                        context,
                        if (multiHopEnabled) "Multi-Hop فعال شد" else "Multi-Hop غیرفعال شد",
                        Toast.LENGTH_SHORT
                    ).show()
                },
            contentAlignment = if (multiHopEnabled) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .padding(3.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(pureWhite)
            )
        }

        // انتخاب پروتکل
        Row(
            modifier = Modifier
                .offset(x = w * 0.05f, y = h * 0.625f)
                .width(w * 0.90f),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            protocols.forEach { proto ->
                val active = proto == activeProtocol
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .padding(horizontal = 1.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, if (active) neonGreen else Color.Transparent, RoundedCornerShape(12.dp))
                        .clickable {
                            activeProtocol = proto
                            Toast.makeText(context, "پروتکل: $proto", Toast.LENGTH_SHORT).show()
                        }
                )
            }
        }

        // ماتریس ۵ سرور
        Column(
            modifier = Modifier
                .offset(x = w * 0.05f, y = h * 0.695f)
                .width(w * 0.90f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            nodes.forEachIndexed { idx, node ->
                val selected = idx == selectedNodeIndex
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(h * 0.031f)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, if (selected) neonGreen.copy(alpha = 0.85f) else Color.Transparent, RoundedCornerShape(8.dp))
                        .clickable {
                            selectedNodeIndex = idx
                            Toast.makeText(context, "سرور: ${node.name}", Toast.LENGTH_SHORT).show()
                        }
                )
            }
        }

        // انتخاب خودکار بهینه‌ترین نود
        Box(
            modifier = Modifier
                .offset(x = w * 0.06f, y = h * 0.862f)
                .width(w * 0.88f)
                .height(h * 0.048f)
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                    val bestIdx = nodes.indices.minByOrNull { i ->
                        nodes[i].ping.replace("ms", "").toIntOrNull() ?: 999
                    } ?: 0
                    selectedNodeIndex = bestIdx
                    phase = Slide01Phase.CONNECTING
                    Toast.makeText(context, "بهینه‌ترین نود انتخاب شد: ${nodes[bestIdx].name}", Toast.LENGTH_SHORT).show()
                }
        )

        if (showConfigDialog) {
            var codeInput by rememberSaveable { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showConfigDialog = false },
                containerColor = Color(0xFF0B1510),
                title = { Text("کانفیگ و اسکن QR", color = pureWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                showConfigDialog = false
                                launchCameraScan()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = neonGreen, contentColor = bgDark)
                        ) {
                            Text("باز کردن دوربین برای اسکن", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { codeInput = it },
                            placeholder = { Text("لینک کانفیگ را بچسبانید", fontSize = 11.sp) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = neonGreen,
                                unfocusedBorderColor = pureWhite.copy(alpha = 0.3f),
                                focusedTextColor = pureWhite,
                                unfocusedTextColor = pureWhite
                            )
                        )
                        TextButton(onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Config", currentNode.config))
                            Toast.makeText(context, "کد سرور کپی شد", Toast.LENGTH_SHORT).show()
                        }) {
                            Text("کپی لینک سرور فعلی", color = neonGreen, fontSize = 11.sp)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            saveAndConnectConfig(codeInput)
                            showConfigDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = neonGreen, contentColor = bgDark)
                    ) {
                        Text("ثبت", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showConfigDialog = false }) {
                        Text("بستن", color = pureWhite.copy(alpha = 0.7f))
                    }
                }
            )
        }
    }
}
