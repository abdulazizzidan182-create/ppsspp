package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.example.data.local.PpssppDao
import com.example.data.local.SettingsStore
import com.example.data.model.ControlLayoutConfig
import com.example.data.model.EmulatorSettings
import com.example.data.model.GameEntry
import com.example.data.model.HomebrewType
import com.example.data.model.SaveStateSlot
import com.example.data.parser.PspRomParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class PpssppRepository(
    private val context: Context,
    private val dao: PpssppDao,
    private val settingsStore: SettingsStore
) {
    val allGames: Flow<List<GameEntry>> = dao.observeAllGames()
    val recentGames: Flow<List<GameEntry>> = dao.observeRecentGames()
    val importedGames: Flow<List<GameEntry>> = dao.observeImportedGames()
    val homebrewGames: Flow<List<GameEntry>> = dao.observeHomebrewGames()
    val settingsFlow: Flow<EmulatorSettings> = settingsStore.settingsFlow
    val layoutFlow: Flow<ControlLayoutConfig> = settingsStore.layoutFlow

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.countHomebrew() == 0) {
            val now = System.currentTimeMillis()
            val builtIns = listOf(
                GameEntry(
                    title = "Vector Breakout",
                    discId = "HBR-00101",
                    format = "HBR",
                    uriString = "builtin://vector_breakout",
                    fileSizeBytes = 0L,
                    isHomebrew = true,
                    homebrewId = HomebrewType.VECTOR_BREAKOUT.id,
                    region = "FREE",
                    category = "HBR",
                    genre = HomebrewType.VECTOR_BREAKOUT.genre,
                    isFavorite = true,
                    lastPlayedMs = now - 3_600_000L,
                    headerVerified = true
                ),
                GameEntry(
                    title = "Starfield Drift",
                    discId = "HBR-00102",
                    format = "HBR",
                    uriString = "builtin://starfield_drift",
                    fileSizeBytes = 0L,
                    isHomebrew = true,
                    homebrewId = HomebrewType.STARFIELD_DRIFT.id,
                    region = "FREE",
                    category = "HBR",
                    genre = HomebrewType.STARFIELD_DRIFT.genre,
                    lastPlayedMs = now - 86_400_000L,
                    headerVerified = true
                ),
                GameEntry(
                    title = "Voxel Cube Bench",
                    discId = "HBR-00103",
                    format = "HBR",
                    uriString = "builtin://voxel_cube",
                    fileSizeBytes = 0L,
                    isHomebrew = true,
                    homebrewId = HomebrewType.VOXEL_CUBE.id,
                    region = "FREE",
                    category = "HBR",
                    genre = HomebrewType.VOXEL_CUBE.genre,
                    headerVerified = true
                ),
                GameEntry(
                    title = "Circuit Serpent",
                    discId = "HBR-00104",
                    format = "HBR",
                    uriString = "builtin://retro_snake",
                    fileSizeBytes = 0L,
                    isHomebrew = true,
                    homebrewId = HomebrewType.RETRO_SNAKE.id,
                    region = "FREE",
                    category = "HBR",
                    genre = HomebrewType.RETRO_SNAKE.genre,
                    headerVerified = true
                )
            )
            dao.insertGames(builtIns)
        }
    }

    suspend fun importRomUri(uri: Uri): Result<GameEntry> = withContext(Dispatchers.IO) {
        runCatching {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val parsed = PspRomParser.parseUri(context, uri)
            val existing = dao.getGameByUri(uri.toString())
            if (existing != null) {
                return@runCatching existing
            }
            val entry = GameEntry(
                title = parsed.title,
                discId = parsed.discId,
                format = parsed.format.badge,
                uriString = uri.toString(),
                fileSizeBytes = parsed.fileSizeBytes,
                isHomebrew = false,
                homebrewId = null,
                region = parsed.region,
                category = parsed.category,
                genre = if (parsed.headerVerified) "Verified ${parsed.format.badge} Image" else "${parsed.format.badge} Image",
                headerVerified = parsed.headerVerified
            )
            val id = dao.insertGame(entry)
            entry.copy(id = id)
        }
    }

    suspend fun scanFolderTree(treeUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val supportedExts = setOf("iso", "cso", "pbp", "elf", "chd")
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
                treeUri,
                DocumentsContract.getTreeDocumentId(treeUri)
            )
            var importedCount = 0
            context.contentResolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE
                ),
                null,
                null,
                null
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext()) {
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else ""
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                    val name = if (nameCol >= 0) cursor.getString(nameCol) else ""
                    val ext = name.substringAfterLast('.', "").lowercase()
                    if (ext in supportedExts && idCol >= 0) {
                        val docId = cursor.getString(idCol)
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        if (dao.getGameByUri(docUri.toString()) == null) {
                            importRomUri(docUri).onSuccess { importedCount++ }
                        }
                    }
                }
            }
            importedCount
        }
    }

    suspend fun toggleFavorite(game: GameEntry) {
        dao.setFavorite(game.id, !game.isFavorite)
    }

    suspend fun deleteGame(game: GameEntry) {
        if (!game.isHomebrew) {
            dao.deleteGame(game)
        }
    }

    suspend fun recordSession(gameId: Long, deltaSeconds: Long, score: Int) {
        dao.recordSession(gameId, System.currentTimeMillis(), deltaSeconds.coerceAtLeast(1L), score)
    }

    suspend fun updateGameOverrides(
        gameId: Long,
        backend: String?,
        resolution: Int?,
        frameSkip: Int?,
        shader: String?
    ) {
        dao.updateGameOverrides(gameId, backend, resolution, frameSkip, shader)
    }

    fun observeSaveStates(gameId: Long): Flow<List<SaveStateSlot>> = dao.observeSaveStates(gameId)

    suspend fun getSaveState(gameId: Long, slotNumber: Int): SaveStateSlot? =
        dao.getSaveState(gameId, slotNumber)

    suspend fun saveState(slot: SaveStateSlot) = dao.upsertSaveState(slot)

    suspend fun deleteSaveState(gameId: Long, slotNumber: Int) =
        dao.deleteSaveState(gameId, slotNumber)

    suspend fun updateSettings(transform: (EmulatorSettings) -> EmulatorSettings) =
        settingsStore.updateSettings(transform)

    suspend fun saveLayout(layout: ControlLayoutConfig) = settingsStore.saveLayout(layout)

    suspend fun resetAllSettings() = settingsStore.resetDefaults()
}
