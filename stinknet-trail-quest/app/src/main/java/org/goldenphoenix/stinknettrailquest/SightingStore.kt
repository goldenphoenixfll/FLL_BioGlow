package org.goldenphoenix.stinknettrailquest

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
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
)

@Dao
interface SightingDao {
    @Query("SELECT * FROM sightings ORDER BY createdAt DESC, id DESC LIMIT 1")
    fun latest(): Flow<Sighting?>

    @Insert
    suspend fun insert(sighting: Sighting)
}

@Database(entities = [Sighting::class], version = 1, exportSchema = false)
abstract class SightingDatabase : RoomDatabase() {
    abstract fun sightings(): SightingDao
}

class SightingStore(context: Context) {
    private val files = File(context.filesDir, "sightings")
    private val database = Room.databaseBuilder(
        context.applicationContext, SightingDatabase::class.java, "sightings.db"
    ).build()
    val latest = database.sightings().latest()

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
