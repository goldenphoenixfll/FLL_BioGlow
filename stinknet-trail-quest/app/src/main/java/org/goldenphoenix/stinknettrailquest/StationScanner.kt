package org.goldenphoenix.stinknettrailquest

import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executor

@Composable
internal fun StationScanner(onClose: () -> Unit, onValidCode: () -> Unit) {
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableStateOf(0) }
    var needsRetry by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Scan station QR") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                key(attempt) {
                    StationCameraPreview(
                        onValidCode = onValidCode,
                        onUnknownCode = { error = "Code not recognized. Aim at the Demo Boot Brush sign." },
                        onError = {
                            error = it
                            needsRetry = true
                        },
                    )
                }
                Text(
                    error ?: "Center the Demo Boot Brush QR code to check in and open cleaning instructions.",
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        },
        confirmButton = {
            if (needsRetry) {
                TextButton(onClick = {
                    error = null
                    needsRetry = false
                    attempt++
                }) { Text("Retry") }
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}

@Composable
private fun StationCameraPreview(
    onValidCode: () -> Unit,
    onUnknownCode: () -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val currentValid by rememberUpdatedState(onValidCode)
    val currentUnknown by rememberUpdatedState(onUnknownCode)
    val currentError by rememberUpdatedState(onError)
    val controller = remember(context) {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
            imageAnalysisBackpressureStrategy = ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
        }
    }
    var ready by remember { mutableStateOf(false) }
    DisposableEffect(controller, owner) {
        val executor = ContextCompat.getMainExecutor(context)
        val reader = StationQrReader(
            executor,
            onValidCode = { currentValid() },
            onUnknownCode = { currentUnknown() },
            onError = { currentError("QR scanning failed. Tap Retry to start again.") },
        )
        var active = true
        val initialized = controller.initializationFuture
        initialized.addListener({
            if (active) {
                try {
                    initialized.get()
                    controller.cameraSelector =
                        if (controller.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        } else {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        }
                    controller.setImageAnalysisAnalyzer(executor, reader)
                    controller.bindToLifecycle(owner)
                    ready = true
                } catch (_: Exception) {
                    currentError("Could not start the camera. Tap Retry or check camera access.")
                }
            }
        }, executor)
        onDispose {
            active = false
            controller.clearImageAnalysisAnalyzer()
            controller.unbind()
            reader.close()
        }
    }
    Box(Modifier.fillMaxWidth().height(250.dp).background(Color.Black)) {
        if (ready) {
            AndroidView(
                factory = {
                    PreviewView(it).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        this.controller = controller
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

// CameraX and task callbacks run on the same executor. Keep an in-flight frame
// open until ML Kit has finished reading it, even if the dialog is dismissed.
private class StationQrReader(
    private val executor: Executor,
    private val onValidCode: () -> Unit,
    private val onUnknownCode: () -> Unit,
    private val onError: () -> Unit,
) : ImageAnalysis.Analyzer {
    private val scanner: BarcodeScanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
    )
    private var processing = false
    private var finished = false
    private var disposed = false

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    override fun analyze(frame: ImageProxy) {
        if (disposed || processing || finished) {
            frame.close()
            return
        }
        val image = frame.image
        if (image == null) {
            frame.close()
            return
        }
        processing = true
        try {
            scanner.process(InputImage.fromMediaImage(image, frame.imageInfo.rotationDegrees))
                .addOnCompleteListener(executor) { result ->
                    frame.close()
                    processing = false
                    if (disposed) {
                        scanner.close()
                    } else if (result.isSuccessful) {
                        val codes = result.result
                        if (codes.any { it.rawValue == DemoBootBrush.payload }) {
                            finished = true
                            onValidCode()
                        } else if (codes.isNotEmpty()) {
                            onUnknownCode()
                        }
                    } else {
                        finished = true
                        onError()
                    }
                }
        } catch (_: Exception) {
            frame.close()
            processing = false
            finished = true
            onError()
        }
    }

    fun close() {
        disposed = true
        if (!processing) scanner.close()
    }
}
