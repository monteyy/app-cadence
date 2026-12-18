package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MediaTrack
import com.example.model.PlaylistSummary
import com.example.player.PlaybackUiState
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRowItem

@Composable
fun LibraryScreen(
    likedTracks: List<MediaTrack>,
    likedIds: Set<String>,
    recentTracks: List<MediaTrack>,
    playlists: List<PlaylistSummary>,
    activePlaylistId: Long?,
    activePlaylistTracks: List<MediaTrack>,
    playbackState: PlaybackUiState,
    bottomPadding: PaddingValues,
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    onAddToQueue: (MediaTrack) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onClosePlaylist: () -> Unit,
    onRemoveFromPlaylist: (Long, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val activePlaylist = playlists.find { it.id == activePlaylistId }

    if (activePlaylist != null) {
        BackHandler(onBack = onClosePlaylist)
        PlaylistDetailScreen(
            playlist = activePlaylist,
            tracks = activePlaylistTracks,
            likedIds = likedIds,
            playbackState = playbackState,
            bottomPadding = bottomPadding,
            onBack = onClosePlaylist,
            onPlayTrack = onPlayTrack,
            onToggleLike = onToggleLike,
            onAddToQueue = onAddToQueue,
            onRemoveTrack = { trackId -> onRemoveFromPlaylist(activePlaylist.id, trackId) },
            onDeletePlaylist = { onDeletePlaylist(activePlaylist.id) },
            modifier = modifier
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("library_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.nav_library),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Saved locally",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                val tabs = listOf(
                    stringResource(R.string.tab_liked),
                    stringResource(R.string.tab_playlists),
                    stringResource(R.string.tab_recent)
                )
                tabs.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        modifier = Modifier.testTag("library_tab_$index")
                    ) {
                        Text(label)
                    }
                }
            }

            when (selectedTab) {
                0 -> TrackCollectionTab(
                    tracks = likedTracks,
                    likedIds = likedIds,
                    playbackState = playbackState,
                    emptyTitle = stringResource(R.string.empty_liked_title),
                    emptyBody = stringResource(R.string.empty_liked_body),
                    bottomPadding = bottomPadding,
                    onPlayTrack = onPlayTrack,
                    onToggleLike = onToggleLike,
                    onAddToPlaylist = onAddToPlaylist,
                    onAddToQueue = onAddToQueue
                )
                1 -> PlaylistsTab(
                    playlists = playlists,
                    bottomPadding = bottomPadding,
                    onOpenPlaylist = onOpenPlaylist,
                    onDeletePlaylist = onDeletePlaylist,
                    onCreateClick = { showCreateDialog = true }
                )
                2 -> TrackCollectionTab(
                    tracks = recentTracks,
                    likedIds = likedIds,
                    playbackState = playbackState,
                    emptyTitle = stringResource(R.string.empty_recent_title),
                    emptyBody = stringResource(R.string.empty_recent_body),
                    bottomPadding = bottomPadding,
                    onPlayTrack = onPlayTrack,
                    onToggleLike = onToggleLike,
                    onAddToPlaylist = onAddToPlaylist,
                    onAddToQueue = onAddToQueue
                )
            }
        }

        if (selectedTab == 1) {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = bottomPadding.calculateBottomPadding() + 18.dp)
                    .testTag("create_playlist_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_create_playlist)
                )
            }
        }
    }

    if (showCreateDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name ->
                onCreatePlaylist(name)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun TrackCollectionTab(
    tracks: List<MediaTrack>,
    likedIds: Set<String>,
    playbackState: PlaybackUiState,
    emptyTitle: String,
    emptyBody: String,
    bottomPadding: PaddingValues,
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    onAddToQueue: (MediaTrack) -> Unit
) {
    if (tracks.isEmpty()) {
        EmptyLibraryState(
            title = emptyTitle,
            body = emptyBody,
            bottomPadding = bottomPadding
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 8.dp,
            end = 8.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        ),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "actions_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onPlayTrack(tracks.first(), tracks) },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play All")
                }
                OutlinedButton(
                    onClick = {
                        val shuffled = tracks.shuffled()
                        onPlayTrack(shuffled.first(), shuffled)
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Shuffle")
                }
            }
        }
        items(tracks, key = { it.id }) { track ->
            TrackRowItem(
                track = track,
                isCurrent = playbackState.currentTrack?.id == track.id,
                isPlaying = playbackState.isPlaying,
                isLiked = likedIds.contains(track.id),
                onClick = { onPlayTrack(track, tracks) },
                onToggleLike = { onToggleLike(track) },
                onAddToPlaylist = { onAddToPlaylist(track) },
                onAddToQueue = { onAddToQueue(track) }
            )
        }
    }
}

@Composable
private fun PlaylistsTab(
    playlists: List<PlaylistSummary>,
    bottomPadding: PaddingValues,
    onOpenPlaylist: (Long) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onCreateClick: () -> Unit
) {
    if (playlists.isEmpty()) {
        EmptyLibraryState(
            title = stringResource(R.string.empty_playlists_title),
            body = stringResource(R.string.empty_playlists_body),
            bottomPadding = bottomPadding,
            actionLabel = "Create Playlist",
            onAction = onCreateClick
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 6.dp,
            bottom = bottomPadding.calculateBottomPadding() + 88.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(playlists, key = { it.id }) { playlist ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onOpenPlaylist(playlist.id) }
                    .testTag("playlist_card_${playlist.id}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (playlist.coverUrl != null) {
                        TrackArtwork(
                            url = playlist.coverUrl,
                            contentDescription = playlist.name,
                            cornerRadius = 12.dp,
                            modifier = Modifier.size(56.dp)
                        )
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.QueueMusic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${playlist.trackCount} ${if (playlist.trackCount == 1) "item" else "items"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onDeletePlaylist(playlist.id) },
                        modifier = Modifier.testTag("delete_playlist_${playlist.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.dialog_delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistDetailScreen(
    playlist: PlaylistSummary,
    tracks: List<MediaTrack>,
    likedIds: Set<String>,
    playbackState: PlaybackUiState,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onAddToQueue: (MediaTrack) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onDeletePlaylist: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 8.dp)
            .testTag("playlist_detail_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("playlist_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${tracks.size} ${if (tracks.size == 1) "item" else "items"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDeletePlaylist) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.dialog_delete),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }

        if (tracks.isEmpty()) {
            EmptyLibraryState(
                title = "Playlist is empty",
                body = "Use the overflow menu on any track or station to add it here.",
                bottomPadding = bottomPadding
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 8.dp,
                    end = 8.dp,
                    bottom = bottomPadding.calculateBottomPadding() + 24.dp
                )
            ) {
                item(key = "play_playlist") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onPlayTrack(tracks.first(), tracks) },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Play All")
                        }
                        OutlinedButton(
                            onClick = {
                                val shuffled = tracks.shuffled()
                                onPlayTrack(shuffled.first(), shuffled)
                            },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Shuffle")
                        }
                    }
                }
                items(tracks, key = { it.id }) { track ->
                    TrackRowItem(
                        track = track,
                        isCurrent = playbackState.currentTrack?.id == track.id,
                        isPlaying = playbackState.isPlaying,
                        isLiked = likedIds.contains(track.id),
                        onClick = { onPlayTrack(track, tracks) },
                        onToggleLike = { onToggleLike(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onRemove = { onRemoveTrack(track.id) },
                        removeLabel = "Remove from playlist"
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryState(
    title: String,
    body: String,
    bottomPadding: PaddingValues,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 32.dp,
                end = 32.dp,
                bottom = bottomPadding.calculateBottomPadding() + 48.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_library_1797614874818),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(170.dp)
                .clip(RoundedCornerShape(22.dp))
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onAction, shape = RoundedCornerShape(999.dp)) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_new_playlist)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text(stringResource(R.string.dialog_playlist_name_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("playlist_name_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name.trim()) },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("playlist_create_confirm")
            ) {
                Text(stringResource(R.string.dialog_create))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        }
    )
}
