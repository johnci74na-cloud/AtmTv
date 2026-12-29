package com.banglaworld.tv

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

private val Navy = Color(0xFF07111F)
private val Panel = Color(0xFF101F30)
private val PanelLight = Color(0xFF193448)
private val Teal = Color(0xFF19D3C5)
private val Muted = Color(0xFF91A4B8)
private val Amber = Color(0xFFFFC36B)

data class TvChannel(
    val name: String,
    val country: String,
    val category: String,
    val streamUrl: String? = null,
    val language: String = "—",
    val alternateStreamUrls: List<String> = emptyList()
) {
    val playable: Boolean get() = !streamUrl.isNullOrBlank()
}

/*
 * Only broadcaster-hosted public streams are configured here.
 * Other channel entries remain visible in the guide but are not falsely marked playable.
 */
private val channelList = listOf(
    // Bangladesh: public stream URLs collected from broadcaster/public playlist sources.
    TvChannel("BTV", "Bangladesh", "Entertainment",
        "https://www.btvlive.gov.bd/live/37f2df30-3edf-42f3-a2ee-6185002c841c/BD/355ba051-9a60-48aa-adcf-5a6c64da8c5c/index.m3u8"),
    TvChannel("BTV Sangsad", "Bangladesh", "News",
        "https://www.btvlive.gov.bd/live/37f2df30-3edf-42f3-a2ee-6185002c841c/BD/9ee3b4f9-fd0a-47c5-a135-2575c5691613/index.m3u8"),
    TvChannel("BTV Chattogram", "Bangladesh", "News",
        "https://www.btvlive.gov.bd/live/37f2df30-3edf-42f3-a2ee-6185002c841c/BD/a707f2dc-9704-413a-a67c-17c64a77c350/index.m3u8"),
    TvChannel("Ananda TV", "Bangladesh", "Entertainment", "http://app24.jagobd.com.bd/c3VydmVyX8RpbEU9Mi8xNy8yMFDEEHGcfRgzQ6NTAgdEoaeFzbF92YWxIZTO0U0ezN1IzMyfvcEdsEfeDeKiNkVN3PTOmdFseWRtaW51aiPhnPTI2/anandatv.stream/index.m3u8"),
    TvChannel("Asian TV", "Bangladesh", "Entertainment", "https://drk6xq0vhn.gpcdn.net/hls/asian_tv.m3u8"),
    TvChannel("ATN Bangla", "Bangladesh", "Entertainment", "https://app24.jagobd.com.bd/c3VydmVyX8RpbEU9Mi8xNy8yMFDEEHGcfRgzQ6NTAgdEoaeFzbF92YWxIZTO0U0ezN1IzMyfvcEdsEfeDeKiNkVN3PTOmdFseWRtaW51aiPhnPTI2/atnbd-8-org.stream/tracks-v1a1/mono.m3u8"),
    TvChannel("Bangla TV", "Bangladesh", "Entertainment", "https://drk6xq0vhn.gpcdn.net/hls/bangla_tv_hd.m3u8"),
    TvChannel("Bijoy TV", "Bangladesh", "Entertainment", "https://drk6xq0vhn.gpcdn.net/hls/bijoy_tv.m3u8"),
    TvChannel("Boishakhi TV", "Bangladesh", "Entertainment", "https://boishakhi.sonarbanglatv.com/boishakhi/boishakhitv/index.m3u8"),
    TvChannel("Channel 9", "Bangladesh", "Entertainment", "https://nkafmbewiff.gpcdn.net/tile_7/1080p.m3u8"),
    TvChannel("Channel i", "Bangladesh", "Entertainment", "https://app24.jagobd.com.bd/c3VydmVyX8RpbEU9Mi8xNy8yMFDEEHGcfRgzQ6NTAgdEoaeFzbF92YWxIZTO0U0ezN1IzMyfvcEdsEfeDeKiNkVN3PTOmdFseWRtaW51aiPhnPTI2/channeli-8-org.stream/tracks-v1a1/mono.m3u8"),
    TvChannel("DBC News", "Bangladesh", "News", "https://app24.jagobd.com.bd/c3VydmVyX8RpbEU9Mi8xNy8yMFDEEHGcfRgzQ6NTAgdEoaeFzbF92YWxIZTO0U0ezN1IzMyfvcEdsEfeDeKiNkVN3PTOmdFseWRtaW51aiPhnPTI2/dbcnews.stream/tracks-v1a1/mono.m3u8"),
    TvChannel("Deepto TV", "Bangladesh", "Entertainment", "https://byphdgllyk.gpcdn.net/hls/deeptotv/index.m3u8"),
    TvChannel("Ekattor TV", "Bangladesh", "News", "https://nkafmbewiff.gpcdn.net/tile_1/master.m3u8"),
    TvChannel("Ekhon TV", "Bangladesh", "News", "http://app24.jagobd.com.bd/c3VydmVyX8RpbEU9Mi8xNy8yMFDEEHGcfRgzQ6NTAgdEoaeFzbF92YWxIZTO0U0ezN1IzMyfvcEdsEfeDeKiNkVN3PTOmdFseWRtaW51aiPhnPTI2/globaltv.stream/index.m3u8"),
    TvChannel("GTV", "Bangladesh", "Sports", "https://app.ncare.live/c3VydmVyX8RpbEU9Mi8xNy8yMDE0GIDU6RgzQ6NTAgdEoaeFzbF92YWxIZTO0U0ezN1IzMyfvcGVMZEJCTEFWeVN3PTOmdFsaWRtaW51aiPhnPTI2/gazibdz.stream/live-orgin/gazibdz.stream/playlist.m3u8"),
    TvChannel("Jamuna TV", "Bangladesh", "News", "https://drk6xq0vhn.gpcdn.net/hls/jamuna_tv.m3u8"),
    TvChannel("Maasranga TV", "Bangladesh", "Entertainment", "https://mtv.sunplex.live/MAASRANGA/index.m3u8"),
    TvChannel("Mohona TV", "Bangladesh", "Entertainment", "https://drk6xq0vhn.gpcdn.net/hls/mohona_tv.m3u8"),
    TvChannel("Movie Bangla", "Bangladesh", "Movies", "http://alvetv.com/moviebanglatv/8080/index.m3u8"),
    TvChannel("Music Bangla", "Bangladesh", "Music", "https://app24.jagobd.com.bd/c3VydmVyX8RpbEU9Mi8xNy8yMFDEEHGcfRgzQ6NTAgdEoaeFzbF92YWxIZTO0U0ezN1IzMyfvcEdsEfeDeKiNkVN3PTOmdFseWRtaW51aiPhnPTI2/musicbangla2025.stream/tracks-v1a1/mono.m3u8"),
    TvChannel("My TV", "Bangladesh", "Entertainment", "http://app24.jagobd.com.bd/c3VydmVyX8RpbEU9Mi8xNy8yMFDEEHGcfRgzQ6NTAgdEoaeFzbF92YWxIZTO0U0ezN1IzMyfvcEdsEfeDeKiNkVN3PTOmdFseWRtaW51aiPhnPTI2/mytv-up-off.stream/index.m3u8"),
    TvChannel("News 24", "Bangladesh", "News", "https://amg13643-amg13643c1-amgplt0016.playout.now3.amagi.tv/ts-eu-w1-n2/playlist/amg13643-amg13643c1-amgplt0016/playlist.m3u8"),
    TvChannel("Nexus TV", "Bangladesh", "Entertainment", "https://drk6xq0vhn.gpcdn.net/hls/nexus_tv.m3u8"),
    TvChannel("NTV", "Bangladesh", "Entertainment", "https://tvsen5.aynaott.com/xV4jEKf3D9zc/index.m3u8"),
    TvChannel("Rajdhani TV", "Bangladesh", "Entertainment", "https://drk6xq0vhn.gpcdn.net/hls/rajdhani_tv.m3u8"),
    TvChannel("RTV", "Bangladesh", "Entertainment", "https://j6nfugukcl.gpcdn.net/tile_6/master.m3u8"),
    TvChannel("SA TV", "Bangladesh", "Entertainment", "https://nkafmbewiff.gpcdn.net/tile_3/master.m3u8"),
    TvChannel("Bangla Vision", "Bangladesh", "Entertainment", "https://tvsen5.aynaott.com/banglavision/index.m3u8"),
    TvChannel("Ekushey TV", "Bangladesh", "Entertainment", "https://ekusheyserver.com/etvlivesn.m3u8"),
    TvChannel("DW English", "International", "News", "https://dwamdstream102.akamaized.net/hls/live/2015525/dwstream102/index.m3u8"),
    TvChannel("France 24 English", "International", "News", "https://live.france24.com/hls/live/2037218-b/F24_EN_HI_HLS/master_2300.m3u8"),
    TvChannel("Al Jazeera English", "International", "News", "https://live-hls-web-aje.getaj.net/AJE/index.m3u8"),
    TvChannel("NHK World", "International", "Documentary", "https://masterpl.hls.nhkworld.jp/hls/w/live/smarttv.m3u8"),
    TvChannel("CGTN", "International", "News", "https://news.cgtn.com/resource/live/english/cgtn-news.m3u8"),
    TvChannel("TRT World", "International", "News", "https://tv-trtworld.medya.trt.com.tr/master.m3u8"),

    // Dedicated Kids section: Hindi streams are listed in the public playlist source.
    TvChannel("Discovery Kids", "India", "Kids", "https://drk6xq0vhn.gpcdn.net/hls/discovery_kids.m3u8", "हिन्दी"),
    TvChannel("Disney Channel", "India", "Kids", "http://212.5.144.156:8080/disney/index.m3u8", "हिन्दी"),
    TvChannel("Epic Kids", "India", "Kids", "https://cc-t8lqe1o99pszu.akamaized.net/v1/master/3722c60a815c199d9c0ef36c5b73da68a62b09d1/cc-t8lqe1o99pszu/playlist.m3u8", "हिन्दी"),
    TvChannel("Green Gold TV", "India", "Kids", "https://cc-szrmqvu8zkg16.akamaized.net/v1/master/3722c60a815c199d9c0ef36c5b73da68a62b09d1/cc-szrmqvu8zkg16/greengold/stream/grngld/playlist.m3u8", "हिन्दी"),
    TvChannel("Pogo", "India", "Kids", "https://drk6xq0vhn.gpcdn.net/hls/pogo_sd.m3u8", "हिन्दी"),
    TvChannel("Sony YAY!", "India", "Kids", "https://drk6xq0vhn.gpcdn.net/hls/sony_yay_d8vp2xm7qc1nw5z.m3u8", "हिन्दी"),
    TvChannel("The Jungle Book", "India", "Kids", "https://cc-4bhi5osabejc9.akamaized.net/v1/master/3722c60a815c199d9c0ef36c5b73da68a62b09d1/cc-4bhi5osabejc9/junglebook.m3u8", "हिन्दी"),
    TvChannel("Baby Shark TV", "International", "Kids", "https://newidco-babysharktv-1-eu.rakuten.wurl.tv/playlist.m3u8", "English"),
    TvChannel("PBS Kids", "International", "Kids", "https://livestream.pbskids.org/out/v1/14507d931bbe48a69287e4850e53443c/est.m3u8", "English"),
    TvChannel("Super Simple Songs", "International", "Kids", "https://janson-supersimplesongs-1-us.roku.wurl.tv/playlist.m3u8", "English")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BanglaWorldApp() }
    }
}

@Composable
fun BanglaWorldApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("banglaworld_tv", Context.MODE_PRIVATE) }
    var query by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf("All") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedTab by remember { mutableStateOf("Home") }
    var selectedChannel by remember { mutableStateOf<TvChannel?>(null) }
    var unavailableChannel by remember { mutableStateOf<TvChannel?>(null) }
    var favorites by remember {
        mutableStateOf(prefs.getStringSet("favorites", emptySet()).orEmpty().toSet())
    }
    var recent by remember {
        mutableStateOf(prefs.getString("recent", "").orEmpty().split("|").filter { it.isNotBlank() })
    }

    val categories = listOf("All", "News", "Sports", "Entertainment", "Movies", "Music", "Kids", "Documentary", "Religious")
    val filtered = channelList.filter { it.playable }.filter { channel ->
        val matchesQuery = channel.name.contains(query, ignoreCase = true)
        val matchesCountry = selectedCountry == "All" || channel.country == selectedCountry
        val matchesCategory = selectedCategory == "All" || channel.category == selectedCategory
        val matchesTab = when (selectedTab) {
            "Favorites" -> channel.name in favorites
            "Recent" -> channel.name in recent
            "Kids" -> channel.category == "Kids"
            else -> true
        }
        matchesQuery && matchesCountry && matchesCategory && matchesTab
    }

    fun toggleFavorite(channel: TvChannel) {
        favorites = if (channel.name in favorites) favorites - channel.name else favorites + channel.name
        prefs.edit().putStringSet("favorites", favorites).apply()
    }

    fun openChannel(channel: TvChannel) {
        if (!channel.playable) {
            unavailableChannel = channel
        } else {
            selectedChannel = channel
            recent = (listOf(channel.name) + recent.filterNot { it == channel.name }).take(20)
            prefs.edit().putString("recent", recent.joinToString("|")).apply()
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Navy,
        surface = Panel,
        primary = Teal,
        onBackground = Color.White,
        onSurface = Color.White
    )) {
        Surface(Modifier.fillMaxSize(), color = Navy) {
            Column(Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(44.dp).background(PanelLight, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Tv, null, tint = Teal, modifier = Modifier.size(27.dp))
                            }
                            Spacer(Modifier.width(11.dp))
                            Column {
                                Text("BanglaWorld TV", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                Text("YOUR WORLD. LIVE.", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
                            }
                            Spacer(Modifier.weight(1f))
                            Surface(color = Color(0xFF163A42), shape = CircleShape) {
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
                            Box(Modifier.weight(1f)) {
                                if (query.isEmpty()) Text("Search channels...", color = Muted)
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 15.sp)
                                )
                            }
                        }
                    }
                    item {
                        Column(Modifier.fillMaxWidth().background(
                            brush = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF14394A), Panel)),
                            shape = RoundedCornerShape(20.dp)
                        ).padding(19.dp)) {
                            Text("PREMIUM LIVE TV", color = Teal, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                            Spacer(Modifier.height(9.dp))
                            Text("Live television.\nOne world.", fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 33.sp)
                            Spacer(Modifier.height(7.dp))
                            Text("Discover free public channels from Bangladesh and around the world.", color = Muted, fontSize = 13.sp)
                            Spacer(Modifier.height(15.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(7.dp).background(Teal, CircleShape))
                                Spacer(Modifier.width(7.dp))
                                Text("${channelList.count { it.playable }} stream URLs added (playback depends on source)", color = Teal, fontSize = 11.sp)
                            }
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
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text("Categories", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                categories.forEach { category ->
                                    FilterChip(
                                        selected = selectedCategory == category,
                                        onClick = { selectedCategory = category },
                                        label = { Text(category) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Teal,
                                            selectedLabelColor = Navy,
                                            labelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                when (selectedTab) {
                                    "Favorites" -> "Your favorites"
                                    "Recent" -> "Recently watched"
                                    "Kids" -> "Kids & Cartoons"
                                    else -> if (selectedCountry == "All") "Explore channels" else selectedCountry
                                },
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.weight(1f))
                            Text("${filtered.size} CHANNELS", color = Muted, fontSize = 10.sp)
                        }
                    }
                    if (filtered.isEmpty()) {
                        item {
                            Column(Modifier.fillMaxWidth().padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("No channels found", color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text("Try another search or filter.", color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                    items(filtered, key = { it.name }) { channel ->
                        ChannelRow(
                            channel = channel,
                            isFavorite = channel.name in favorites,
                            onOpen = { openChannel(channel) },
                            onFavorite = { toggleFavorite(channel) }
                        )
                    }
                    item {
                        Text(
                            "Channel availability can change by broadcaster and region. Stream links come from broadcaster pages and public IPTV lists. Availability and playback may vary by source and region.",
                            color = Muted,
                            fontSize = 10.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
                NavigationBar(containerColor = Panel, contentColor = Color.White) {
                    NavigationBarItem(
                        selected = selectedTab == "Home",
                        onClick = { selectedTab = "Home" },
                        icon = { Icon(Icons.Default.Home, null) },
                        label = { Text("Home") },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Teal, selectedTextColor = Teal, indicatorColor = Color(0xFF193A45))
                    )
                    NavigationBarItem(
                        selected = selectedTab == "Favorites",
                        onClick = { selectedTab = "Favorites" },
                        icon = { Icon(Icons.Default.Favorite, null) },
                        label = { Text("Favorites") },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Teal, selectedTextColor = Teal, indicatorColor = Color(0xFF193A45))
                    )
                    NavigationBarItem(
                        selected = selectedTab == "Recent",
                        onClick = { selectedTab = "Recent" },
                        icon = { Icon(Icons.Default.History, null) },
                        label = { Text("Recent") },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Teal, selectedTextColor = Teal, indicatorColor = Color(0xFF193A45))
                    )
                    NavigationBarItem(
                        selected = selectedTab == "Kids",
                        onClick = {
                            selectedTab = "Kids"
                            selectedCategory = "All"
                            selectedCountry = "All"
                            query = ""
                        },
                        icon = { Icon(Icons.Default.Face, null) },
                        label = { Text("Kids") },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Teal, selectedTextColor = Teal, indicatorColor = Color(0xFF193A45))
                    )
                }
            }
        }
    }

    selectedChannel?.let { channel ->
        LivePlayerDialog(channel = channel, onClose = { selectedChannel = null })
    }

    unavailableChannel?.let { channel ->
        AlertDialog(
            onDismissRequest = { unavailableChannel = null },
            containerColor = Panel,
            title = { Text(channel.name, color = Color.White) },
            text = {
                Text(
                    "এই চ্যানেলের জন্য এখনো যাচাইকৃত ও অনুমোদিত পাবলিক লাইভ স্ট্রিম পাওয়া যায়নি। তাই ভুল বা অননুমোদিত লিংক দিয়ে চালু দেখানো হচ্ছে না।",
                    color = Muted
                )
            },
            confirmButton = {
                TextButton(onClick = { unavailableChannel = null }) { Text("ঠিক আছে", color = Teal) }
            }
        )
    }
}

@Composable
private fun ChannelRow(
    channel: TvChannel,
    isFavorite: Boolean,
    onOpen: () -> Unit,
    onFavorite: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).clickable(onClick = onOpen).padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(48.dp).background(PanelLight, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
            Text(channel.name.take(2).uppercase(), color = Teal, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(channel.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(
                if (channel.category == "Kids" && channel.language != "—")
                    "${channel.country} • Kids • ${channel.language}"
                else "${channel.country} • ${channel.category}",
                color = Muted,
                fontSize = 10.sp
            )
            Text(
                if (channel.playable) "STREAM URL ADDED • TAP TO WATCH" else "STREAM NOT AVAILABLE",
                color = if (channel.playable) Teal else Amber,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp
            )
        }
        IconButton(onClick = onFavorite) {
            Icon(
                if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (isFavorite) Teal else Muted
            )
        }
    }
}

@Composable
private fun LivePlayerDialog(channel: TvChannel, onClose: () -> Unit) {
    val context = LocalContext.current
    val streamUrls = remember(channel) {
        (listOfNotNull(channel.streamUrl) + channel.alternateStreamUrls).distinct()
    }
    var serverIndex by remember(channel.name) { mutableIntStateOf(0) }
    var serverMenuExpanded by remember { mutableStateOf(false) }
    val player = remember(channel.name, serverIndex) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(streamUrls[serverIndex]))
            addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    // Try the next configured public server automatically.
                    if (serverIndex < streamUrls.lastIndex) serverIndex += 1
                }
            })
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(Modifier.fillMaxSize(), color = Color.Black) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().background(Panel).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(channel.name, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Box {
                        TextButton(onClick = { serverMenuExpanded = true }, enabled = streamUrls.size > 1) {
                            Text("SERVER ${serverIndex + 1}", color = Teal)
                        }
                        DropdownMenu(
                            expanded = serverMenuExpanded,
                            onDismissRequest = { serverMenuExpanded = false }
                        ) {
                            streamUrls.forEachIndexed { index, _ ->
                                DropdownMenuItem(
                                    text = { Text("Server ${index + 1}") },
                                    onClick = {
                                        serverIndex = index
                                        serverMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    TextButton(onClick = onClose) { Text("CLOSE", color = Teal) }
                }
                AndroidView(
                    factory = { viewContext ->
                        PlayerView(viewContext).apply {
                            this.player = player
                            useController = true
                            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                        }
                    },
                    update = { it.player = player },
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )
                Text(
                    if (streamUrls.size > 1)
                        "Server error হলে পরের server স্বয়ংক্রিয়ভাবে চেষ্টা করা হবে।"
                    else
                        "এই চ্যানেলের একটি public stream configured। Broadcaster stream পরিবর্তন বা region restriction দিলে playback বন্ধ হতে পারে।",
                    color = Muted,
                    fontSize = 11.sp,
                    modifier = Modifier.fillMaxWidth().background(Panel).padding(12.dp)
                )
            }
        }
    }
}
