package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.GameEntry
import com.example.data.model.SaveStateSlot
import kotlinx.coroutines.flow.Flow

@Dao
interface PpssppDao {
    @Query("SELECT * FROM games ORDER BY lastPlayedMs DESC, isFavorite DESC, title ASC")
    fun observeAllGames(): Flow<List<GameEntry>>

    @Query("SELECT * FROM games WHERE lastPlayedMs > 0 ORDER BY lastPlayedMs DESC LIMIT 20")
    fun observeRecentGames(): Flow<List<GameEntry>>

    @Query("SELECT * FROM games WHERE isHomebrew = 0 ORDER BY isFavorite DESC, title ASC")
    fun observeImportedGames(): Flow<List<GameEntry>>

    @Query("SELECT * FROM games WHERE isHomebrew = 1 ORDER BY id ASC")
    fun observeHomebrewGames(): Flow<List<GameEntry>>

    @Query("SELECT * FROM games WHERE id = :id LIMIT 1")
    suspend fun getGameById(id: Long): GameEntry?

    @Query("SELECT * FROM games WHERE uriString = :uri LIMIT 1")
    suspend fun getGameByUri(uri: String): GameEntry?

    @Query("SELECT COUNT(*) FROM games WHERE isHomebrew = 1")
    suspend fun countHomebrew(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGame(game: GameEntry): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGames(games: List<GameEntry>)

    @Update
    suspend fun updateGame(game: GameEntry)

    @Delete
    suspend fun deleteGame(game: GameEntry)

    @Query("UPDATE games SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE games SET lastPlayedMs = :nowMs, totalPlaySeconds = totalPlaySeconds + :deltaSeconds, highScore = CASE WHEN :score > highScore THEN :score ELSE highScore END WHERE id = :id")
    suspend fun recordSession(id: Long, nowMs: Long, deltaSeconds: Long, score: Int)

    @Query("UPDATE games SET customBackend = :backend, customResolution = :resolution, customFrameSkip = :frameSkip, customShader = :shader WHERE id = :id")
    suspend fun updateGameOverrides(
        id: Long,
        backend: String?,
        resolution: Int?,
        frameSkip: Int?,
        shader: String?
    )

    // Save States
    @Query("SELECT * FROM save_states WHERE gameId = :gameId ORDER BY slotNumber ASC")
    fun observeSaveStates(gameId: Long): Flow<List<SaveStateSlot>>

    @Query("SELECT * FROM save_states WHERE gameId = :gameId AND slotNumber = :slot LIMIT 1")
    suspend fun getSaveState(gameId: Long, slot: Int): SaveStateSlot?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSaveState(slot: SaveStateSlot)

    @Query("DELETE FROM save_states WHERE gameId = :gameId AND slotNumber = :slot")
    suspend fun deleteSaveState(gameId: Long, slot: Int)
}
