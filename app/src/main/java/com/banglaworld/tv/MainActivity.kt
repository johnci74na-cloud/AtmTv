package com.banglaworld.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

private val Navy = Color(0xFF07111F)
private val Panel = Color(0xFF101F30)
private val Teal = Color(0xFF19D3C5)
private val Muted = Color(0xFF91A4B8)

data class TvChannel(val name: String, val country: String, val category: String, val streamUrl: String? = null)

private val channelList = listOf(
    TvChannel("BTV", "Bangladesh", "Entertainment"),
    TvChannel("BTV News", "Bangladesh", "News"),
    TvChannel("Somoy TV", "Bangladesh", "News"),
    TvChannel("Jamuna TV", "Bangladesh", "News"),
    TvChannel("Channel 24", "Bangladesh", "News"),
    TvChannel("Independent TV", "Bangladesh", "News"),
    TvChannel("Ekattor TV", "Bangladesh", "News"),
    TvChannel("DW", "International", "News"),
    TvChannel("France 24", "International", "News"),
    TvChannel("Al Jazeera", "International", "News"),
    TvChannel("NHK World", "International", "Documentary"),
    TvChannel("CGTN", "International", "News"),
    TvChannel("TRT World", "International", "News")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BanglaWorldApp() }
    }
}

@Composable
fun BanglaWorldApp() {
    var query by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf("All") }
    var selectedChannel by remember { mutableStateOf<TvChannel?>(null) }
    var favorites by remember { mutableStateOf(setOf<String>()) }
    val filtered = channelList.filter {
        (selectedCountry == "All" || it.country == selectedCountry) &&
            it.name.contains(query, ignoreCase = true)
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Navy, surface = Panel, primary = Teal,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Surface(Modifier.fillMaxSize(), color = Navy) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Tv, null, tint = Teal, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("BanglaWorld TV", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                            Text("YOUR WORLD. LIVE.", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        Surface(color = Color(0xFF163A42), shape = RoundedCornerShape(30.dp)) {
                            Text("FREE", color = Teal, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
                item {
                    Row(
                        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, null, tint = Muted)
                        Spacer(Modifier.width(10.dp))
                        BasicTextField(
                            value = query, onValueChange = { query = it },
                            singleLine = true, modifier = Modifier.fillMaxWidth(),
                            textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 15.sp),
                            decorationBox = { inner ->
                                if (query.isEmpty()) Text("Search channels...", color = Muted)
                                inner()
                            }
                        )
                    }
                }
                item {
                    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp)).padding(18.dp)) {
                        Text("FEATURED", color = Teal, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("Live television, one world.", fontSize = 27.sp, fontWeight = FontWeight.Bold, lineHeight = 32.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("Browse free-to-air channels from Bangladesh and around the world.", color = Muted, fontSize = 13.sp)
                        Spacer(Modifier.height(14.dp))
                        Text("Choose a channel below to check its availability.", color = Teal, fontSize = 12.sp)
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All", "Bangladesh", "International").forEach { country ->
                            FilterChip(
                                selected = selectedCountry == country,
                                onClick = { selectedCountry = country },
                                label = { Text(country) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Teal,
                                    selectedLabelColor = Navy,
                                    labelColor = Color.White
                                )
                            )
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (selectedCountry == "All") "Explore channels" else selectedCountry, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Text("${filtered.size} CHANNELS", color = Muted, fontSize = 10.sp)
                    }
                }
                items(filtered) { channel ->
                    Row(
                        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp))
                            .clickable { selectedChannel = channel }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(48.dp).background(Color(0xFF193448), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            Text(channel.name.take(2).uppercase(), color = Teal, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            Text(channel.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text("${channel.country} • ${channel.category}", color = Muted, fontSize = 11.sp)
                            Text(if (channel.streamUrl == null) "Stream not verified yet" else "Available to watch", color = if (channel.streamUrl == null) Color(0xFFFFC36B) else Teal, fontSize = 10.sp)
                        }
                        IconButton(onClick = {
                            favorites = if (channel.name in favorites) favorites - channel.name else favorites + channel.name
                        }) {
                            Icon(if (channel.name in favorites) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = if (channel.name in favorites) Teal else Muted)
                        }
                    }
                }
                item {
                    Text("Only authorized public streams will be enabled. Channel names are a discovery catalogue, not a guarantee of availability.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }
        }
    }

    selectedChannel?.let { channel ->
        AlertDialog(
            onDismissRequest = { selectedChannel = null },
            containerColor = Panel,
            title = { Text(channel.name, color = Color.White) },
            text = {
                Text(
                    if (channel.streamUrl.isNullOrBlank())
                        "A verified, legally authorized public stream has not yet been configured for this channel."
                    else "Stream ready.",
                    color = Muted
                )
            },
            confirmButton = {
                TextButton(onClick = { selectedChannel = null }) { Text("CLOSE", color = Teal) }
            }
        )
    }
}
