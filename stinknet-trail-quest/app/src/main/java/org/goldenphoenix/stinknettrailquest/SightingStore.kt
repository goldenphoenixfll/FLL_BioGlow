package org.goldenphoenix.stinknettrailquest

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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

@Entity(tableName = "sightings")
data class Sighting(
    @PrimaryKey val id: String,
    val photoName: String?,
    val photoSource: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?,
    val locationSource: String,
    val note: String,
    val createdAt: Long,
    val status: String = "PENDING",
    val reviewedAt: Long? = null,
)

internal enum class ReviewStatus(val label: String) {
    PENDING("Pending review"),
    VERIFIED("Verified"),
    NEEDS_FOLLOW_UP("Needs follow-up");

    companion object {
        fun labelFor(status: String): String = entries.firstOrNull { it.name == status }?.label
            ?: PENDING.label
    }
}

@Entity(tableName = "cleaning_events")
data class CleaningEvent(
    @PrimaryKey val checkInId: String,
    val stationId: String,
    val recordedAt: Long,
    val checkInSource: String,
    val sightingId: String?,
)

@Dao
interface SightingDao {
    @Query("SELECT * FROM sightings ORDER BY createdAt DESC, id DESC LIMIT 1")
    fun latest(): Flow<Sighting?>

    @Query("SELECT * FROM sightings ORDER BY createdAt DESC, id DESC")
    fun all(): Flow<List<Sighting>>

    @Query("UPDATE sightings SET status = :status, reviewedAt = :reviewedAt WHERE id = :id")
    suspend fun review(id: String, status: String, reviewedAt: Long): Int

    @Insert
    suspend fun insert(sighting: Sighting)
}

@Dao
interface CleaningDao {
    @Query("SELECT * FROM cleaning_events WHERE checkInId = :checkInId")
    fun find(checkInId: String): Flow<List<CleaningEvent>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOnce(event: CleaningEvent)
}

@Database(entities = [Sighting::class, CleaningEvent::class], version = 2, exportSchema = false)
abstract class SightingDatabase : RoomDatabase() {
    abstract fun sightings(): SightingDao
    abstract fun cleanings(): CleaningDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sightings ADD COLUMN reviewedAt INTEGER")
                db.execSQL(
                    """
                    CREATE TABLE cleaning_events (
                        checkInId TEXT NOT NULL PRIMARY KEY,
                        stationId TEXT NOT NULL,
                        recordedAt INTEGER NOT NULL,
                        checkInSource TEXT NOT NULL,
                        sightingId TEXT
                    )
                    """.trimIndent()
                )
            }
        }
    }
}

class SightingStore(context: Context) {
    private val files = File(context.filesDir, "sightings")
    private val database = Room.databaseBuilder(
        context.applicationContext, SightingDatabase::class.java, "sightings.db"
    ).addMigrations(SightingDatabase.MIGRATION_1_2).build()
    val latest = database.sightings().latest()
    val sightings = database.sightings().all()

    fun cleaning(checkInId: String): Flow<List<CleaningEvent>> = database.cleanings().find(checkInId)

    suspend fun recordCleaning(event: CleaningEvent) = database.cleanings().insertOnce(event)

    internal suspend fun review(id: String, status: ReviewStatus) {
        check(database.sightings().review(id, status.name, System.currentTimeMillis()) == 1)
    }

    fun photo(name: String): File = File(files, name)

    suspend fun save(sighting: Sighting, cameraPhoto: File?) = withContext(Dispatchers.IO + NonCancellable) {
        val destination = sighting.photoName?.let(::photo)
        try {
            if (destination != null) {
                if (cameraPhoto == null || !cameraPhoto.isFile || cameraPhoto.length() == 0L) {
                    throw IOException("The captured image is missing")
                }
                files.mkdirs()
                cameraPhoto.copyTo(destination)
            }
            database.sightings().insert(sighting)
        } catch (error: Exception) {
            destination?.delete()
            throw error
        }
    }
}
