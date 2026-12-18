package com.example.data.repository

import com.example.data.local.LibraryDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.toLikedEntity
import com.example.data.local.toMediaTrack
import com.example.data.local.toPlaylistTrackEntity
import com.example.data.local.toRecentEntity
import com.example.model.MediaTrack
import com.example.model.PlaylistSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class LibraryRepository(private val dao: LibraryDao) {
    val likedTracks: Flow<List<MediaTrack>> = dao.getLikedTracks()
        .map { list -> list.map { it.toMediaTrack() } }

    val likedIds: Flow<Set<String>> = dao.getLikedTrackIds()
        .map { it.toSet() }

    val recentTracks: Flow<List<MediaTrack>> = dao.getRecentTracks()
        .map { list -> list.map { it.toMediaTrack() } }

    val playlists: Flow<List<PlaylistSummary>> = combine(
        dao.getPlaylists(),
        dao.getAllPlaylistTracks()
    ) { playlists, tracks ->
        val grouped = tracks.groupBy { it.playlistId }
        playlists.map { playlist ->
            val entries = grouped[playlist.id].orEmpty()
            PlaylistSummary(
                id = playlist.id,
                name = playlist.name,
                trackCount = entries.size,
                coverUrl = entries.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl,
                createdAt = playlist.createdAt
            )
        }
    }

    fun tracksForPlaylist(playlistId: Long): Flow<List<MediaTrack>> =
        dao.getTracksForPlaylist(playlistId).map { list -> list.map { it.toMediaTrack() } }

    suspend fun toggleLike(track: MediaTrack, isCurrentlyLiked: Boolean) {
        if (isCurrentlyLiked) {
            dao.deleteLiked(track.id)
        } else {
            dao.insertLiked(track.toLikedEntity())
        }
    }

    suspend fun recordRecent(track: MediaTrack) {
        dao.upsertRecent(track.toRecentEntity())
    }

    suspend fun clearHistory() {
        dao.clearHistory()
    }

    suspend fun createPlaylist(name: String): Long {
        return dao.insertPlaylist(PlaylistEntity(name = name.trim()))
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deleteTracksByPlaylist(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, track: MediaTrack) {
        dao.insertPlaylistTrack(track.toPlaylistTrackEntity(playlistId))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        dao.removePlaylistTrack(playlistId, trackId)
    }
}
