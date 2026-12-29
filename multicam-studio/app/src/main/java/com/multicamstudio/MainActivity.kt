package com.multicamstudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private enum class DeviceRole { CONTROLLER, CAMERA }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MultiCamApp() }
    }
}

@Composable
private fun MultiCamApp() {
    var role by remember { mutableStateOf<DeviceRole?>(null) }
    var cameraCount by remember { mutableIntStateOf(2) }
    MaterialTheme {
        Surface(Modifier.fillMaxSize()) {
            if (role == null) {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("MultiCam Studio", style = MaterialTheme.typography.headlineLarge)
                    Spacer(Modifier.height(8.dp))
                    Text("একটি মোবাইল দিয়ে একাধিক ক্যামেরা নিয়ন্ত্রণ করুন")
                    Spacer(Modifier.height(28.dp))
                    Button(onClick = { role = DeviceRole.CONTROLLER }, modifier = Modifier.fillMaxWidth()) {
                        Text("এই মোবাইলটি Master / Controller")
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { role = DeviceRole.CAMERA }, modifier = Modifier.fillMaxWidth()) {
                        Text("এই মোবাইলটি Camera")
                    }
                }
            } else if (role == DeviceRole.CAMERA) {
                Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
                    Text("Camera Device", style = MaterialTheme.typography.headlineMedium)
                    Text("পরবর্তী ধাপে এখানে ক্যামেরা প্রিভিউ, রেকর্ডিং ও Master-এর সঙ্গে Pairing যুক্ত হবে।")
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = { role = null }) { Text("Back") }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(20.dp)) {
                    Text("Master Control", style = MaterialTheme.typography.headlineMedium)
                    Text("সর্বোচ্চ ৩টি Camera ফোন")
                    Spacer(Modifier.height(12.dp))
                    Text("ক্যামেরার সংখ্যা")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (2..3).forEach { count ->
                            Button(onClick = { cameraCount = count }) { Text("$count Camera") }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Camera preview slots")
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items((1..cameraCount).toList()) { number ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("Camera $number")
                                    Text("Waiting for camera connection")
                                }
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { role = null }) { Text("Back") }
                }
            }
        }
    }
}
