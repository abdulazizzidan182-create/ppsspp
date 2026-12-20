package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ConsoleFeedback
import com.example.data.local.PpssppDatabase
import com.example.data.local.SettingsStore
import com.example.data.model.ControlLayoutConfig
import com.example.data.model.EmulatorSettings
import com.example.data.model.GameEntry
import com.example.data.model.LibraryTab
import com.example.data.model.SaveStateSlot
import com.example.data.repository.PpssppRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppScreen {
    data object Home : AppScreen
    data class Emulator(val game: GameEntry) : AppScreen
    data object Settings : AppScreen
    data object LayoutEditor : AppScreen
    data class GameDetail(val gameId: Long) : AppScreen
}

class PpssppViewModel(application: Application) : AndroidViewModel(application) {
    private val db = PpssppDatabase.getInstance(application)
    private val settingsStore = SettingsStore(application)
    val repository = PpssppRepository(application, db.ppssppDao(), settingsStore)
    val feedback = ConsoleFeedback(application)

    private val _selectedTab = MutableStateFlow(LibraryTab.HOMEBREW)
    val selectedTab: StateFlow<LibraryTab> = _selectedTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Home)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _selectedDetailGameId = MutableStateFlow<Long?>(null)

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage = _snackbarMessage.asSharedFlow()

    val settings: StateFlow<EmulatorSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EmulatorSettings())

    val controlLayout: StateFlow<ControlLayoutConfig> = repository.layoutFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ControlLayoutConfig())

    val allGames: StateFlow<List<GameEntry>> = repository.allGames
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visibleGames: StateFlow<List<GameEntry>> = combine(
        repository.allGames,
        _selectedTab,
        _searchQuery
    ) { all, tab, query ->
        val filteredByTab = when (tab) {
            LibraryTab.RECENT -> all.filter { it.lastPlayedMs > 0L }.sortedByDescending { it.lastPlayedMs }
            LibraryTab.GAMES -> all.filter { !it.isHomebrew }
            LibraryTab.HOMEBREW -> all.filter { it.isHomebrew }
        }
        if (query.isBlank()) {
            filteredByTab
        } else {
            val q = query.trim().lowercase()
            filteredByTab.filter {
                it.title.lowercase().contains(q) ||
                    it.discId.lowercase().contains(q) ||
                    it.format.lowercase().contains(q)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeSaveStates: StateFlow<List<SaveStateSlot>> = combine(
        _currentScreen,
        _selectedDetailGameId
    ) { screen, detailId ->
        when (screen) {
            is AppScreen.Emulator -> screen.game.id
            is AppScreen.GameDetail -> screen.gameId
            else -> detailId
        }
    }.flatMapLatest { gameId ->
        if (gameId != null) repository.observeSaveStates(gameId) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectTab(tab: LibraryTab) {
        _selectedTab.value = tab
        tickSound()
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openGameDetail(game: GameEntry) {
        _selectedDetailGameId.value = game.id
        _currentScreen.value = AppScreen.GameDetail(game.id)
        tickSound()
    }

    fun launchGame(game: GameEntry) {
        _selectedDetailGameId.value = game.id
        _currentScreen.value = AppScreen.Emulator(game)
        feedback.tapHaptic(settings.value.hapticFeedback, strong = true)
        feedback.playTone(settings.value.soundEnabled, settings.value.masterVolume, 660.0, 70)
    }

    fun openSettings() {
        _currentScreen.value = AppScreen.Settings
        tickSound()
    }

    fun openLayoutEditor() {
        _currentScreen.value = AppScreen.LayoutEditor
        tickSound()
    }

    fun navigateBack(): Boolean {
        return when (_currentScreen.value) {
            is AppScreen.Home -> false
            is AppScreen.LayoutEditor -> {
                _currentScreen.value = AppScreen.Settings
                true
            }
            else -> {
                _currentScreen.value = AppScreen.Home
                true
            }
        }
    }

    fun importRomUri(uri: Uri) {
        viewModelScope.launch {
            _isScanning.value = true
            repository.importRomUri(uri)
                .onSuccess { entry ->
                    _selectedTab.value = LibraryTab.GAMES
                    _snackbarMessage.tryEmit("Imported ${entry.title} (${entry.discId})")
                    feedback.playTone(settings.value.soundEnabled, settings.value.masterVolume, 780.0, 60)
                }
                .onFailure {
                    _snackbarMessage.tryEmit("Could not read selected file")
                }
            _isScanning.value = false
        }
    }

    fun scanFolder(treeUri: Uri) {
        viewModelScope.launch {
            _isScanning.value = true
            repository.scanFolderTree(treeUri)
                .onSuccess { count ->
                    _selectedTab.value = LibraryTab.GAMES
                    val msg = if (count > 0) "Added $count PSP image(s) from folder" else "No new .ISO/.CSO/.PBP/.ELF files found"
                    _snackbarMessage.tryEmit(msg)
                }
                .onFailure {
                    _snackbarMessage.tryEmit("Could not scan folder")
                }
            _isScanning.value = false
        }
    }

    fun toggleFavorite(game: GameEntry) {
        viewModelScope.launch {
            repository.toggleFavorite(game)
            feedback.tapHaptic(settings.value.hapticFeedback)
        }
    }

    fun deleteGame(game: GameEntry) {
        viewModelScope.launch {
            repository.deleteGame(game)
            if (_currentScreen.value is AppScreen.GameDetail) {
                _currentScreen.value = AppScreen.Home
            }
            _snackbarMessage.tryEmit("Removed ${game.title}")
        }
    }

    fun recordSession(gameId: Long, deltaSeconds: Long, score: Int) {
        viewModelScope.launch {
            repository.recordSession(gameId, deltaSeconds, score)
        }
    }

    fun updateGameOverrides(
        gameId: Long,
        backend: String?,
        resolution: Int?,
        frameSkip: Int?,
        shader: String?
    ) {
        viewModelScope.launch {
            repository.updateGameOverrides(gameId, backend, resolution, frameSkip, shader)
            _snackbarMessage.tryEmit("Per-game configuration saved")
        }
    }

    fun saveStateSlot(gameId: Long, slotNumber: Int, json: String, score: Int, level: Int, label: String) {
        viewModelScope.launch {
            repository.saveState(
                SaveStateSlot(
                    id = slotNumber.toLong() + gameId * 100L,
                    gameId = gameId,
                    slotNumber = slotNumber,
                    stateJson = json,
                    score = score,
                    level = level,
                    label = label,
                    savedAtMs = System.currentTimeMillis()
                )
            )
            _snackbarMessage.tryEmit("State saved to Slot $slotNumber")
            feedback.playTone(settings.value.soundEnabled, settings.value.masterVolume, 880.0, 55)
        }
    }

    fun deleteSaveState(gameId: Long, slotNumber: Int) {
        viewModelScope.launch {
            repository.deleteSaveState(gameId, slotNumber)
            _snackbarMessage.tryEmit("Cleared Slot $slotNumber")
        }
    }

    fun updateSettings(transform: (EmulatorSettings) -> EmulatorSettings) {
        viewModelScope.launch {
            repository.updateSettings(transform)
        }
    }

    fun saveLayout(layout: ControlLayoutConfig) {
        viewModelScope.launch {
            repository.saveLayout(layout)
            _snackbarMessage.tryEmit("Touch control layout saved")
        }
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            repository.resetAllSettings()
            _snackbarMessage.tryEmit("Restored default PPSSPP settings")
        }
    }

    fun showMessage(msg: String) {
        _snackbarMessage.tryEmit(msg)
    }

    private fun tickSound() {
        feedback.tapHaptic(settings.value.hapticFeedback)
        feedback.playTone(settings.value.soundEnabled, settings.value.masterVolume * 0.6f, 520.0, 28)
    }
}
