package org.goldenphoenix.stinknettrailquest

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StinknetClassifierTest {
    @Test
    fun packagedModelCanScorePhoto() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val photo = File.createTempFile("classifier-smoke-", ".jpg", context.cacheDir)
        val bitmap = Bitmap.createBitmap(192, 128, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(Color.GRAY)
            photo.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
            val result = StinknetClassifier.classify(context, photo)
            assertTrue(
                result == PlantSuggestion.LIKELY_STINKNET ||
                    result == PlantSuggestion.LIKELY_OTHER ||
                    result == PlantSuggestion.UNSURE,
            )
        } finally {
            bitmap.recycle()
            photo.delete()
        }
    }
}
