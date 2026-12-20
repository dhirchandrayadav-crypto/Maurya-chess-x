package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "game_history")
data class GameHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val modeName: String,
    val difficultyName: String,
    val winnerText: String,
    val resultReason: String,
    val totalMoves: Int,
    val durationSeconds: Long,
    val finalFen: String,
    val pgnMoves: String,
    val playedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_game")
data class SavedGameEntity(
    @PrimaryKey val slotId: Int = 1,
    val fen: String,
    val modeName: String,
    val difficultyName: String,
    val playerColorName: String,
    val clockOptionName: String,
    val whiteTimeMs: Long,
    val blackTimeMs: Long,
    val elapsedSeconds: Long,
    val moveHistoryUci: String,
    val moveHistorySan: String,
    val flipped: Boolean,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Dao
interface ChessDao {
    @Query("SELECT * FROM game_history ORDER BY playedAtMs DESC LIMIT 100")
    fun observeHistory(): Flow<List<GameHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: GameHistoryEntity)

    @Query("DELETE FROM game_history")
    suspend fun clearHistory()

    @Query("DELETE FROM game_history WHERE id = :id")
    suspend fun deleteHistoryItem(id: Long)

    @Query("SELECT * FROM saved_game WHERE slotId = 1 LIMIT 1")
    fun observeSavedGame(): Flow<SavedGameEntity?>

    @Query("SELECT * FROM saved_game WHERE slotId = 1 LIMIT 1")
    suspend fun getSavedGame(): SavedGameEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedGame(saved: SavedGameEntity)

    @Query("DELETE FROM saved_game WHERE slotId = 1")
    suspend fun clearSavedGame()
}

@Database(
    entities = [GameHistoryEntity::class, SavedGameEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MauryaDatabase : RoomDatabase() {
    abstract fun chessDao(): ChessDao

    companion object {
        @Volatile
        private var INSTANCE: MauryaDatabase? = null

        fun getInstance(context: Context): MauryaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MauryaDatabase::class.java,
                    "maurya_chess_x.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}

class ChessRepository(private val dao: ChessDao) {
    val historyFlow: Flow<List<GameHistoryEntity>> = dao.observeHistory()
    val savedGameFlow: Flow<SavedGameEntity?> = dao.observeSavedGame()

    suspend fun saveFinishedGame(entry: GameHistoryEntity) {
        dao.insertHistory(entry)
    }

    suspend fun clearHistory() = dao.clearHistory()
    suspend fun deleteHistoryItem(id: Long) = dao.deleteHistoryItem(id)

    suspend fun getSavedGame(): SavedGameEntity? = dao.getSavedGame()
    suspend fun saveActiveGame(saved: SavedGameEntity) = dao.upsertSavedGame(saved)
    suspend fun clearActiveGame() = dao.clearSavedGame()
}
