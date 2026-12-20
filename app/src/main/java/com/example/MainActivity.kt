package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.PpssppWaveBackground
import com.example.ui.screens.ControlLayoutEditorScreen
import com.example.ui.screens.EmulatorScreen
import com.example.ui.screens.GameDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.PpssppHubTheme
import com.example.ui.theme.PpssppThemePreset
import com.example.viewmodel.AppScreen
import com.example.viewmodel.PpssppViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PpssppHubApp()
        }
    }
}

@Composable
fun PpssppHubApp(vm: PpssppViewModel = viewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val layout by vm.controlLayout.collectAsStateWithLifecycle()
    val allGames by vm.allGames.collectAsStateWithLifecycle()
    val visibleGames by vm.visibleGames.collectAsStateWithLifecycle()
    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val screen by vm.currentScreen.collectAsStateWithLifecycle()
    val isScanning by vm.isScanning.collectAsStateWithLifecycle()
    val saveStates by vm.activeSaveStates.collectAsStateWithLifecycle()

    val themePreset = remember(settings.themeId) { PpssppThemePreset.fromId(settings.themeId) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Zero-permission Android Storage Access Framework pickers
    val openRomLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.importRomUri(uri)
    }

    val openFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) vm.scanFolder(treeUri)
    }

    PpssppHubTheme(preset = themePreset) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Iconic animated PPSSPP silk wave backdrop behind non-game screens
            if (screen !is AppScreen.Emulator && screen !is AppScreen.LayoutEditor) {
                PpssppWaveBackground(animate = settings.animateBackground)
            }

            Crossfade(targetState = screen, label = "screen_crossfade") { active ->
                when (active) {
                    is AppScreen.Home -> {
                        val recentCount = remember(allGames) { allGames.count { it.lastPlayedMs > 0L } }
                        val importedCount = remember(allGames) { allGames.count { !it.isHomebrew } }
                        val homebrewCount = remember(allGames) { allGames.count { it.isHomebrew } }
                        HomeScreen(
                            selectedTab = selectedTab,
                            games = visibleGames,
                            allGamesCount = allGames.size,
                            recentCount = recentCount,
                            importedCount = importedCount,
                            homebrewCount = homebrewCount,
                            searchQuery = searchQuery,
                            isScanning = isScanning,
                            settings = settings,
                            onSelectTab = vm::selectTab,
                            onSearchChange = vm::setSearchQuery,
                            onToggleGridView = { vm.updateSettings { it.copy(isGridView = !it.isGridView) } },
                            onImportIso = { openRomLauncher.launch(arrayOf("*/*")) },
                            onScanFolder = { openFolderLauncher.launch(null) },
                            onOpenSettings = vm::openSettings,
                            onOpenGameDetail = vm::openGameDetail,
                            onLaunchGame = vm::launchGame,
                            onToggleFavorite = vm::toggleFavorite
                        )
                    }

                    is AppScreen.GameDetail -> {
                        val game = allGames.firstOrNull { it.id == active.gameId }
                        if (game != null) {
                            GameDetailScreen(
                                game = game,
                                globalSettings = settings,
                                saveStates = saveStates,
                                onBack = { vm.navigateBack() },
                                onPlay = { vm.launchGame(game) },
                                onToggleFavorite = { vm.toggleFavorite(game) },
                                onDeleteGame = { vm.deleteGame(game) },
                                onSaveOverrides = { backend, res, skip, shader ->
                                    vm.updateGameOverrides(game.id, backend, res, skip, shader)
                                },
                                onDeleteSaveState = { slot -> vm.deleteSaveState(game.id, slot) }
                            )
                        } else {
                            LaunchedEffect(Unit) { vm.navigateBack() }
                        }
                    }

                    is AppScreen.Emulator -> {
                        EmulatorScreen(
                            game = active.game,
                            settings = settings,
                            layout = layout,
                            saveStates = saveStates,
                            feedback = vm.feedback,
                            onSaveState = { slot, json, score, level, label ->
                                vm.saveStateSlot(active.game.id, slot, json, score, level, label)
                            },
                            onRecordSession = { sec, score ->
                                vm.recordSession(active.game.id, sec, score)
                            },
                            onOpenSettings = vm::openSettings,
                            onOpenLayoutEditor = vm::openLayoutEditor,
                            onExit = { vm.navigateBack() }
                        )
                    }

                    is AppScreen.Settings -> {
                        SettingsScreen(
                            settings = settings,
                            onUpdateSettings = vm::updateSettings,
                            onOpenLayoutEditor = vm::openLayoutEditor,
                            onResetDefaults = vm::resetAllSettings,
                            onBack = { vm.navigateBack() }
                        )
                    }

                    is AppScreen.LayoutEditor -> {
                        ControlLayoutEditorScreen(
                            initialLayout = layout,
                            onSave = vm::saveLayout,
                            onBack = { vm.navigateBack() }
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 44.dp, start = 16.dp, end = 16.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(12.dp),
                    containerColor = Color(0xEE082245),
                    contentColor = Color.White,
                    actionColor = themePreset.accentBright
                )
            }
        }
    }
}
