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

@Entity(tableName = "saved_melodies")
data class SavedMelodyEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val typedText: String,
    val instrumentId: String,
    val scaleId: String,
    val bpm: Int,
    val notesEncoded: String,
    val noteCount: Int,
    val durationMs: Long,
    val createdAt: Long = System.currentTimeMillis()
)

fun List<MelodyNote>.encodeToStorage(): String =
    joinToString(";") { n ->
        val safeLabel = n.keyLabel.replace("|", "").replace(";", "")
        "${n.noteIndex}|$safeLabel|${n.timeOffsetMs}|${if (n.isChord) 1 else 0}|${n.instrumentId}"
    }

fun String.decodeNotes(): List<MelodyNote> {
    if (isBlank()) return emptyList()
    return split(";").mapNotNull { token ->
        val parts = token.split("|")
        if (parts.size >= 4) {
            MelodyNote(
                noteIndex = parts[0].toIntOrNull() ?: 0,
                keyLabel = parts[1],
                timeOffsetMs = parts[2].toLongOrNull() ?: 0L,
                isChord = parts[3] == "1",
                instrumentId = parts.getOrNull(4)?.ifBlank { InstrumentType.ACOUSTIC_GUITAR.id }
                    ?: InstrumentType.ACOUSTIC_GUITAR.id
            )
        } else null
    }
}

@Dao
interface SavedMelodyDao {
    @Query("SELECT * FROM saved_melodies ORDER BY createdAt DESC")
    fun getAllMelodies(): Flow<List<SavedMelodyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMelody(melody: SavedMelodyEntity): Long

    @Query("UPDATE saved_melodies SET instrumentId = :instrumentId WHERE id = :id")
    suspend fun updateInstrument(id: Int, instrumentId: String)

    @Query("UPDATE saved_melodies SET bpm = :bpm WHERE id = :id")
    suspend fun updateBpm(id: Int, bpm: Int)

    @Query("DELETE FROM saved_melodies WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Database(entities = [SavedMelodyEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun savedMelodyDao(): SavedMelodyDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "melodykeys_db"
                ).fallbackToDestructiveMigration(true).build().also { INSTANCE = it }
            }
    }
}

class MelodyRepository(private val dao: SavedMelodyDao) {
    val allMelodies: Flow<List<SavedMelodyEntity>> = dao.getAllMelodies()

    suspend fun saveMelody(melody: SavedMelodyEntity): Long = dao.insertMelody(melody)

    suspend fun updateInstrument(id: Int, instrumentId: String) = dao.updateInstrument(id, instrumentId)

    suspend fun updateBpm(id: Int, bpm: Int) = dao.updateBpm(id, bpm)

    suspend fun deleteMelody(id: Int) = dao.deleteById(id)
}
