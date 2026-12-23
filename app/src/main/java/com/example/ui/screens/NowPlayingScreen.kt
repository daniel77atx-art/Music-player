package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.AudioSpectrumFrame
import com.example.audio.EqualizerSettings
import com.example.audio.PlayableTrack
import com.example.audio.PlaybackSnapshot
import com.example.audio.RepeatMode
import com.example.audio.TrackSourceType
import com.example.audio.VisualizerMode
import com.example.ui.components.ArtworkImage
import com.example.ui.components.PsychedelicVisualizer
import com.example.ui.components.formatDuration
import com.example.ui.theme.AcidLime
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.NebulaCard
import com.example.ui.theme.NebulaElevated
import com.example.ui.theme.NebulaOutline
import com.example.ui.theme.OnlineMint
import com.example.ui.theme.Ultraviolet
import com.example.ui.theme.VoidBlack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    playback: PlaybackSnapshot,
    spectrum: AudioSpectrumFrame,
    queue: List<PlayableTrack>,
    visualizerMode: VisualizerMode,
    eqSettings: EqualizerSettings,
    onSelectVisualizerMode: (VisualizerMode) -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleOffline: (PlayableTrack) -> Unit,
    onShareTrack: (PlayableTrack) -> Unit,
    onOpenEqualizer: () -> Unit,
    onPlayFromQueue: (PlayableTrack) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playback.currentTrack
    var showQueue by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val pulseScale by animateFloatAsState(
        targetValue = if (playback.isPlaying) 1f + spectrum.beatPulse * 0.055f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 240f),
        label = "art_pulse"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .widthIn(max = 600.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(10.dp))

        // Top bar: brand mark + EQ badge + queue
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "CHROMAPULSE",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
                Text(
                    text = "Now Playing",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = onOpenEqualizer,
                    shape = RoundedCornerShape(50),
                    color = NebulaElevated.copy(alpha = 0.9f),
                    modifier = Modifier
                        .border(1.dp, HyperMagenta.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .testTag("player_eq_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Equalizer,
                            contentDescription = "Open equalizer",
                            tint = if (eqSettings.enabled) AcidLime else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (eqSettings.enabled) eqSettings.activePresetName else "EQ Off",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
                IconButton(
                    onClick = { showQueue = true },
                    modifier = Modifier.testTag("open_queue_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Open playback queue",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Hero integrated psychedelic visualizer stage + pulsing artwork
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(32.dp))
                .background(VoidBlack.copy(alpha = 0.55f))
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            ElectricCyan.copy(alpha = 0.45f),
                            Ultraviolet.copy(alpha = 0.35f),
                            HyperMagenta.copy(alpha = 0.45f)
                        )
                    ),
                    shape = RoundedCornerShape(32.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            PsychedelicVisualizer(
                mode = visualizerMode,
                spectrum = spectrum,
                isPlaying = playback.isPlaying,
                modifier = Modifier.fillMaxSize()
            )

            if (track != null && (visualizerMode == VisualizerMode.KALEIDOSCOPE || visualizerMode == VisualizerMode.RADIAL_SPECTRUM)) {
                Box(
                    modifier = Modifier
                        .size(148.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .border(
                            width = 2.5.dp,
                            brush = Brush.sweepGradient(listOf(ElectricCyan, HyperMagenta, AcidLime, ElectricCyan)),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    ArtworkImage(
                        artworkResName = track.artworkResName,
                        contentDescription = "Album artwork for ${track.title}",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp)
                            .clip(CircleShape)
                    )
                    // Vinyl center pin
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(VoidBlack.copy(alpha = 0.9f))
                            .border(1.5.dp, ElectricCyan.copy(alpha = 0.7f), CircleShape)
                    )
                }
            } else if (track != null) {
                // Small floating corner album badge for Aurora / Oscilloscope modes
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VoidBlack.copy(alpha = 0.6f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ArtworkImage(
                            artworkResName = track.artworkResName,
                            contentDescription = track.title,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.padding(end = 6.dp)) {
                            Text(
                                text = when (track.sourceType) {
                                    TrackSourceType.STREAM_URL -> "ONLINE STREAM"
                                    TrackSourceType.LOCAL_IMPORT -> "ON DEVICE"
                                    TrackSourceType.STUDIO_SYNTH -> "STUDIO DSP"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = AcidLime
                            )
                            Text(
                                text = visualizerMode.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (playback.isBuffering) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = VoidBlack.copy(alpha = 0.8f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = ElectricCyan,
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Connecting stream…",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Visualizer Mode Selector Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            VisualizerMode.entries.forEach { mode ->
                val selected = mode == visualizerMode
                FilterChip(
                    selected = selected,
                    onClick = { onSelectVisualizerMode(mode) },
                    label = {
                        Text(
                            text = mode.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan.copy(alpha = 0.22f),
                        selectedLabelColor = ElectricCyan,
                        containerColor = NebulaCard.copy(alpha = 0.7f),
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = NebulaOutline,
                        selectedBorderColor = ElectricCyan
                    ),
                    modifier = Modifier.testTag("viz_chip_${mode.name.lowercase()}")
                )
            }
        }

        if (playback.errorMessage != null) {
            Spacer(Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onDismissError)
            ) {
                Text(
                    text = playback.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Track Title + Source Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track?.title ?: "Select a track",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (track != null) "${track.artist} • ${track.album}" else "Open Library or Online to play",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (track != null) {
                IconButton(
                    onClick = { onToggleOffline(track) },
                    modifier = Modifier.testTag("player_offline_button")
                ) {
                    Icon(
                        imageVector = if (track.isOfflineAvailable) Icons.Rounded.CloudDone else Icons.Rounded.DownloadForOffline,
                        contentDescription = if (track.isOfflineAvailable) "Available offline" else "Save offline",
                        tint = if (track.isOfflineAvailable) OnlineMint else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { onShareTrack(track) },
                    modifier = Modifier.testTag("player_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share track",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Seekbar
        val isLive = playback.durationMs <= 0L
        val sliderMax = playback.durationMs.coerceAtLeast(1L).toFloat()
        val sliderValue = if (isLive) 1f else playback.positionMs.toFloat().coerceIn(0f, sliderMax)

        Slider(
            value = sliderValue,
            onValueChange = { if (!isLive) onSeek(it.toLong()) },
            valueRange = 0f..sliderMax,
            enabled = !isLive && track != null,
            colors = SliderDefaults.colors(
                thumbColor = ElectricCyan,
                activeTrackColor = HyperMagenta,
                inactiveTrackColor = NebulaOutline.copy(alpha = 0.55f),
                disabledActiveTrackColor = OnlineMint
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("player_seek_slider")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isLive && track != null) "STREAMING" else formatDuration(playback.positionMs),
                style = MaterialTheme.typography.labelMedium,
                color = if (isLive && track != null) OnlineMint else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (isLive && track != null) "LIVE" else formatDuration(playback.durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(12.dp))

        // Main Transport Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier.testTag("shuffle_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Toggle shuffle",
                    tint = if (playback.shuffleEnabled) AcidLime else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onPrev,
                modifier = Modifier.testTag("prev_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous track",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(34.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(ElectricCyan, Ultraviolet, HyperMagenta))
                    )
                    .clickable(onClick = onTogglePlay)
                    .testTag("play_pause_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playback.isPlaying) "Pause" else "Play",
                    tint = VoidBlack,
                    modifier = Modifier.size(38.dp)
                )
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("next_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next track",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(34.dp)
                )
            }
            IconButton(
                onClick = onCycleRepeat,
                modifier = Modifier.testTag("repeat_button")
            ) {
                Icon(
                    imageVector = if (playback.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat mode",
                    tint = if (playback.repeatMode != RepeatMode.OFF) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Live Audio Energy Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EnergyPill("BASS", spectrum.bassEnergy, HyperMagenta, Modifier.weight(1f))
            EnergyPill("MID", spectrum.midEnergy, ElectricCyan, Modifier.weight(1f))
            EnergyPill("HIGH", spectrum.trebleEnergy, AcidLime, Modifier.weight(1f))
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showQueue) {
        ModalBottomSheet(
            onDismissRequest = { showQueue = false },
            containerColor = NebulaCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ElectricCyan
                    )
                    Text(
                        text = "Up Next Queue",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(queue, key = { idx, t -> "${t.id}_$idx" }) { _, item ->
                        val isCurrent = item.id == track?.id
                        Surface(
                            onClick = {
                                onPlayFromQueue(item)
                                showQueue = false
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isCurrent) ElectricCyan.copy(alpha = 0.14f) else NebulaElevated.copy(alpha = 0.65f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ArtworkImage(
                                    artworkResName = item.artworkResName,
                                    contentDescription = item.title,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isCurrent) ElectricCyan else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.artist,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = formatDuration(item.durationMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnergyPill(
    label: String,
    value: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = NebulaCard.copy(alpha = 0.8f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = color)
                Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(NebulaOutline.copy(alpha = 0.5f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(value.coerceIn(0.05f, 1f))
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }
    }
}
