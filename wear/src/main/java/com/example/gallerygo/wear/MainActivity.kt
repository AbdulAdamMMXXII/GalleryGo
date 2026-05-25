package com.example.gallerygo.wear

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.*
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview

/**
 * Main Activity for the Wear OS application.
 * Implements OnDataChangedListener to receive real-time updates from the paired phone.
 */
class MainActivity : ComponentActivity(), DataClient.OnDataChangedListener {

    // Reactive states initialized with mock data for emulator testing and documentation
    private val artworkState = mutableStateOf<Map<String, String>>(mapOf(
        "title" to "The Starry Night",
        "artist" to "Vincent van Gogh",
        "year" to "1889",
        "description" to "A masterpiece of Post-Impressionism, depicting the view from the window of his asylum room at Saint-Rémy-de-Provence."
    ))
    
    private val venueState = mutableStateOf<Map<String, String>>(mapOf(
        "name" to "The National Gallery",
        "hours" to "Open: 10:00 AM - 6:00 PM",
        "distance" to "0.4 miles away"
    ))
    
    private val audioState = mutableStateOf<Map<String, Any>>(mapOf(
        "title" to "Van Gogh: Life & Art",
        "isPlaying" to true,
        "progress" to 0.45f,
        "currentTime" to "2:15",
        "totalTime" to "5:00"
    ))
    
    private val nearbyState = mutableStateOf<List<String>>(listOf(
        "The National Gallery|0.4 mi",
        "Tate Modern|1.2 mi",
        "British Museum|1.8 mi",
        "V&A Museum|2.5 mi",
        "Science Museum|2.7 mi"
    ))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Entry point for Wear OS Compose UI
        setContent {
            WearApp(
                artworkState = artworkState,
                venueState = venueState,
                audioState = audioState,
                nearbyState = nearbyState,
                onCommand = { command -> sendCommandToPhone(command) }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        // Register listener for data changes from the phone
        Wearable.getDataClient(this).addListener(this)
    }

    override fun onPause() {
        super.onPause()
        // Clean up listener to save resources
        Wearable.getDataClient(this).removeListener(this)
    }

    /**
     * Handles data updates from the phone app (e.g., current artwork, venue info, audio status).
     * This is triggered whenever the phone updates a DataItem on the Wearable network.
     */
    override fun onDataChanged(dataEvents: DataEventBuffer) {
        dataEvents.forEach { event ->
            if (event.type == DataEvent.TYPE_CHANGED) {
                val item = DataMapItem.fromDataItem(event.dataItem)
                // Route updates based on the URI path
                when (event.dataItem.uri.path) {
                    "/artwork_detail" -> {
                        artworkState.value = mapOf(
                            "title" to (item.dataMap.getString("title") ?: ""),
                            "artist" to (item.dataMap.getString("artist") ?: ""),
                            "year" to (item.dataMap.getString("year") ?: ""),
                            "description" to (item.dataMap.getString("description") ?: "")
                        )
                    }
                    "/venue_info" -> {
                        venueState.value = mapOf(
                            "name" to (item.dataMap.getString("name") ?: ""),
                            "hours" to (item.dataMap.getString("hours") ?: ""),
                            "distance" to (item.dataMap.getString("distance") ?: "")
                        )
                    }
                    "/audio_guide" -> {
                        audioState.value = mapOf(
                            "title" to (item.dataMap.getString("title") ?: ""),
                            "currentTime" to (item.dataMap.getString("currentTime") ?: ""),
                            "totalTime" to (item.dataMap.getString("totalTime") ?: ""),
                            "isPlaying" to item.dataMap.getBoolean("isPlaying"),
                            "progress" to item.dataMap.getFloat("progress")
                        )
                    }
                    "/nearby_venues" -> {
                        nearbyState.value = item.dataMap.getStringArray("venues")?.toList() ?: emptyList()
                    }
                }
            }
        }
    }

    /**
     * Sends playback control commands (play/pause, skip) back to the phone app using MessageClient.
     * Uses coroutines to avoid blocking the main thread during network operations.
     */
    private fun sendCommandToPhone(command: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Find all connected nodes (usually just the paired phone)
                val nodes = Wearable.getNodeClient(this@MainActivity).connectedNodes.await()
                nodes.forEach { node ->
                    // Send message with the command byte array
                    Wearable.getMessageClient(this@MainActivity)
                        .sendMessage(node.id, "/playback_command", command.toByteArray())
                }
            } catch (e: Exception) {
                Log.e("WearMainActivity", "Failed to send command", e)
            }
        }
    }
}

@OptIn(ExperimentalWearMaterialApi::class, ExperimentalFoundationApi::class)
@Composable
fun WearApp(
    artworkState: State<Map<String, String>>,
    venueState: State<Map<String, String>>,
    audioState: State<Map<String, Any>>,
    nearbyState: State<List<String>>,
    onCommand: (String) -> Unit
) {
    MaterialTheme {
        // Horizontal pager to navigate between audio, artwork, venue, and nearby screens
        val pagerState = rememberPagerState(initialPage = 0) { 4 }
        val pageIndicatorState: PageIndicatorState = remember {
            object : PageIndicatorState {
                override val pageOffset: Float
                    get() = pagerState.currentPageOffsetFraction
                override val selectedPage: Int
                    get() = pagerState.currentPage
                override val pageCount: Int
                    get() = 4
            }
        }
        
        Scaffold(
            modifier = Modifier.fillMaxSize().background(Color.Black),
            timeText = { TimeText() },
            pageIndicator = {
                // Visual indicator for current page position
                HorizontalPageIndicator(pageIndicatorState = pageIndicatorState)
            }
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                // Map each page index to a specific screen
                when (page) {
                    0 -> AudioGuideScreen(audioState.value, onCommand)
                    1 -> ArtworkDetailScreen(artworkState.value)
                    2 -> VenueInfoScreen(venueState.value)
                    3 -> NearbyVenuesScreen(nearbyState.value)
                }
            }
        }
    }
}

/**
 * Screen displaying detailed information about a specific artwork.
 * Uses ScalingLazyColumn for optimized scrolling on small wearable displays.
 */
@Composable
fun ArtworkDetailScreen(data: Map<String, String>) {
    val listState = rememberScalingLazyListState()
    ScalingLazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 32.dp)
    ) {
        item {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = Color(0xFF3B82F6),
                modifier = Modifier.size(24.dp)
            )
        }
        item { Spacer(modifier = Modifier.height(8.dp)) }
        item {
            Text(
                text = data["title"]?.takeIf { it.isNotEmpty() } ?: "Waiting for Artwork...",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
        if (!data["artist"].isNullOrEmpty()) {
            item {
                Text(
                    text = data["artist"] ?: "",
                    fontSize = 13.sp,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center
                )
            }
        }
        if (!data["description"].isNullOrEmpty()) {
            item { Spacer(modifier = Modifier.height(8.dp)) }
            item {
                Text(
                    text = data["description"] ?: "",
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}

/**
 * Screen displaying information about the current venue (e.g., museum name, hours).
 */
@Composable
fun VenueInfoScreen(data: Map<String, String>) {
    val listState = rememberScalingLazyListState()
    ScalingLazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 32.dp)
    ) {
        item {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = "Location",
                modifier = Modifier.size(24.dp),
                tint = Color(0xFF3B82F6)
            )
        }
        
        item { Spacer(modifier = Modifier.height(8.dp)) }
        
        item {
            Text(
                text = data["name"]?.takeIf { it.isNotEmpty() } ?: "Open Phone App",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
        
        if (!data["hours"].isNullOrEmpty()) {
            item {
                Text(
                    text = data["hours"] ?: "",
                    fontSize = 12.sp,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center
                )
            }
        }
        
        if (!data["distance"].isNullOrEmpty()) {
            item {
                Text(
                    text = data["distance"] ?: "",
                    fontSize = 14.sp,
                    color = Color(0xFF3B82F6),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Interactive audio guide screen with playback controls and progress tracking.
 * Commands are sent back to the phone via the onCommand callback.
 */
@Composable
fun AudioGuideScreen(data: Map<String, Any>, onCommand: (String) -> Unit) {
    val isPlaying = data["isPlaying"] as? Boolean ?: false
    val progress = data["progress"] as? Float ?: 0f
    
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = data["title"] as? String ?: "GalleryGo Guide",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = Color.White
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = { onCommand("previous") },
                modifier = Modifier.size(40.dp),
                colors = ButtonDefaults.secondaryButtonColors()
            ) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = "Previous",
                    modifier = Modifier.size(20.dp)
                )
            }
            
            Button(
                onClick = { onCommand("toggle_play") },
                modifier = Modifier.size(56.dp),
                colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFF3B82F6))
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Play/Pause",
                    modifier = Modifier.size(32.dp),
                    tint = Color.White
                )
            }
            
            Button(
                onClick = { onCommand("next") },
                modifier = Modifier.size(40.dp),
                colors = ButtonDefaults.secondaryButtonColors()
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Next",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = progress,
                modifier = Modifier.size(48.dp),
                strokeWidth = 4.dp,
                indicatorColor = Color(0xFF3B82F6),
                trackColor = Color.DarkGray
            )
            Text(
                text = data["currentTime"] as? String ?: "0:00",
                fontSize = 10.sp,
                color = Color.LightGray
            )
        }
    }
}

/**
 * Screen listing nearby venues based on the user's current location.
 * Data is received as a list of strings formatted with pipe separators.
 */
@Composable
fun NearbyVenuesScreen(venues: List<String>) {
    val listState = rememberScalingLazyListState()
    ScalingLazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 32.dp)
    ) {
        item {
            Text(
                text = "Nearby",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF3B82F6)
            )
        }
        // No nearby venues detection fallback
        if (venues.isEmpty()) {
            item {
                Text(
                    text = "No venues nearby",
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
        } else {
            items(venues) { venueInfo ->
                val parts = venueInfo.split("|")
                val name = parts.getOrNull(0) ?: "Unknown"
                val dist = parts.getOrNull(1) ?: ""
                
                TitleCard(
                    onClick = { /* Could navigate to venue info */ },
                    title = { Text(name, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                ) {
                    if (dist.isNotEmpty()) {
                        Text(dist, fontSize = 11.sp, color = Color(0xFF3B82F6))
                    }
                }
            }
        }
    }
}

/**
 * Preview function for Android Studio's design tool.
 * Provides rich mock data to visualize the Wear OS app's various screens for documentation and testing.
 */
@Preview(showSystemUi = true, device = "id:wearos_large_round", name = "GalleryGo Wear Preview")
@Composable
fun WearAppPreview() {
    // Mock state for Artwork Details screen
    val artworkState = remember { mutableStateOf(mapOf(
        "title" to "The Starry Night",
        "artist" to "Vincent van Gogh",
        "year" to "1889",
        "description" to "A masterpiece of Post-Impressionism, depicting the view from the window of his asylum room at Saint-Rémy-de-Provence."
    )) }
    
    // Mock state for Venue Information screen
    val venueState = remember { mutableStateOf(mapOf(
        "name" to "The National Gallery",
        "hours" to "Open: 10:00 AM - 6:00 PM",
        "distance" to "0.4 miles away"
    )) }
    
    // Mock state for Audio Guide controller screen
    val audioState = remember { mutableStateOf(mapOf<String, Any>(
        "title" to "Van Gogh: Life & Art",
        "isPlaying" to true,
        "progress" to 0.45f,
        "currentTime" to "2:15",
        "totalTime" to "5:00"
    )) }
    
    // Mock state for Nearby Venues discovery screen
    val nearbyState = remember { mutableStateOf(listOf(
        "The National Gallery|0.4 mi",
        "Tate Modern|1.2 mi",
        "British Museum|1.8 mi",
        "V&A Museum|2.5 mi",
        "Science Museum|2.7 mi"
    )) }
    
    WearApp(
        artworkState = artworkState,
        venueState = venueState,
        audioState = audioState,
        nearbyState = nearbyState,
        onCommand = {}
    )
}
