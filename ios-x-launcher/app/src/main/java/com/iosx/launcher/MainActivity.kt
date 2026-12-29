package com.iosx.launcher

import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Bundle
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
import androidx.compose.material.icons.filled.Settings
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

private data class LaunchableApp(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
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

    fun loadApps() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = pm.queryIntentActivities(intent, 0)
            .mapNotNull { info: ResolveInfo ->
                val activity = info.activityInfo ?: return@mapNotNull null
                if (activity.packageName == context.packageName) return@mapNotNull null
                LaunchableApp(
                    info.loadLabel(pm)?.toString() ?: activity.name,
                    activity.packageName,
                    info.loadIcon(pm)
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    LaunchedEffect(Unit) { loadApps() }

    val filtered = apps.filter { it.label.contains(query, ignoreCase = true) }
    val pinned = apps.take(4)

    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.linearGradient(
                listOf(Color(0xFF17233E), Color(0xFF647B9D), Color(0xFFB8C9D8), Color(0xFF596A83))
            )
        )
    ) {
        // Soft translucent light shapes create a Liquid Glass-inspired wallpaper.
        Box(Modifier.align(Alignment.TopEnd).padding(top = 70.dp, end = 22.dp).size(190.dp)
            .clip(CircleShape).background(Color.White.copy(alpha = .10f)))
        Box(Modifier.align(Alignment.BottomStart).padding(bottom = 140.dp, start = 8.dp).size(230.dp)
            .clip(CircleShape).background(Color(0xFFB8D9F4).copy(alpha = .13f)))

        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text(SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date()),
                    color = Color.White.copy(alpha = .9f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text("●  ●  ●   87%", color = Color.White, fontSize = 12.sp)
            }

            Spacer(Modifier.height(22.dp))
            Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
                color = Color.White, fontSize = 58.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
            Text("Have a beautiful day", color = Color.White.copy(alpha = .85f), fontSize = 14.sp)

            Spacer(Modifier.height(26.dp))

            if (showLibrary || showSearch) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (showLibrary) "App Library" else "Search",
                        color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f))
                    Text("Done", color = Color.White, modifier = Modifier.clickable {
                        showLibrary = false; showSearch = false; query = ""
                    })
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search apps") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Color.White.copy(.55f), unfocusedBorderColor = Color.White.copy(.3f),
                        focusedContainerColor = Color.White.copy(.13f), unfocusedContainerColor = Color.White.copy(.13f),
                        focusedLeadingIconColor = Color.White, unfocusedLeadingIconColor = Color.White,
                        focusedPlaceholderColor = Color.White.copy(.65f), unfocusedPlaceholderColor = Color.White.copy(.65f)
                    )
                )
                Spacer(Modifier.height(12.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.packageName }) { app -> AppTile(app) }
                }
            } else {
                LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(apps.take(20), key = { it.packageName }) { app -> AppTile(app) }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.clip(CircleShape).background(Color.White.copy(alpha = .20f))
                            .clickable { showSearch = true }.padding(horizontal = 18.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("Search", color = Color.White.copy(.95f), fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp))
                            .background(Color.White.copy(alpha = .23f))
                            .padding(horizontal = 13.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        pinned.forEach { AppIconOnly(it) }
                        Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(.18f))
                            .clickable { showLibrary = true }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Search, "App Library", tint = Color.White)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Swipe-free demo • Tap search for App Library",
                        color = Color.White.copy(.65f), fontSize = 10.sp)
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
            val launch = context.packageManager.getLaunchIntentForPackage(app.packageName)
            if (launch != null) context.startActivity(launch)
        }) {
        AppIcon(app, 56)
        Spacer(Modifier.height(6.dp))
        Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AppIconOnly(app: LaunchableApp) {
    val context = LocalContext.current
    Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).clickable {
        context.packageManager.getLaunchIntentForPackage(app.packageName)?.let(context::startActivity)
    }) { AppIcon(app, 48) }
}

@Composable
private fun AppIcon(app: LaunchableApp, size: Int) {
    AndroidView(
        factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
        update = { it.setImageDrawable(app.icon) },
        modifier = Modifier.size(size.dp).clip(RoundedCornerShape((size * .23f).dp))
    )
}
