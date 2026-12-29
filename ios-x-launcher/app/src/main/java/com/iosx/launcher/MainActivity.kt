package com.iosx.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

private data class LaunchableApp(val label: String, val packageName: String, val icon: Drawable)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        setContent { IOSXHome() }
    }
}

@Composable
private fun IOSXHome() {
    val context = LocalContext.current
    val pm = context.packageManager
    var apps by remember { mutableStateOf(emptyList<LaunchableApp>()) }
    var query by remember { mutableStateOf("") }
    var showLibrary by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var batteryPercent by remember { mutableIntStateOf(-1) }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    DisposableEffect(context) {
        val batteryReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                    val level = intent.getIntExtra("level", -1)
                    val scale = intent.getIntExtra("scale", -1)
                    batteryPercent = if (level >= 0 && scale > 0) (level * 100 / scale) else -1
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        @Suppress("DEPRECATION")
        context.registerReceiver(batteryReceiver, filter)
        onDispose {
            try { context.unregisterReceiver(batteryReceiver) } catch (_: IllegalArgumentException) { }
        }
    }

    fun loadApps() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = pm.queryIntentActivities(intent, 0)
            .mapNotNull { info: ResolveInfo ->
                val activity = info.activityInfo ?: return@mapNotNull null
                if (activity.packageName == context.packageName) return@mapNotNull null
                LaunchableApp(info.loadLabel(pm)?.toString() ?: activity.name, activity.packageName, info.loadIcon(pm))
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }
    LaunchedEffect(Unit) { loadApps() }

    val filtered = apps.filter { it.label.contains(query, ignoreCase = true) }
    val pinned = apps.take(4)
    val date = remember(now) { SimpleDateFormat("EEE, d MMM", Locale.ENGLISH).format(Date(now)) }
    val clock = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now)) }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF273954), Color(0xFF7890AD), Color(0xFFB7C9D9), Color(0xFF8EA2B8)))
        )
    ) {
        Box(Modifier.align(Alignment.TopEnd).padding(top = 118.dp, end = 20.dp).size(205.dp)
            .clip(CircleShape).background(Color.White.copy(alpha = .10f)))
        Box(Modifier.align(Alignment.BottomStart).padding(bottom = 130.dp, start = 8.dp).size(240.dp)
            .clip(CircleShape).background(Color(0xFFD8E8F6).copy(alpha = .13f)))

        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(date, color = Color.White.copy(alpha = .96f), fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.weight(1f))
                Text("•••", color = Color.White, fontSize = 14.sp)
                Spacer(Modifier.width(10.dp))
                Text(if (batteryPercent >= 0) "$batteryPercent%" else "—%",
                    color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(26.dp))
            Text(clock, color = Color.White, fontSize = 68.sp, fontWeight = FontWeight.Light, letterSpacing = (-3).sp)
            Text("Have a beautiful day", color = Color.White.copy(alpha = .9f), fontSize = 17.sp)
            Spacer(Modifier.height(42.dp))

            if (showLibrary || showSearch) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (showLibrary) "App Library" else "Search", color = Color.White,
                        fontSize = 25.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text("Done", color = Color.White, modifier = Modifier.clickable {
                        showLibrary = false; showSearch = false; query = ""
                    })
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search apps") }, leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true, shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Color.White.copy(alpha = .55f), unfocusedBorderColor = Color.White.copy(alpha = .3f),
                        focusedContainerColor = Color.White.copy(alpha = .13f), unfocusedContainerColor = Color.White.copy(alpha = .13f),
                        focusedLeadingIconColor = Color.White, unfocusedLeadingIconColor = Color.White,
                        focusedPlaceholderColor = Color.White.copy(alpha = .65f), unfocusedPlaceholderColor = Color.White.copy(alpha = .65f)
                    )
                )
                Spacer(Modifier.height(12.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.packageName }) { app -> AppTile(app) }
                }
            } else {
                LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(apps.take(20), key = { it.packageName }) { app -> AppTile(app) }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.clip(CircleShape).background(Color.White.copy(alpha = .20f))
                        .clickable { showSearch = true }.padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Search, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Search", color = Color.White, fontSize = 15.sp)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp))
                        .background(Color.White.copy(alpha = .24f)).padding(horizontal = 16.dp, vertical = 15.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        pinned.forEach { AppIconOnly(it) }
                        Box(Modifier.size(54.dp).clip(CircleShape).background(Color.White.copy(alpha = .19f))
                            .clickable { showLibrary = true }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Search, "App Library", tint = Color.White, modifier = Modifier.size(27.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Tap Search for App Library", color = Color.White.copy(alpha = .68f), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun AppTile(app: LaunchableApp) {
    val context = LocalContext.current
    Column(horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().clickable {
            context.packageManager.getLaunchIntentForPackage(app.packageName)?.let(context::startActivity)
        }) {
        AppIcon(app, 58)
        Spacer(Modifier.height(7.dp))
        Text(app.label, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AppIconOnly(app: LaunchableApp) {
    val context = LocalContext.current
    Box(Modifier.size(52.dp).clip(RoundedCornerShape(15.dp)).clickable {
        context.packageManager.getLaunchIntentForPackage(app.packageName)?.let(context::startActivity)
    }) { AppIcon(app, 52) }
}

@Composable
private fun AppIcon(app: LaunchableApp, size: Int) {
    AndroidView(
        factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
        update = { it.setImageDrawable(app.icon) },
        modifier = Modifier.size(size.dp).clip(RoundedCornerShape((size * .23f).dp))
    )
}
