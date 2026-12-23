package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.AmbientPsychedelicBackdrop
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.OnlineStreamScreen
import com.example.ui.state.MusicPlayerViewModel
import com.example.ui.theme.ChromaPulseTheme
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NebulaCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.VoidBlack

private enum class ChromaTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    PLAYER("Player", Icons.Rounded.Album, Icons.Outlined.Album, "nav_player"),
    EQUALIZER("EQ", Icons.Rounded.Equalizer, Icons.Outlined.Equalizer, "nav_equalizer"),
    LIBRARY("Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
    ONLINE("Online", Icons.Rounded.Public, Icons.Outlined.Public, "nav_online")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChromaPulseTheme {
                ChromaPulseApp()
            }
        }
    }
}

@Composable
private fun ChromaPulseApp(
    viewModel: MusicPlayerViewModel = viewModel()
) {
    val context = LocalContext.current
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val customPresets by viewModel.customEqPresets.collectAsStateWithLifecycle()
    val eqSettings by viewModel.equalizerSettings.collectAsStateWithLifecycle()
    val visualizerMode by viewModel.visualizerMode.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val spectrum by viewModel.spectrum.collectAsStateWithLifecycle()
    val queue by viewModel.queue.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val onlineQuery by viewModel.onlineQuery.collectAsStateWithLifecycle()
    val onlineState by viewModel.onlineState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(ChromaTab.PLAYER) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Psychedelic reactive aurora theme backdrop across the entire app
        AmbientPsychedelicBackdrop(
            spectrum = spectrum,
            isPlaying = playback.isPlaying
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        Column {
                            if (currentTab != ChromaTab.PLAYER) {
                                MiniPlayerBar(
                                    playback = playback,
                                    spectrum = spectrum,
                                    onExpand = { currentTab = ChromaTab.PLAYER },
                                    onTogglePlay = viewModel::togglePlayPause,
                                    onNext = viewModel::skipNext
                                )
                            }
                            NavigationBar(
                                containerColor = ObsidianSurface.copy(alpha = 0.92f),
                                tonalElevation = 0.dp
                            ) {
                                ChromaTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = VoidBlack,
                                            selectedTextColor = ElectricCyan,
                                            indicatorColor = ElectricCyan,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = ObsidianSurface.copy(alpha = 0.88f)
                        ) {
                            ChromaTab.entries.forEach { tab ->
                                val selected = tab == currentTab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = VoidBlack,
                                        selectedTextColor = ElectricCyan,
                                        indicatorColor = ElectricCyan,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Crossfade(
                            targetState = currentTab,
                            label = "tab_crossfade",
                            modifier = Modifier.weight(1f)
                        ) { tab ->
                            when (tab) {
                                ChromaTab.PLAYER -> NowPlayingScreen(
                                    playback = playback,
                                    spectrum = spectrum,
                                    queue = queue,
                                    visualizerMode = visualizerMode,
                                    eqSettings = eqSettings,
                                    onSelectVisualizerMode = viewModel::setVisualizerMode,
                                    onTogglePlay = viewModel::togglePlayPause,
                                    onNext = viewModel::skipNext,
                                    onPrev = viewModel::skipPrevious,
                                    onSeek = viewModel::seekTo,
                                    onToggleShuffle = viewModel::toggleShuffle,
                                    onCycleRepeat = viewModel::cycleRepeatMode,
                                    onToggleOffline = viewModel::toggleOfflineAvailability,
                                    onShareTrack = { viewModel.shareTrack(context, it) },
                                    onOpenEqualizer = { currentTab = ChromaTab.EQUALIZER },
                                    onPlayFromQueue = { viewModel.playTrack(it) },
                                    onDismissError = viewModel::clearPlaybackError
                                )

                                ChromaTab.EQUALIZER -> EqualizerScreen(
                                    settings = eqSettings,
                                    customPresets = customPresets,
                                    spectrum = spectrum,
                                    isPlaying = playback.isPlaying,
                                    onToggleEnabled = viewModel::setEqEnabled,
                                    onBandChange = viewModel::setBandGain,
                                    onPreampChange = viewModel::setPreampDb,
                                    onBassBoostChange = viewModel::setBassBoost,
                                    onReverbChange = viewModel::setReverb,
                                    onSelectPreset = viewModel::applyPreset,
                                    onSaveCustomPreset = viewModel::saveCustomPreset,
                                    onDeleteCustomPreset = viewModel::deleteCustomPreset,
                                    onResetFlat = viewModel::resetEqualizer,
                                    onSharePreset = { viewModel.shareCurrentEqPreset(context) }
                                )

                                ChromaTab.LIBRARY -> LibraryScreen(
                                    tracks = tracks,
                                    playlists = playlists,
                                    currentTrackId = playback.currentTrack?.id,
                                    isPlaying = playback.isPlaying,
                                    spectrum = spectrum,
                                    downloadProgress = downloadProgress,
                                    onPlayTrack = { track, q ->
                                        viewModel.playTrack(track, q)
                                        currentTab = ChromaTab.PLAYER
                                    },
                                    onPlayPlaylist = { pl ->
                                        viewModel.playPlaylist(pl)
                                        currentTab = ChromaTab.PLAYER
                                    },
                                    onToggleOffline = viewModel::toggleOfflineAvailability,
                                    onImportAudio = viewModel::importLocalAudio,
                                    onCreatePlaylist = viewModel::createPlaylist,
                                    onDeletePlaylist = viewModel::deletePlaylist,
                                    onAddTrackToPlaylist = viewModel::addTrackToPlaylist,
                                    onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
                                    onDeleteTrack = viewModel::deleteTrack,
                                    onShareTrack = { viewModel.shareTrack(context, it) },
                                    onSharePlaylist = { viewModel.sharePlaylist(context, it) }
                                )

                                ChromaTab.ONLINE -> OnlineStreamScreen(
                                    query = onlineQuery,
                                    searchState = onlineState,
                                    genres = viewModel.curatedGenres,
                                    radioStations = viewModel.liveRadioStations,
                                    currentTrackId = playback.currentTrack?.id,
                                    isPlaying = playback.isPlaying,
                                    downloadProgress = downloadProgress,
                                    onQueryChange = viewModel::updateOnlineQuery,
                                    onSearch = viewModel::searchOnlineMusic,
                                    onPlayOnline = { online ->
                                        viewModel.playOnlineTrack(online)
                                        currentTab = ChromaTab.PLAYER
                                    },
                                    onSaveOnline = { viewModel.saveOnlineTrackToLibrary(it) },
                                    onDownloadOnline = viewModel::downloadOnlineTrackOffline,
                                    onAddCustomStream = { title, artist, url ->
                                        viewModel.addCustomStream(title, artist, url)
                                        currentTab = ChromaTab.PLAYER
                                    },
                                    onShareTrack = { viewModel.shareTrack(context, it) }
                                )
                            }
                        }

                        if (useRail && currentTab != ChromaTab.PLAYER) {
                            MiniPlayerBar(
                                playback = playback,
                                spectrum = spectrum,
                                onExpand = { currentTab = ChromaTab.PLAYER },
                                onTogglePlay = viewModel::togglePlayPause,
                                onNext = viewModel::skipNext
                            )
                        }
                    }
                }
            }
        }
    }
}
