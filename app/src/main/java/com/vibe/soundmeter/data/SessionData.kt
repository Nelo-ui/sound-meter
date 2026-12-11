package com.vibe.soundmeter.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    val durationMs: Long,
    val minDb: Double,
    val leqDb: Double,
    val maxDb: Double
)

@Entity(tableName = "readings")
data class ReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val aDb: Double,
    val leqDb: Double,
    val minDb: Double,
    val maxDb: Double
)

@Dao
interface SessionDao {

    @Insert
    suspend fun insert(session: SessionEntity): Long

    @Query("SELECT * FROM sessions ORDER BY startedAt DESC")
    suspend fun all(): List<SessionEntity>

    @Query("SELECT * FROM sessions ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<SessionEntity>>

    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun delete(id: Long)

    @Insert
    suspend fun insertReading(reading: ReadingEntity): Long

    @Query("SELECT * FROM readings ORDER BY timestamp DESC")
    suspend fun allReadings(): List<ReadingEntity>
}

@Database(entities = [SessionEntity::class, ReadingEntity::class], version = 2, exportSchema = false)
abstract class SessionDatabase : RoomDatabase() {

    abstract fun sessionDao(): SessionDao

    companion object {
        @Volatile private var instance: SessionDatabase? = null

        fun get(context: Context): SessionDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SessionDatabase::class.java,
                    "sound_meter.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
    }
}

class SessionRepository(context: Context) {

    private val dao = SessionDatabase.get(context).sessionDao()

    suspend fun insert(session: SessionEntity): Long = dao.insert(session)

    suspend fun all(): List<SessionEntity> = dao.all()

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun insertReading(reading: ReadingEntity): Long = dao.insertReading(reading)

    suspend fun allReadings(): List<ReadingEntity> = dao.allReadings()
}
