package org.goldenphoenix.stinknettrailquest

import android.content.Context
import android.graphics.ImageDecoder
import org.tensorflow.lite.Interpreter
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

enum class PlantSuggestion(val label: String) {
    CHECKING("Checking photo on this device…"),
    LIKELY_STINKNET("Photo suggestion · Likely stinknet"),
    LIKELY_OTHER("Photo suggestion · Likely another plant"),
    UNSURE("Photo suggestion · Unsure"),
    UNAVAILABLE("Photo suggestion unavailable"),
}

internal object StinknetClassifier {
    private const val IMAGE_SIDE = 160

    fun classify(context: Context, photo: File): PlantSuggestion {
        val model = context.assets.open("stinknet.tflite").use { it.readBytes() }
        val modelBuffer = ByteBuffer.allocateDirect(model.size).order(ByteOrder.nativeOrder())
        modelBuffer.put(model).rewind()

        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(photo)) { decoder, info, _ ->
            val size = info.size
            val scale = IMAGE_SIDE.toFloat() / minOf(size.width, size.height)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetSize(
                (size.width * scale).roundToInt().coerceAtLeast(IMAGE_SIDE),
                (size.height * scale).roundToInt().coerceAtLeast(IMAGE_SIDE),
            )
        }
        val pixels = IntArray(IMAGE_SIDE * IMAGE_SIDE)
        try {
            bitmap.getPixels(
                pixels, 0, IMAGE_SIDE,
                (bitmap.width - IMAGE_SIDE) / 2, (bitmap.height - IMAGE_SIDE) / 2,
                IMAGE_SIDE, IMAGE_SIDE,
            )
        } finally {
            bitmap.recycle()
        }

        val input = ByteBuffer.allocateDirect(pixels.size * 3 * Float.SIZE_BYTES).order(ByteOrder.nativeOrder())
        for (pixel in pixels) {
            input.putFloat(((pixel shr 16) and 0xff).toFloat())
            input.putFloat(((pixel shr 8) and 0xff).toFloat())
            input.putFloat((pixel and 0xff).toFloat())
        }
        input.rewind()
        val output = Array(1) { FloatArray(1) }
        Interpreter(modelBuffer, Interpreter.Options().setNumThreads(2)).use { interpreter ->
            interpreter.run(input, output)
        }

        return when (val score = output[0][0]) {
            in 0.85f..1f -> PlantSuggestion.LIKELY_STINKNET
            in 0f..0.15f -> PlantSuggestion.LIKELY_OTHER
            in 0f..1f -> PlantSuggestion.UNSURE
            else -> error("Invalid stinknet score: $score")
        }
    }
}
