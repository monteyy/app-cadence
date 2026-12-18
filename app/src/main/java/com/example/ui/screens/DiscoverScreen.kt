package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GenreCatalog
import com.example.model.LoadState
import com.example.model.MediaTrack
import com.example.player.PlaybackUiState
import com.example.ui.DiscoverUiState
import com.example.ui.components.EqualizerBars
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.FeaturedTrackCard
import com.example.ui.components.LiveBadge
import com.example.ui.components.ShimmerTrackList
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.cadenceGlass

@Composable
fun DiscoverScreen(
    uiState: DiscoverUiState,
    playbackState: PlaybackUiState,
    likedIds: Set<String>,
    bottomPadding: PaddingValues,
    onSelectGenre: (String) -> Unit,
    onRetryTracks: () -> Unit,
    onRetryRadio: () -> Unit,
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    onAddToQueue: (MediaTrack) -> Unit,
    onOpenLegalSettings: () -> Unit,
    onViewAllRadio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tracksList = (uiState.tracksState as? LoadState.Success)?.data.orEmpty()
    val heroTrack = tracksList.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("discover_screen"),
        contentPadding = PaddingValues(
            top = 8.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        )
    ) {
        // Editorial top bar
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.legal_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onOpenLegalSettings,
                    modifier = Modifier.testTag("legal_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.cd_legal_info),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Hero Banner
        item(key = "hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .height(212.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(enabled = heroTrack != null) {
                        if (heroTrack != null) {
                            onPlayTrack(heroTrack, tracksList)
                        }
                    }
                    .testTag("hero_banner")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_studio_1797614874135),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xEE0E0D0C),
                                    Color(0xAA0E0D0C),
                                    Color(0x330E0D0C)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = Color.Transparent,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.cadenceGlass(
                            shape = RoundedCornerShape(999.dp),
                            emphasized = true
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.hero_eyebrow),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.hero_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFFF5F0E8),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = heroTrack?.let { "Up next: ${it.title} — ${it.artist}" }
                                ?: stringResource(R.string.hero_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD6CEC3),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (heroTrack != null) {
                                    onPlayTrack(heroTrack, tracksList)
                                } else {
                                    onRetryTracks()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("hero_play_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.hero_cta),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Genre filter chips
        item(key = "genres") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(GenreCatalog.discoverGenres, key = { it }) { genre ->
                    val selected = uiState.selectedGenre == genre
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectGenre(genre) },
                        label = {
                            Text(
                                text = GenreCatalog.displayGenreLabel(genre),
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = null,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("genre_chip_${genre.lowercase()}")
                    )
                }
            }
        }

        // Trending spotlight carousel
        when (val state = uiState.tracksState) {
            is LoadState.Loading -> {
                item(key = "loading_tracks") {
                    SectionHeading(title = stringResource(R.string.section_trending))
                    ShimmerTrackList(count = 5)
                }
            }
            is LoadState.Error -> {
                item(key = "error_tracks") {
                    ErrorStateCard(
                        message = state.message,
                        onRetry = onRetryTracks
                    )
                }
            }
            is LoadState.Success -> {
                val featured = state.data.take(10)
                val remaining = state.data.drop(10).ifEmpty { state.data }

                item(key = "trending_title") {
                    SectionHeading(
                        title = if (uiState.selectedGenre == "All") {
                            stringResource(R.string.section_trending)
                        } else {
                            "Trending ${GenreCatalog.displayGenreLabel(uiState.selectedGenre)}"
                        },
                        subtitle = "Audius Open Protocol"
                    )
                }

                item(key = "trending_carousel") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(featured, key = { it.id }) { track ->
                            FeaturedTrackCard(
                                track = track,
                                isCurrent = playbackState.currentTrack?.id == track.id,
                                isPlaying = playbackState.isPlaying,
                                onClick = { onPlayTrack(track, state.data) }
                            )
                        }
                    }
                }

                // Featured live radio strip
                item(key = "radio_strip_header") {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.section_live_radio),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "HTTPS public broadcasters",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "See all",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onViewAllRadio)
                                .padding(horizontal = 10.dp, vertical = 12.dp)
                                .testTag("see_all_radio_button")
                        )
                    }
                }

                when (val radioState = uiState.featuredRadioState) {
                    is LoadState.Success -> {
                        item(key = "radio_carousel") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(radioState.data, key = { it.id }) { station ->
                                    RadioMiniCard(
                                        station = station,
                                        isCurrent = playbackState.currentTrack?.id == station.id,
                                        isPlaying = playbackState.isPlaying,
                                        onClick = { onPlayTrack(station, radioState.data) }
                                    )
                                }
                            }
                        }
                    }
                    is LoadState.Error -> {
                        item(key = "radio_error") {
                            ErrorStateCard(
                                message = radioState.message,
                                onRetry = onRetryRadio
                            )
                        }
                    }
                    is LoadState.Loading -> Unit
                }

                // Top streams vertical list
                item(key = "top_streams_title") {
                    Spacer(modifier = Modifier.height(16.dp))
                    SectionHeading(
                        title = stringResource(R.string.section_top_streams),
                        subtitle = "${remaining.size} full-length open tracks"
                    )
                }

                items(remaining, key = { "row_${it.id}" }) { track ->
                    TrackRowItem(
                        track = track,
                        isCurrent = playbackState.currentTrack?.id == track.id,
                        isPlaying = playbackState.isPlaying,
                        isLiked = likedIds.contains(track.id),
                        onClick = { onPlayTrack(track, state.data) },
                        onToggleLike = { onToggleLike(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String? = null) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RadioMiniCard(
    station: MediaTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .width(216.dp)
            .cadenceGlass(shape = cardShape, emphasized = isCurrent)
            .clickable(onClick = onClick)
            .testTag("radio_mini_card_${station.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackArtwork(
                url = station.artworkUrl,
                contentDescription = station.title,
                cornerRadius = 10.dp,
                isRadio = true,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                LiveBadge()
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = station.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = station.country.ifBlank { station.genre },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    EqualizerBars(
                        isPlaying = isPlaying,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
