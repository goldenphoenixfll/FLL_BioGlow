package org.goldenphoenix.stinknettrailquest

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID

class SightingDatabaseTest {
    @Test
    fun upgradePreservesSightingsAndRepeatedCheckInPreservesFirstReceipt() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "migration-${UUID.randomUUID()}.db"
        val file = context.getDatabasePath(name)
        file.parentFile?.mkdirs()

        fun open() = Room.databaseBuilder(context, SightingDatabase::class.java, name)
            .addMigrations(SightingDatabase.MIGRATION_1_2)
            .build()

        try {
            SQLiteDatabase.openOrCreateDatabase(file, null).use { old ->
                old.execSQL(
                    """
                    CREATE TABLE sightings (
                        id TEXT NOT NULL PRIMARY KEY,
                        photoName TEXT,
                        photoSource TEXT NOT NULL,
                        latitude REAL NOT NULL,
                        longitude REAL NOT NULL,
                        accuracyMeters REAL,
                        locationSource TEXT NOT NULL,
                        note TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        status TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                old.execSQL(
                    """
                    INSERT INTO sightings VALUES (
                        'original', NULL, 'SAMPLE', 33.3062, -111.8413, NULL,
                        'DEMO', 'Original sighting', 1000, 'PENDING'
                    )
                    """.trimIndent()
                )
                old.version = 1
            }

            val receipt = CleaningEvent("check-in", "gp-demo-01", 2000, "DEMO", "original")
            val database = open()
            try {
                val original = database.sightings().all().first().single()
                assertEquals("Original sighting", original.note)
                assertEquals("SAMPLE", original.photoSource)
                assertEquals("DEMO", original.locationSource)
                assertEquals(1, database.sightings().review(original.id, "VERIFIED", 2500))
                database.cleanings().insertOnce(receipt)
                database.cleanings().insertOnce(receipt.copy(recordedAt = 3000))
            } finally {
                database.close()
            }

            val reopened = open()
            try {
                val reviewed = reopened.sightings().all().first().single()
                assertEquals("VERIFIED", reviewed.status)
                assertEquals(2500L, requireNotNull(reviewed.reviewedAt))
                assertEquals(receipt, reopened.cleanings().find(receipt.checkInId).first().single())
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
