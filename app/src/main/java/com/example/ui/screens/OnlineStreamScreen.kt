package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.PlayableTrack
import com.example.audio.TrackSourceType
import com.example.data.OnlineTrack
import com.example.ui.components.ArtworkImage
import com.example.ui.components.formatDuration
import com.example.ui.state.OnlineSearchState
import com.example.ui.theme.AcidLime
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.NebulaCard
import com.example.ui.theme.NebulaElevated
import com.example.ui.theme.NebulaOutline
import com.example.ui.theme.OnlineMint
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VoidBlack

@Composable
fun OnlineStreamScreen(
    query: String,
    searchState: OnlineSearchState,
    genres: List<String>,
    radioStations: List<OnlineTrack>,
    currentTrackId: String?,
    isPlaying: Boolean,
    downloadProgress: Map<String, Float>,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onPlayOnline: (OnlineTrack) -> Unit,
    onSaveOnline: (OnlineTrack) -> Unit,
    onDownloadOnline: (OnlineTrack) -> Unit,
    onAddCustomStream: (String, String, String) -> Unit,
    onShareTrack: (PlayableTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddUrlDialog by remember { mutableStateOf(false) }
    var streamTitle by remember { mutableStateOf("") }
    var streamArtist by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LIVE & DISCOVER",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                    Text(
                        text = "Online Music",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Button(
                    onClick = {
                        streamTitle = ""
                        streamArtist = ""
                        streamUrl = ""
                        showAddUrlDialog = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AcidLime,
                        contentColor = VoidBlack
                    ),
                    modifier = Modifier.testTag("add_stream_url_button")
                ) {
                    Icon(Icons.Rounded.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("URL")
                }
            }
        }

        // Live Online Music Search Bar
        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search artists, songs, or genres…") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = ElectricCyan)
                },
                trailingIcon = {
                    IconButton(
                        onClick = { onSearch(query) },
                        modifier = Modifier.testTag("online_search_submit")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Search online music", tint = AcidLime)
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("online_search_input")
            )
        }

        // Genre Quick Search Chips
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(genres) { genre ->
                    val selected = query.equals(genre, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { onSearch(genre) },
                        label = { Text(genre, style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HyperMagenta.copy(alpha = 0.25f),
                            selectedLabelColor = HyperMagenta,
                            containerColor = NebulaCard,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = NebulaOutline,
                            selectedBorderColor = HyperMagenta
                        ),
                        modifier = Modifier.testTag("genre_chip_${genre.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }

        // Curated Live Internet Radio Stations
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Radio, contentDescription = null, tint = OnlineMint, modifier = Modifier.size(18.dp))
                Text(
                    text = "Live Psychedelic Radio",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(radioStations, key = { it.id }) { station ->
                    val isCurrent = station.id == currentTrackId
                    Surface(
                        onClick = { onPlayOnline(station) },
                        shape = RoundedCornerShape(20.dp),
                        color = if (isCurrent) OnlineMint.copy(alpha = 0.16f) else NebulaCard,
                        modifier = Modifier
                            .width(204.dp)
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        if (isCurrent) OnlineMint else ElectricCyan.copy(alpha = 0.45f),
                                        HyperMagenta.copy(alpha = 0.45f)
                                    )
                                ),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .testTag("radio_card_${station.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "LIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnlineMint
                                )
                                Icon(
                                    imageVector = if (isCurrent && isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play ${station.title}",
                                    tint = if (isCurrent) OnlineMint else ElectricCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = station.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = station.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Online Search Results Header
        item {
            Spacer(Modifier.height(2.dp))
            Text(
                text = when (searchState) {
                    is OnlineSearchState.Success -> "Online Tracks • \"${searchState.query}\""
                    else -> "Online Tracks"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Tap any song to stream with live EQ & reactive visualizers, or cache for offline playback.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        when (searchState) {
            OnlineSearchState.Idle, OnlineSearchState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = ElectricCyan)
                            Text(
                                text = "Searching online catalog…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            is OnlineSearchState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = NebulaCard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(34.dp))
                            Text(
                                text = "Could not load online catalog",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = searchState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { onSearch(query) },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidBlack)
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }

            is OnlineSearchState.Success -> {
                if (searchState.tracks.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = NebulaCard,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No online previews found for \"${searchState.query}\". Try another search term or genre.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    items(searchState.tracks, key = { it.id }) { online ->
                        val isCurrent = online.id == currentTrackId
                        val progress = downloadProgress[online.id]
                        Surface(
                            onClick = { onPlayOnline(online) },
                            shape = RoundedCornerShape(18.dp),
                            color = if (isCurrent) ElectricCyan.copy(alpha = 0.14f) else NebulaCard.copy(alpha = 0.88f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color = if (isCurrent) ElectricCyan.copy(alpha = 0.6f) else NebulaOutline.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .testTag("online_track_${online.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ArtworkImage(
                                    artworkResName = online.artworkUrl ?: "img_cover_cosmic",
                                    contentDescription = online.title,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = online.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isCurrent) ElectricCyan else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = online.artist,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${online.genre.uppercase()} • ${formatDuration(online.durationMs)} PREVIEW",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AcidLime,
                                        maxLines = 1
                                    )
                                }
                                if (progress != null) {
                                    Box(
                                        modifier = Modifier.size(48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            progress = { progress },
                                            modifier = Modifier.size(22.dp),
                                            color = OnlineMint,
                                            strokeWidth = 2.5.dp
                                        )
                                    }
                                } else {
                                    IconButton(onClick = { onDownloadOnline(online) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DownloadForOffline,
                                            contentDescription = "Save offline ${online.title}",
                                            tint = OnlineMint
                                        )
                                    }
                                }
                                IconButton(onClick = { onSaveOnline(online) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdd,
                                        contentDescription = "Save to library",
                                        tint = ElectricCyan
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onShareTrack(
                                            PlayableTrack(
                                                id = online.id,
                                                title = online.title,
                                                artist = online.artist,
                                                album = online.album,
                                                durationMs = online.durationMs,
                                                artworkResName = online.artworkUrl ?: "img_cover_cosmic",
                                                sourceType = TrackSourceType.STREAM_URL,
                                                sourceUri = online.streamUrl
                                            )
                                        )
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Share ${online.title}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddUrlDialog) {
        AlertDialog(
            onDismissRequest = { showAddUrlDialog = false },
            containerColor = NebulaElevated,
            title = { Text("Add Audio Stream URL", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Paste any direct HTTPS audio link (MP3, M4A, OGG, AAC, or Icecast radio stream).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = streamTitle,
                        onValueChange = { streamTitle = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = streamArtist,
                        onValueChange = { streamArtist = it },
                        label = { Text("Artist / Station") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = streamUrl,
                        onValueChange = { streamUrl = it },
                        label = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stream_url_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddCustomStream(streamTitle, streamArtist, streamUrl)
                        showAddUrlDialog = false
                    },
                    enabled = streamUrl.startsWith("http://") || streamUrl.startsWith("https://"),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidBlack),
                    modifier = Modifier.testTag("stream_add_confirm")
                ) {
                    Text("Stream Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddUrlDialog = false }) { Text("Cancel") }
            }
        )
    }
}
