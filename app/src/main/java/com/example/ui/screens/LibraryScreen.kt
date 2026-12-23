package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioSpectrumFrame
import com.example.audio.PlayableTrack
import com.example.audio.TrackSourceType
import com.example.data.PlaylistWithTracks
import com.example.ui.components.ArtworkImage
import com.example.ui.components.MiniSpectrumStrip
import com.example.ui.components.formatDuration
import com.example.ui.theme.AcidLime
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.NebulaCard
import com.example.ui.theme.NebulaElevated
import com.example.ui.theme.NebulaOutline
import com.example.ui.theme.OnlineMint
import com.example.ui.theme.VoidBlack

private enum class LibraryFilter(val label: String) {
    ALL("All"),
    OFFLINE("Offline"),
    PLAYLISTS("Playlists")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    tracks: List<PlayableTrack>,
    playlists: List<PlaylistWithTracks>,
    currentTrackId: String?,
    isPlaying: Boolean,
    spectrum: AudioSpectrumFrame,
    downloadProgress: Map<String, Float>,
    onPlayTrack: (PlayableTrack, List<PlayableTrack>?) -> Unit,
    onPlayPlaylist: (PlaylistWithTracks) -> Unit,
    onToggleOffline: (PlayableTrack) -> Unit,
    onImportAudio: (Uri) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String, String) -> Unit,
    onAddTrackToPlaylist: (String, String, String, String) -> Unit,
    onRemoveTrackFromPlaylist: (String, String) -> Unit,
    onDeleteTrack: (PlayableTrack) -> Unit,
    onShareTrack: (PlayableTrack) -> Unit,
    onSharePlaylist: (PlaylistWithTracks) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    var activePlaylistId by remember { mutableStateOf<String?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var trackForPlaylistSheet by remember { mutableStateOf<PlayableTrack?>(null) }
    var newPlName by remember { mutableStateOf("") }
    var newPlDesc by remember { mutableStateOf("") }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportAudio(uri)
    }

    val activePlaylist = playlists.firstOrNull { it.playlist.id == activePlaylistId }

    if (activePlaylist != null) {
        BackHandler { activePlaylistId = null }
        PlaylistDetailView(
            playlist = activePlaylist,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            onBack = { activePlaylistId = null },
            onPlayAll = { onPlayPlaylist(activePlaylist) },
            onShare = { onSharePlaylist(activePlaylist) },
            onDeletePlaylist = {
                onDeletePlaylist(activePlaylist.playlist.id, activePlaylist.playlist.name)
                activePlaylistId = null
            },
            onPlayTrack = { track ->
                val queue = activePlaylist.tracks.map { e ->
                    PlayableTrack(
                        id = e.id,
                        title = e.title,
                        artist = e.artist,
                        album = e.album,
                        durationMs = e.durationMs,
                        artworkResName = e.artworkResName,
                        sourceType = TrackSourceType.entries.firstOrNull { it.name == e.sourceType }
                            ?: TrackSourceType.STUDIO_SYNTH,
                        sourceUri = e.sourceUri,
                        synthKey = e.synthKey,
                        isOfflineAvailable = e.isOfflineAvailable,
                        localCachePath = e.localCachePath
                    )
                }
                onPlayTrack(track, queue)
            },
            onRemoveTrack = { trackId ->
                onRemoveTrackFromPlaylist(activePlaylist.playlist.id, trackId)
            },
            modifier = modifier
        )
        return
    }

    val filteredTracks = when (selectedFilter) {
        LibraryFilter.OFFLINE -> tracks.filter { it.isOfflineAvailable }
        else -> tracks
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Atmospheric Hero Stage Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(listOf(ElectricCyan.copy(0.45f), HyperMagenta.copy(0.45f))),
                        shape = RoundedCornerShape(26.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_stage),
                    contentDescription = "Psychedelic soundwave banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, VoidBlack.copy(alpha = 0.88f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "YOUR SOUND VAULT",
                            style = MaterialTheme.typography.labelSmall,
                            color = AcidLime
                        )
                        Text(
                            text = "Library & Playlists",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${tracks.count { it.isOfflineAvailable }} offline • ${playlists.size} playlists",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    MiniSpectrumStrip(
                        spectrum = spectrum,
                        isPlaying = isPlaying,
                        modifier = Modifier
                            .width(72.dp)
                            .height(26.dp)
                    )
                }
            }
        }

        // Action Buttons: Import Audio & Create Playlist
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("import_audio_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Import Audio", color = ElectricCyan, maxLines = 1)
                }
                Button(
                    onClick = {
                        newPlName = ""
                        newPlDesc = ""
                        showCreatePlaylist = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("create_playlist_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HyperMagenta,
                        contentColor = VoidBlack
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("New Playlist", maxLines = 1)
                }
            }
        }

        // Segmented Filter Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LibraryFilter.entries.forEach { filter ->
                    val selected = filter == selectedFilter
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(filter.label, style = MaterialTheme.typography.labelLarge)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan.copy(alpha = 0.22f),
                            selectedLabelColor = ElectricCyan,
                            containerColor = NebulaCard,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = NebulaOutline,
                            selectedBorderColor = ElectricCyan
                        ),
                        modifier = Modifier.testTag("library_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        if (selectedFilter == LibraryFilter.PLAYLISTS) {
            if (playlists.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No playlists yet",
                        subtitle = "Create a custom psychedelic mix to organize your tracks and share with friends."
                    )
                }
            } else {
                items(playlists, key = { it.playlist.id }) { pl ->
                    Surface(
                        onClick = { activePlaylistId = pl.playlist.id },
                        shape = RoundedCornerShape(20.dp),
                        color = NebulaCard.copy(alpha = 0.88f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, NebulaOutline.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                            .testTag("playlist_card_${pl.playlist.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkImage(
                                artworkResName = pl.playlist.artworkResName,
                                contentDescription = pl.playlist.name,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pl.playlist.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = pl.playlist.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${pl.tracks.size} tracks",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan
                                )
                            }
                            IconButton(onClick = { onPlayPlaylist(pl) }) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play playlist ${pl.playlist.name}",
                                    tint = AcidLime
                                )
                            }
                            IconButton(onClick = { onSharePlaylist(pl) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share playlist ${pl.playlist.name}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (filteredTracks.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = if (selectedFilter == LibraryFilter.OFFLINE) "No offline tracks" else "Library is empty",
                        subtitle = if (selectedFilter == LibraryFilter.OFFLINE) {
                            "Tap the download icon on any track or import audio from your device for offline listening."
                        } else {
                            "Import local audio files or discover tracks in the Online tab."
                        }
                    )
                }
            } else {
                items(filteredTracks, key = { it.id }) { track ->
                    val isCurrent = track.id == currentTrackId
                    val progress = downloadProgress[track.id]
                    Surface(
                        onClick = { onPlayTrack(track, filteredTracks) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (isCurrent) ElectricCyan.copy(alpha = 0.14f) else NebulaCard.copy(alpha = 0.85f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = if (isCurrent) ElectricCyan.copy(alpha = 0.6f) else NebulaOutline.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .testTag("track_row_${track.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkImage(
                                artworkResName = track.artworkResName,
                                contentDescription = track.title,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isCurrent && isPlaying) {
                                        Icon(
                                            imageVector = Icons.Rounded.GraphicEq,
                                            contentDescription = null,
                                            tint = ElectricCyan,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isCurrent) ElectricCyan else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${track.artist} • ${formatDuration(track.durationMs)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        track.isOfflineAvailable -> "OFFLINE READY"
                                        track.sourceType == TrackSourceType.STREAM_URL -> "ONLINE STREAM"
                                        else -> "TAP TO CACHE"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        track.isOfflineAvailable -> OnlineMint
                                        track.sourceType == TrackSourceType.STREAM_URL -> HyperMagenta
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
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
                                IconButton(
                                    onClick = { onToggleOffline(track) },
                                    modifier = Modifier.testTag("offline_toggle_${track.id}")
                                ) {
                                    Icon(
                                        imageVector = if (track.isOfflineAvailable) Icons.Rounded.CloudDone else Icons.Rounded.DownloadForOffline,
                                        contentDescription = if (track.isOfflineAvailable) "Available offline" else "Download offline",
                                        tint = if (track.isOfflineAvailable) OnlineMint else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { trackForPlaylistSheet = track }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                    contentDescription = "Add ${track.title} to playlist",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onShareTrack(track) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share ${track.title}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylist) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            containerColor = NebulaElevated,
            title = { Text("Create Playlist", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPlName,
                        onValueChange = { newPlName = it },
                        label = { Text("Playlist name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("playlist_name_input")
                    )
                    OutlinedTextField(
                        value = newPlDesc,
                        onValueChange = { newPlDesc = it },
                        label = { Text("Description (optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreatePlaylist(newPlName, newPlDesc)
                        showCreatePlaylist = false
                    },
                    enabled = newPlName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidBlack),
                    modifier = Modifier.testTag("playlist_create_confirm")
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel") }
            }
        )
    }

    trackForPlaylistSheet?.let { selectedTrack ->
        ModalBottomSheet(
            onDismissRequest = { trackForPlaylistSheet = null },
            containerColor = NebulaCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = "Add \"${selectedTrack.title}\"",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(10.dp))
                playlists.forEach { pl ->
                    Surface(
                        onClick = {
                            onAddTrackToPlaylist(
                                pl.playlist.id,
                                pl.playlist.name,
                                selectedTrack.id,
                                selectedTrack.title
                            )
                            trackForPlaylistSheet = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = NebulaElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = ElectricCyan)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.playlist.name, style = MaterialTheme.typography.titleMedium)
                                Text("${pl.tracks.size} tracks", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (selectedTrack.sourceType != TrackSourceType.STUDIO_SYNTH) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = {
                            onDeleteTrack(selectedTrack)
                            trackForPlaylistSheet = null
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(6.dp))
                        Text("Remove track from library", color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun PlaylistDetailView(
    playlist: PlaylistWithTracks,
    currentTrackId: String?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShare: () -> Unit,
    onDeletePlaylist: () -> Unit,
    onPlayTrack: (PlayableTrack) -> Unit,
    onRemoveTrack: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("playlist_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to playlists")
                }
                Row {
                    IconButton(onClick = onShare) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share playlist", tint = ElectricCyan)
                    }
                    IconButton(onClick = onDeletePlaylist) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkImage(
                    artworkResName = playlist.playlist.artworkResName,
                    contentDescription = playlist.playlist.name,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PLAYLIST",
                        style = MaterialTheme.typography.labelSmall,
                        color = AcidLime
                    )
                    Text(
                        text = playlist.playlist.name,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = playlist.playlist.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onPlayAll,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidBlack),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Play All (${playlist.tracks.size})")
            }
        }
        items(playlist.tracks, key = { it.id }) { entity ->
            val track = PlayableTrack(
                id = entity.id,
                title = entity.title,
                artist = entity.artist,
                album = entity.album,
                durationMs = entity.durationMs,
                artworkResName = entity.artworkResName,
                sourceType = TrackSourceType.entries.firstOrNull { it.name == entity.sourceType }
                    ?: TrackSourceType.STUDIO_SYNTH,
                sourceUri = entity.sourceUri,
                synthKey = entity.synthKey,
                isOfflineAvailable = entity.isOfflineAvailable,
                localCachePath = entity.localCachePath
            )
            val isCurrent = track.id == currentTrackId
            Surface(
                onClick = { onPlayTrack(track) },
                shape = RoundedCornerShape(16.dp),
                color = if (isCurrent) ElectricCyan.copy(alpha = 0.14f) else NebulaCard
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkImage(
                        artworkResName = track.artworkResName,
                        contentDescription = track.title,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isCurrent) ElectricCyan else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.artist} • ${formatDuration(track.durationMs)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    if (isCurrent && isPlaying) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onRemoveTrack(track.id) }) {
                        Icon(
                            imageVector = Icons.Rounded.RemoveCircleOutline,
                            contentDescription = "Remove from playlist",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStateCard(title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NebulaCard.copy(alpha = 0.78f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LibraryMusic,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(40.dp)
            )
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
