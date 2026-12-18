package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.LibraryRepository
import com.example.model.LoadState
import com.example.model.MediaTrack
import com.example.model.PlaylistSummary
import com.example.model.SurfaceStyle
import com.example.model.ThemePreference
import com.example.player.PlaybackController
import com.example.player.PlaybackUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppDestination(val route: String) {
    DISCOVER("discover"),
    SEARCH("search"),
    RADIO("radio"),
    LIBRARY("library")
}

data class DiscoverUiState(
    val selectedGenre: String = "All",
    val tracksState: LoadState<List<MediaTrack>> = LoadState.Loading,
    val featuredRadioState: LoadState<List<MediaTrack>> = LoadState.Loading
)

data class SearchUiState(
    val query: String = "",
    val searchRadio: Boolean = false,
    val resultsState: LoadState<List<MediaTrack>> = LoadState.Success(emptyList())
)

data class RadioUiState(
    val selectedTag: String = "chill",
    val stationsState: LoadState<List<MediaTrack>> = LoadState.Loading
)

class CadenceViewModel(
    private val catalogRepository: CatalogRepository,
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val playbackController: PlaybackController
) : ViewModel() {

    val playbackState: StateFlow<PlaybackUiState> = playbackController.state

    val likedTracks: StateFlow<List<MediaTrack>> = libraryRepository.likedTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val likedIds: StateFlow<Set<String>> = libraryRepository.likedIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val recentTracks: StateFlow<List<MediaTrack>> = libraryRepository.recentTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<PlaylistSummary>> = libraryRepository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val themePreference: StateFlow<ThemePreference> = preferencesRepository.themePreference
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemePreference.DARK)

    val surfaceStyle: StateFlow<SurfaceStyle> = preferencesRepository.surfaceStyle
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SurfaceStyle.FROSTED)

    val reduceMotion: StateFlow<Boolean> = preferencesRepository.reduceMotion
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _discoverState = MutableStateFlow(DiscoverUiState())
    val discoverState: StateFlow<DiscoverUiState> = _discoverState.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _radioState = MutableStateFlow(RadioUiState())
    val radioState: StateFlow<RadioUiState> = _radioState.asStateFlow()

    private val _activePlaylistId = MutableStateFlow<Long?>(null)
    val activePlaylistId: StateFlow<Long?> = _activePlaylistId.asStateFlow()

    private val _activePlaylistTracks = MutableStateFlow<List<MediaTrack>>(emptyList())
    val activePlaylistTracks: StateFlow<List<MediaTrack>> = _activePlaylistTracks.asStateFlow()

    private var searchJob: Job? = null
    private var playlistObserveJob: Job? = null

    init {
        loadDiscover("All")
        loadFeaturedRadio()
        loadRadioStations("chill")
    }

    fun selectDiscoverGenre(genre: String) {
        if (_discoverState.value.selectedGenre == genre && _discoverState.value.tracksState is LoadState.Success) {
            return
        }
        loadDiscover(genre)
    }

    fun loadDiscover(genre: String = _discoverState.value.selectedGenre) {
        _discoverState.update { it.copy(selectedGenre = genre, tracksState = LoadState.Loading) }
        viewModelScope.launch {
            val result = catalogRepository.getTrendingTracks(genre = genre, limit = 25)
            _discoverState.update { state ->
                result.fold(
                    onSuccess = { list -> state.copy(tracksState = LoadState.Success(list)) },
                    onFailure = { err ->
                        state.copy(
                            tracksState = LoadState.Error(
                                err.message ?: "Could not load tracks. Check your connection."
                            )
                        )
                    }
                )
            }
        }
    }

    fun loadFeaturedRadio() {
        _discoverState.update { it.copy(featuredRadioState = LoadState.Loading) }
        viewModelScope.launch {
            val result = catalogRepository.getRadioStations(tag = "chill", limit = 12)
            _discoverState.update { state ->
                result.fold(
                    onSuccess = { list -> state.copy(featuredRadioState = LoadState.Success(list)) },
                    onFailure = { err ->
                        state.copy(
                            featuredRadioState = LoadState.Error(
                                err.message ?: "Could not load live radio stations."
                            )
                        )
                    }
                )
            }
        }
    }

    fun selectRadioTag(tag: String) {
        loadRadioStations(tag)
    }

    fun loadRadioStations(tag: String = _radioState.value.selectedTag) {
        _radioState.update { it.copy(selectedTag = tag, stationsState = LoadState.Loading) }
        viewModelScope.launch {
            val result = catalogRepository.getRadioStations(tag = tag, limit = 25)
            _radioState.update { state ->
                result.fold(
                    onSuccess = { list -> state.copy(stationsState = LoadState.Success(list)) },
                    onFailure = { err ->
                        state.copy(
                            stationsState = LoadState.Error(
                                err.message ?: "Unable to fetch live stations."
                            )
                        )
                    }
                )
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchState.update { it.copy(query = query) }
        scheduleSearch()
    }

    fun onSearchTabChanged(searchRadio: Boolean) {
        if (_searchState.value.searchRadio == searchRadio) return
        _searchState.update { it.copy(searchRadio = searchRadio) }
        if (_searchState.value.query.isNotBlank()) {
            scheduleSearch(immediate = true)
        }
    }

    fun executeGenreSearch(genre: String) {
        _searchState.update { it.copy(query = genre, searchRadio = false) }
        scheduleSearch(immediate = true)
    }

    fun retrySearch() {
        scheduleSearch(immediate = true)
    }

    private fun scheduleSearch(immediate: Boolean = false) {
        searchJob?.cancel()
        val query = _searchState.value.query.trim()
        val isRadio = _searchState.value.searchRadio
        if (query.isEmpty()) {
            _searchState.update { it.copy(resultsState = LoadState.Success(emptyList())) }
            return
        }
        searchJob = viewModelScope.launch {
            if (!immediate) delay(350L)
            _searchState.update { it.copy(resultsState = LoadState.Loading) }
            val result = if (isRadio) {
                catalogRepository.getRadioStations(query = query, limit = 25)
            } else {
                catalogRepository.searchTracks(query = query, limit = 25)
            }
            _searchState.update { state ->
                result.fold(
                    onSuccess = { list -> state.copy(resultsState = LoadState.Success(list)) },
                    onFailure = { err ->
                        state.copy(
                            resultsState = LoadState.Error(
                                err.message ?: "Search failed. Please try again."
                            )
                        )
                    }
                )
            }
        }
    }

    // Playback actions
    fun playTrack(track: MediaTrack, queue: List<MediaTrack> = listOf(track)) {
        playbackController.playTrack(track, queue)
    }

    fun togglePlayPause() = playbackController.togglePlayPause()
    fun skipNext() = playbackController.skipNext()
    fun skipPrevious() = playbackController.skipPrevious()
    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)
    fun toggleShuffle() = playbackController.toggleShuffle()
    fun cycleRepeatMode() = playbackController.cycleRepeatMode()
    fun jumpToQueueIndex(index: Int) = playbackController.jumpToQueueIndex(index)
    fun removeFromQueue(index: Int) = playbackController.removeFromQueue(index)
    fun addToQueue(track: MediaTrack) = playbackController.addToQueue(track)
    fun clearPlaybackError() = playbackController.clearError()

    // Library actions
    fun toggleLike(track: MediaTrack) {
        val isLiked = likedIds.value.contains(track.id)
        viewModelScope.launch {
            libraryRepository.toggleLike(track, isLiked)
        }
    }

    fun createPlaylist(name: String, initialTrack: MediaTrack? = null) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val id = libraryRepository.createPlaylist(clean)
            if (initialTrack != null) {
                libraryRepository.addTrackToPlaylist(id, initialTrack)
            }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            libraryRepository.deletePlaylist(playlistId)
            if (_activePlaylistId.value == playlistId) {
                closePlaylistDetail()
            }
        }
    }

    fun addTrackToPlaylist(playlistId: Long, track: MediaTrack) {
        viewModelScope.launch {
            libraryRepository.addTrackToPlaylist(playlistId, track)
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            libraryRepository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun openPlaylistDetail(playlistId: Long) {
        _activePlaylistId.value = playlistId
        playlistObserveJob?.cancel()
        playlistObserveJob = viewModelScope.launch {
            libraryRepository.tracksForPlaylist(playlistId).collect { list ->
                _activePlaylistTracks.value = list
            }
        }
    }

    fun closePlaylistDetail() {
        playlistObserveJob?.cancel()
        playlistObserveJob = null
        _activePlaylistId.value = null
        _activePlaylistTracks.value = emptyList()
    }

    fun clearHistory() {
        viewModelScope.launch {
            libraryRepository.clearHistory()
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch {
            preferencesRepository.setThemePreference(preference)
        }
    }

    fun setSurfaceStyle(style: SurfaceStyle) {
        viewModelScope.launch {
            preferencesRepository.setSurfaceStyle(style)
        }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setReduceMotion(enabled)
        }
    }

    class Factory(
        private val catalogRepository: CatalogRepository,
        private val libraryRepository: LibraryRepository,
        private val preferencesRepository: PreferencesRepository,
        private val playbackController: PlaybackController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CadenceViewModel(
                catalogRepository,
                libraryRepository,
                preferencesRepository,
                playbackController
            ) as T
        }
    }
}
