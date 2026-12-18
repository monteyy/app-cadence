package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.cadenceGlass
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GenreCatalog
import com.example.model.LoadState
import com.example.model.MediaTrack
import com.example.player.PlaybackUiState
import com.example.ui.RadioUiState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LiveBadge
import com.example.ui.components.ShimmerTrackList
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRowItem
import kotlin.math.sin

@Composable
fun RadioScreen(
    uiState: RadioUiState,
    playbackState: PlaybackUiState,
    likedIds: Set<String>,
    bottomPadding: PaddingValues,
    onSelectTag: (String) -> Unit,
    onRetry: () -> Unit,
    onPlayStation: (MediaTrack, List<MediaTrack>) -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    val stations = (uiState.stationsState as? LoadState.Success)?.data.orEmpty()
    val spotlight = stations.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("radio_screen"),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        )
    ) {
        item(key = "radio_header") {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                Text(
                    text = "Live Radio Tuner",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Verified HTTPS public streams worldwide",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Tuner Spotlight card with live sine wave canvas
        item(key = "radio_spotlight") {
            val waveColor = MaterialTheme.colorScheme.tertiary
            val amberColor = MaterialTheme.colorScheme.primary
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(176.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF142420), Color(0xFF181614), Color(0xFF2B2012))
                        )
                    )
                    .cadenceGlass(shape = RoundedCornerShape(22.dp), emphasized = false)
                    .clickable(enabled = spotlight != null) {
                        if (spotlight != null) onPlayStation(spotlight, stations)
                    }
                    .testTag("radio_spotlight_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val path1 = Path()
                            val path2 = Path()
                            val midY = size.height * 0.56f
                            val steps = 72
                            for (i in 0..steps) {
                                val x = size.width * (i.toFloat() / steps)
                                val t = i * 0.16f
                                val y1 = midY + sin(t) * 26f + sin(t * 0.4f) * 14f
                                val y2 = midY + sin(t + 1.4f) * 18f
                                if (i == 0) {
                                    path1.moveTo(x, y1)
                                    path2.moveTo(x, y2)
                                } else {
                                    path1.lineTo(x, y1)
                                    path2.lineTo(x, y2)
                                }
                            }
                            val stroke1 = Stroke(width = 3f)
                            val stroke2 = Stroke(width = 2f)
                            onDrawBehind {
                                drawPath(path1, color = waveColor.copy(alpha = 0.28f), style = stroke1)
                                drawPath(path2, color = amberColor.copy(alpha = 0.22f), style = stroke2)
                                val tickCount = 24
                                for (i in 0..tickCount) {
                                    val tx = size.width * (i.toFloat() / tickCount)
                                    val tickH = if (i % 4 == 0) 14f else 7f
                                    drawLine(
                                        color = Color.White.copy(alpha = 0.12f),
                                        start = Offset(tx, size.height - tickH),
                                        end = Offset(tx, size.height),
                                        strokeWidth = 2f
                                    )
                                }
                            }
                        }
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrackArtwork(
                        url = spotlight?.artworkUrl,
                        contentDescription = spotlight?.title ?: "Live radio",
                        cornerRadius = 16.dp,
                        isRadio = true,
                        modifier = Modifier.size(86.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        LiveBadge()
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = spotlight?.title ?: "Tuning public airwaves…",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(0xFFF5F0E8),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = spotlight?.artist ?: "Select a genre below to stream live",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD6CEC3),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (spotlight != null) onPlayStation(spotlight, stations) else onRetry()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = Color(0xFF0E0D0C)
                            ),
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("radio_tune_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Tune In",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Tag filter row
        item(key = "radio_tags") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(GenreCatalog.radioTags, key = { it }) { tag ->
                    val selected = uiState.selectedTag == tag
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectTag(tag) },
                        label = {
                            Text(
                                text = GenreCatalog.displayGenreLabel(tag),
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                            selectedLabelColor = Color(0xFF0E0D0C),
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = null,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("radio_tag_$tag")
                    )
                }
            }
        }

        when (val state = uiState.stationsState) {
            is LoadState.Loading -> {
                item(key = "radio_loading") {
                    Spacer(modifier = Modifier.height(8.dp))
                    ShimmerTrackList(count = 7)
                }
            }
            is LoadState.Error -> {
                item(key = "radio_err") {
                    ErrorStateCard(message = state.message, onRetry = onRetry)
                }
            }
            is LoadState.Success -> {
                if (state.data.isEmpty()) {
                    item(key = "radio_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.Radio,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No verified HTTPS stations found for this tag.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(state.data, key = { it.id }) { station ->
                        TrackRowItem(
                            track = station,
                            isCurrent = playbackState.currentTrack?.id == station.id,
                            isPlaying = playbackState.isPlaying,
                            isLiked = likedIds.contains(station.id),
                            onClick = { onPlayStation(station, state.data) },
                            onToggleLike = { onToggleLike(station) },
                            onAddToPlaylist = { onAddToPlaylist(station) },
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
