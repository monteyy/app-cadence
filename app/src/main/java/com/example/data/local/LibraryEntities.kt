package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.MediaKind
import com.example.model.MediaTrack
import com.example.model.StreamSource

@Entity(tableName = "liked_tracks")
data class LikedTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val artistHandle: String,
    val artworkUrl: String?,
    val streamUrl: String,
    val durationSeconds: Int,
    val genre: String,
    val source: String,
    val kind: String,
    val bitrateKbps: Int,
    val codec: String,
    val country: String,
    val homepageUrl: String,
    val likedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_tracks")
data class RecentTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val artistHandle: String,
    val artworkUrl: String?,
    val streamUrl: String,
    val durationSeconds: Int,
    val genre: String,
    val source: String,
    val kind: String,
    val bitrateKbps: Int,
    val codec: String,
    val country: String,
    val homepageUrl: String,
    val playedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"]
)
data class PlaylistTrackEntity(
    val playlistId: Long,
    val trackId: String,
    val title: String,
    val artist: String,
    val artistHandle: String,
    val artworkUrl: String?,
    val streamUrl: String,
    val durationSeconds: Int,
    val genre: String,
    val source: String,
    val kind: String,
    val bitrateKbps: Int,
    val codec: String,
    val country: String,
    val homepageUrl: String,
    val addedAt: Long = System.currentTimeMillis()
)

fun LikedTrackEntity.toMediaTrack(): MediaTrack = MediaTrack(
    id = id,
    title = title,
    artist = artist,
    artistHandle = artistHandle,
    artworkUrl = artworkUrl,
    streamUrl = streamUrl,
    durationSeconds = durationSeconds,
    genre = genre,
    source = runCatching { StreamSource.valueOf(source) }.getOrDefault(StreamSource.AUDIUS),
    kind = runCatching { MediaKind.valueOf(kind) }.getOrDefault(MediaKind.TRACK),
    bitrateKbps = bitrateKbps,
    codec = codec,
    country = country,
    homepageUrl = homepageUrl
)

fun RecentTrackEntity.toMediaTrack(): MediaTrack = MediaTrack(
    id = id,
    title = title,
    artist = artist,
    artistHandle = artistHandle,
    artworkUrl = artworkUrl,
    streamUrl = streamUrl,
    durationSeconds = durationSeconds,
    genre = genre,
    source = runCatching { StreamSource.valueOf(source) }.getOrDefault(StreamSource.AUDIUS),
    kind = runCatching { MediaKind.valueOf(kind) }.getOrDefault(MediaKind.TRACK),
    bitrateKbps = bitrateKbps,
    codec = codec,
    country = country,
    homepageUrl = homepageUrl
)

fun PlaylistTrackEntity.toMediaTrack(): MediaTrack = MediaTrack(
    id = trackId,
    title = title,
    artist = artist,
    artistHandle = artistHandle,
    artworkUrl = artworkUrl,
    streamUrl = streamUrl,
    durationSeconds = durationSeconds,
    genre = genre,
    source = runCatching { StreamSource.valueOf(source) }.getOrDefault(StreamSource.AUDIUS),
    kind = runCatching { MediaKind.valueOf(kind) }.getOrDefault(MediaKind.TRACK),
    bitrateKbps = bitrateKbps,
    codec = codec,
    country = country,
    homepageUrl = homepageUrl
)

fun MediaTrack.toLikedEntity(): LikedTrackEntity = LikedTrackEntity(
    id = id,
    title = title,
    artist = artist,
    artistHandle = artistHandle,
    artworkUrl = artworkUrl,
    streamUrl = streamUrl,
    durationSeconds = durationSeconds,
    genre = genre,
    source = source.name,
    kind = kind.name,
    bitrateKbps = bitrateKbps,
    codec = codec,
    country = country,
    homepageUrl = homepageUrl
)

fun MediaTrack.toRecentEntity(): RecentTrackEntity = RecentTrackEntity(
    id = id,
    title = title,
    artist = artist,
    artistHandle = artistHandle,
    artworkUrl = artworkUrl,
    streamUrl = streamUrl,
    durationSeconds = durationSeconds,
    genre = genre,
    source = source.name,
    kind = kind.name,
    bitrateKbps = bitrateKbps,
    codec = codec,
    country = country,
    homepageUrl = homepageUrl
)

fun MediaTrack.toPlaylistTrackEntity(playlistId: Long): PlaylistTrackEntity = PlaylistTrackEntity(
    playlistId = playlistId,
    trackId = id,
    title = title,
    artist = artist,
    artistHandle = artistHandle,
    artworkUrl = artworkUrl,
    streamUrl = streamUrl,
    durationSeconds = durationSeconds,
    genre = genre,
    source = source.name,
    kind = kind.name,
    bitrateKbps = bitrateKbps,
    codec = codec,
    country = country,
    homepageUrl = homepageUrl
)
