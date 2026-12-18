package com.example

import android.app.Application
import com.example.data.local.CadenceDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.LibraryRepository
import com.example.player.PlaybackController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CadenceApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var catalogRepository: CatalogRepository
        private set

    lateinit var libraryRepository: LibraryRepository
        private set

    lateinit var preferencesRepository: PreferencesRepository
        private set

    lateinit var playbackController: PlaybackController
        private set

    override fun onCreate() {
        super.onCreate()
        val database = CadenceDatabase.getInstance(this)
        catalogRepository = CatalogRepository()
        libraryRepository = LibraryRepository(database.libraryDao())
        preferencesRepository = PreferencesRepository(this)
        playbackController = PlaybackController(this) { track ->
            appScope.launch {
                libraryRepository.recordRecent(track)
            }
        }
    }
}
