package com.vphone.virtualandroid

import android.app.ActivityManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val manager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(memory)
        val totalRamGb = (memory.totalMem / (1024.0 * 1024.0 * 1024.0) * 10).toInt() / 10.0
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown"
        setContent { VPhoneHome(totalRamGb, Build.VERSION.RELEASE, abi) }
    }
}

@Composable
private fun VPhoneHome(ramGb: Double, androidVersion: String, abi: String) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val bg = Color(0xFF0B1220)
    val panel = Color(0xFF172338)
    val accent = Color(0xFF71E0B5)
    MaterialTheme(colorScheme = darkColorScheme(
        primary = accent, background = bg, surface = panel,
        onBackground = Color(0xFFF4F7FB), onSurface = Color(0xFFF4F7FB)
    )) {
        Scaffold(
            containerColor = bg,
            bottomBar = {
                NavigationBar(containerColor = panel, contentColor = Color.White) {
                    NavigationBarItem(selectedTab == 0, { selectedTab = 0 }, icon = { Icon(Icons.Default.PhoneAndroid, null) }, label = { Text("Virtual phone") })
                    NavigationBarItem(selectedTab == 1, { selectedTab = 1 }, icon = { Icon(Icons.Default.Memory, null) }, label = { Text("Resources") })
                    NavigationBarItem(selectedTab == 2, { selectedTab = 2 }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("Settings") })
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(15.dp), color = accent.copy(alpha = .15f), modifier = Modifier.size(48.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.PhoneAndroid, null, tint = accent, modifier = Modifier.size(28.dp)) }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("VPhone", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("VIRTUAL ANDROID", fontSize = 11.sp, color = accent, letterSpacing = 2.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.Shield, null, tint = accent)
                }
                when (selectedTab) {
                    0 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Your second phone", fontSize = 23.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            Text("A separate Android workspace on this device.", color = Color(0xFFABB8CA), fontSize = 14.sp)
                        }
                        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(22.dp)) {
                            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.PhoneIphone, null, tint = accent, modifier = Modifier.size(34.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text("Virtual device", fontWeight = FontWeight.SemiBold, color = Color.White)
                                        Text("Engine setup in progress", color = Color(0xFFFFD18A), fontSize = 12.sp)
                                    }
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = .1f))
                                Text("The Android VM engine is not connected yet. This is the initial app shell and device check—not a running guest Android system.", color = Color(0xFFB9C5D5), fontSize = 13.sp)
                                Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                    Icon(Icons.Default.PowerSettingsNew, null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Start virtual phone")
                                }
                            }
                        }
                        Text("Device compatibility", fontWeight = FontWeight.SemiBold, color = Color.White)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricCard("RAM", "$ramGb GB", panel, Modifier.weight(1f))
                            MetricCard("Android", androidVersion, panel, Modifier.weight(1f))
                        }
                        MetricCard("CPU architecture", abi, panel, Modifier.fillMaxWidth())
                        Text("No root permission requested. No VPN or identity-spoofing feature.", color = Color(0xFF8291A7), fontSize = 11.sp)
                    }
                    1 -> {
                        Text("Device resources", fontSize = 23.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        MetricCard("Detected RAM", "$ramGb GB", panel, Modifier.fillMaxWidth())
                        MetricCard("Android version", androidVersion, panel, Modifier.fillMaxWidth())
                        MetricCard("CPU ABI", abi, panel, Modifier.fillMaxWidth())
                        Text("Guest memory and storage controls will appear after the VM backend is integrated.", color = Color(0xFFABB8CA))
                    }
                    else -> {
                        Text("Settings", fontSize = 23.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        Text("VPhone version 0.1.0", color = Color.White)
                        Text("Virtualization backend: not yet integrated", color = Color(0xFFFFD18A))
                        Text("This app does not alter the host device identifiers.", color = Color(0xFFABB8CA))
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, panel: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, color = Color(0xFF9EACC0), fontSize = 12.sp)
            Text(value, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
