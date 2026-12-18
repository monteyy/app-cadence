package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.MediaTrack
import com.example.ui.AppDestination
import com.example.ui.CadenceViewModel
import com.example.ui.screens.AddToPlaylistDialog
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.LegalSettingsDialog
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MiniPlayerBar
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.RadioScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.CadenceTheme
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LocalSurfaceStyle
import com.example.ui.theme.glassBarColor
import kotlinx.coroutines.launch

private data class NavItemSpec(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NavItems = listOf(
    NavItemSpec(AppDestination.DISCOVER, R.string.nav_discover, Icons.Filled.Explore, Icons.Outlined.Explore),
    NavItemSpec(AppDestination.SEARCH, R.string.nav_search, Icons.Filled.Search, Icons.Outlined.Search),
    NavItemSpec(AppDestination.RADIO, R.string.nav_radio, Icons.Filled.Radio, Icons.Outlined.Radio),
    NavItemSpec(AppDestination.LIBRARY, R.string.nav_library, Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic)
)

class MainActivity : ComponentActivity() {
    private val viewModel: CadenceViewModel by viewModels {
        val app = application as CadenceApplication
        CadenceViewModel.Factory(
            catalogRepository = app.catalogRepository,
            libraryRepository = app.libraryRepository,
            preferencesRepository = app.preferencesRepository,
            playbackController = app.playbackController
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themePref by viewModel.themePreference.collectAsStateWithLifecycle()
            val surfaceStyle by viewModel.surfaceStyle.collectAsStateWithLifecycle()
            val reduceMotion by viewModel.reduceMotion.collectAsStateWithLifecycle()
            CadenceTheme(preference = themePref) {
                CompositionLocalProvider(
                    LocalSurfaceStyle provides surfaceStyle,
                    LocalReduceMotion provides reduceMotion
                ) {
                    CadenceApp(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun CadenceApp(viewModel: CadenceViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val discoverState by viewModel.discoverState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val radioState by viewModel.radioState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val likedTracks by viewModel.likedTracks.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedIds.collectAsStateWithLifecycle()
    val recentTracks by viewModel.recentTracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val activePlaylistId by viewModel.activePlaylistId.collectAsStateWithLifecycle()
    val activePlaylistTracks by viewModel.activePlaylistTracks.collectAsStateWithLifecycle()
    val themePreference by viewModel.themePreference.collectAsStateWithLifecycle()
    val surfaceStyle by viewModel.surfaceStyle.collectAsStateWithLifecycle()
    val reduceMotion by viewModel.reduceMotion.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.DISCOVER) }
    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var showLegalSettings by remember { mutableStateOf(false) }
    var trackForPlaylistDialog by remember { mutableStateOf<MediaTrack?>(null) }
    var askedNotificationPermission by rememberSaveable { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* playback works regardless of notification permission */ }

    val requestNotificationIfNeeded = {
        if (!askedNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                askedNotificationPermission = true
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val playTrackWithPermission: (MediaTrack, List<MediaTrack>) -> Unit = { track, queue ->
        requestNotificationIfNeeded()
        viewModel.playTrack(track, queue)
    }

    // Back from secondary tabs returns to Discover
    if (currentDestination != AppDestination.DISCOVER && activePlaylistId == null && !showNowPlaying) {
        BackHandler {
            currentDestination = AppDestination.DISCOVER
        }
    }

    // Show playback errors in snackbar
    LaunchedEffect(playbackState.errorMessage) {
        val msg = playbackState.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearPlaybackError()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        AnimatedVisibility(
                            visible = playbackState.currentTrack != null,
                            enter = slideInVertically { it / 2 } + fadeIn(),
                            exit = slideOutVertically { it / 2 } + fadeOut()
                        ) {
                            MiniPlayerBar(
                                playbackState = playbackState,
                                onExpand = { showNowPlaying = true },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onSkipNext = viewModel::skipNext
                            )
                        }
                        NavigationBar(
                            containerColor = glassBarColor(surfaceStyle),
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets(0, 0, 0, 0),
                            modifier = Modifier.testTag("bottom_navigation_bar")
                        ) {
                            NavItems.forEach { item ->
                                val selected = currentDestination == item.destination
                                val label = stringResource(item.labelRes)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentDestination = item.destination },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${item.destination.route}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            val screenBottomPadding = PaddingValues(
                bottom = if (useRail && playbackState.currentTrack != null) 88.dp else 0.dp
            )
            val contentModifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)

            if (useRail) {
                Row(modifier = contentModifier) {
                    NavigationRail(
                        containerColor = glassBarColor(surfaceStyle),
                        modifier = Modifier.testTag("navigation_rail")
                    ) {
                        Spacer(modifier = Modifier.weight(0.2f))
                        NavItems.forEach { item ->
                            val selected = currentDestination == item.destination
                            val label = stringResource(item.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = item.destination },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_${item.destination.route}")
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        CadenceDestinationContent(
                            destination = currentDestination,
                            discoverState = discoverState,
                            searchState = searchState,
                            radioState = radioState,
                            playbackState = playbackState,
                            likedTracks = likedTracks,
                            likedIds = likedIds,
                            recentTracks = recentTracks,
                            playlists = playlists,
                            activePlaylistId = activePlaylistId,
                            activePlaylistTracks = activePlaylistTracks,
                            bottomPadding = screenBottomPadding,
                            viewModel = viewModel,
                            onPlayTrack = playTrackWithPermission,
                            onAddToPlaylist = { trackForPlaylistDialog = it },
                            onAddToQueue = { track ->
                                viewModel.addToQueue(track)
                                scope.launch { snackbarHostState.showSnackbar("Added to queue") }
                            },
                            onOpenLegalSettings = { showLegalSettings = true },
                            onNavigateToRadio = { currentDestination = AppDestination.RADIO }
                        )
                        if (playbackState.currentTrack != null) {
                            MiniPlayerBar(
                                playbackState = playbackState,
                                onExpand = { showNowPlaying = true },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onSkipNext = viewModel::skipNext,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            } else {
                Box(modifier = contentModifier) {
                    CadenceDestinationContent(
                        destination = currentDestination,
                        discoverState = discoverState,
                        searchState = searchState,
                        radioState = radioState,
                        playbackState = playbackState,
                        likedTracks = likedTracks,
                        likedIds = likedIds,
                        recentTracks = recentTracks,
                        playlists = playlists,
                        activePlaylistId = activePlaylistId,
                        activePlaylistTracks = activePlaylistTracks,
                        bottomPadding = screenBottomPadding,
                        viewModel = viewModel,
                        onPlayTrack = playTrackWithPermission,
                        onAddToPlaylist = { trackForPlaylistDialog = it },
                        onAddToQueue = { track ->
                            viewModel.addToQueue(track)
                            scope.launch { snackbarHostState.showSnackbar("Added to queue") }
                        },
                        onOpenLegalSettings = { showLegalSettings = true },
                        onNavigateToRadio = { currentDestination = AppDestination.RADIO }
                    )
                }
            }
        }
    }

    if (showNowPlaying && playbackState.currentTrack != null) {
        val current = playbackState.currentTrack!!
        NowPlayingSheet(
            playbackState = playbackState,
            isLiked = likedIds.contains(current.id),
            onDismiss = { showNowPlaying = false },
            onTogglePlayPause = viewModel::togglePlayPause,
            onSkipNext = viewModel::skipNext,
            onSkipPrevious = viewModel::skipPrevious,
            onSeekTo = viewModel::seekTo,
            onToggleShuffle = viewModel::toggleShuffle,
            onCycleRepeat = viewModel::cycleRepeatMode,
            onToggleLike = { viewModel.toggleLike(current) },
            onAddToPlaylist = { trackForPlaylistDialog = it },
            onJumpToQueueIndex = viewModel::jumpToQueueIndex,
            onRemoveFromQueue = viewModel::removeFromQueue
        )
    }

    trackForPlaylistDialog?.let { track ->
        AddToPlaylistDialog(
            track = track,
            playlists = playlists,
            onDismiss = { trackForPlaylistDialog = null },
            onSelectPlaylist = { playlistId ->
                viewModel.addTrackToPlaylist(playlistId, track)
                trackForPlaylistDialog = null
                scope.launch { snackbarHostState.showSnackbar("Added to playlist") }
            },
            onCreateNewPlaylist = { name ->
                viewModel.createPlaylist(name, initialTrack = track)
                trackForPlaylistDialog = null
                scope.launch { snackbarHostState.showSnackbar("Saved to \"$name\"") }
            }
        )
    }

    if (showLegalSettings) {
        LegalSettingsDialog(
            currentTheme = themePreference,
            currentSurfaceStyle = surfaceStyle,
            reduceMotion = reduceMotion,
            onSelectTheme = viewModel::setThemePreference,
            onSelectSurfaceStyle = viewModel::setSurfaceStyle,
            onToggleReduceMotion = viewModel::setReduceMotion,
            onClearHistory = {
                viewModel.clearHistory()
                scope.launch { snackbarHostState.showSnackbar("Listening history cleared") }
            },
            onDismiss = { showLegalSettings = false }
        )
    }
}

@Composable
private fun CadenceDestinationContent(
    destination: AppDestination,
    discoverState: com.example.ui.DiscoverUiState,
    searchState: com.example.ui.SearchUiState,
    radioState: com.example.ui.RadioUiState,
    playbackState: com.example.player.PlaybackUiState,
    likedTracks: List<MediaTrack>,
    likedIds: Set<String>,
    recentTracks: List<MediaTrack>,
    playlists: List<com.example.model.PlaylistSummary>,
    activePlaylistId: Long?,
    activePlaylistTracks: List<MediaTrack>,
    bottomPadding: PaddingValues,
    viewModel: CadenceViewModel,
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    onAddToQueue: (MediaTrack) -> Unit,
    onOpenLegalSettings: () -> Unit,
    onNavigateToRadio: () -> Unit
) {
    when (destination) {
        AppDestination.DISCOVER -> DiscoverScreen(
            uiState = discoverState,
            playbackState = playbackState,
            likedIds = likedIds,
            bottomPadding = bottomPadding,
            onSelectGenre = viewModel::selectDiscoverGenre,
            onRetryTracks = { viewModel.loadDiscover() },
            onRetryRadio = viewModel::loadFeaturedRadio,
            onPlayTrack = onPlayTrack,
            onToggleLike = viewModel::toggleLike,
            onAddToPlaylist = onAddToPlaylist,
            onAddToQueue = onAddToQueue,
            onOpenLegalSettings = onOpenLegalSettings,
            onViewAllRadio = onNavigateToRadio
        )
        AppDestination.SEARCH -> SearchScreen(
            uiState = searchState,
            playbackState = playbackState,
            likedIds = likedIds,
            bottomPadding = bottomPadding,
            onQueryChanged = viewModel::onSearchQueryChanged,
            onTabChanged = viewModel::onSearchTabChanged,
            onGenreCardClick = viewModel::executeGenreSearch,
            onRetry = viewModel::retrySearch,
            onPlayTrack = onPlayTrack,
            onToggleLike = viewModel::toggleLike,
            onAddToPlaylist = onAddToPlaylist,
            onAddToQueue = onAddToQueue
        )
        AppDestination.RADIO -> RadioScreen(
            uiState = radioState,
            playbackState = playbackState,
            likedIds = likedIds,
            bottomPadding = bottomPadding,
            onSelectTag = viewModel::selectRadioTag,
            onRetry = { viewModel.loadRadioStations() },
            onPlayStation = onPlayTrack,
            onToggleLike = viewModel::toggleLike,
            onAddToPlaylist = onAddToPlaylist
        )
        AppDestination.LIBRARY -> LibraryScreen(
            likedTracks = likedTracks,
            likedIds = likedIds,
            recentTracks = recentTracks,
            playlists = playlists,
            activePlaylistId = activePlaylistId,
            activePlaylistTracks = activePlaylistTracks,
            playbackState = playbackState,
            bottomPadding = bottomPadding,
            onPlayTrack = onPlayTrack,
            onToggleLike = viewModel::toggleLike,
            onAddToPlaylist = onAddToPlaylist,
            onAddToQueue = onAddToQueue,
            onCreatePlaylist = { viewModel.createPlaylist(it) },
            onDeletePlaylist = viewModel::deletePlaylist,
            onOpenPlaylist = viewModel::openPlaylistDetail,
            onClosePlaylist = viewModel::closePlaylistDetail,
            onRemoveFromPlaylist = viewModel::removeTrackFromPlaylist
        )
    }
}
