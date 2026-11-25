package org.goldenphoenix.stinknettrailquest

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.ImageDecoder
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

internal val Green = Color(0xFF17472F)
internal val Sand = Color(0xFFFFF7E7)
internal val Gold = Color(0xFFFFC641)
internal val Ink = Color(0xFF20281E)
internal val Paper = Color(0xFFFFFDFC)

class MainActivity : ComponentActivity() {
    private val model by viewModels<ReportViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Green, onPrimary = Color.White,
                    background = Sand, surface = Sand, onSurface = Ink,
                    surfaceVariant = Color(0xFFF2E8D2),
                )
            ) { TrailQuest(model) }
        }
    }
}

private enum class QuestScreen { REPORT, TRAIL, STATION, REVIEW }

@Composable
private fun TrailQuest(model: ReportViewModel) {
    var screen by rememberSaveable { mutableStateOf(QuestScreen.REPORT) }
    var rehearsal by rememberSaveable { mutableStateOf(false) }
    var stationSource by rememberSaveable { mutableStateOf(StationSource.QR) }
    var checkInId by rememberSaveable { mutableStateOf("") }
    var trailSightingId by rememberSaveable { mutableStateOf<String?>(null) }
    var reviewId by rememberSaveable { mutableStateOf<String?>(null) }
    var reviewFromStation by rememberSaveable { mutableStateOf(false) }
    val screenState = rememberSaveableStateHolder()

    fun backFromReview() {
        model.clearReviewError()
        if (reviewId != null) reviewId = null
        else screen = if (reviewFromStation) QuestScreen.STATION else QuestScreen.REPORT
    }

    BackHandler(enabled = screen != QuestScreen.REPORT) {
        when (screen) {
            QuestScreen.STATION -> screen = QuestScreen.TRAIL
            QuestScreen.REVIEW -> backFromReview()
            else -> screen = QuestScreen.REPORT
        }
    }
    screenState.SaveableStateProvider(screen.name) {
        when (screen) {
            QuestScreen.REPORT -> ReportScreen(
                model = model,
                rehearsal = rehearsal,
                onRehearsalChange = {
                    rehearsal = it
                    if (!it) model.disableRehearsal()
                },
                onFindStation = {
                    trailSightingId = it
                    screen = QuestScreen.TRAIL
                },
                onReview = {
                    reviewFromStation = false
                    reviewId = null
                    screen = QuestScreen.REVIEW
                },
            )
            QuestScreen.TRAIL -> FindStationScreen(
                rehearsal = rehearsal,
                onBack = { screen = QuestScreen.REPORT },
                onStation = {
                    stationSource = it
                    checkInId = UUID.randomUUID().toString()
                    screen = QuestScreen.STATION
                },
            )
            QuestScreen.STATION -> StationInstructions(
                model = model,
                source = stationSource,
                checkInId = checkInId,
                sightingId = trailSightingId,
                onBack = { screen = QuestScreen.TRAIL },
                onReview = {
                    reviewFromStation = true
                    reviewId = null
                    screen = QuestScreen.REVIEW
                },
            )
            QuestScreen.REVIEW -> RangerReview(
                model = model,
                selectedId = reviewId,
                onSelect = { reviewId = it },
                onBack = ::backFromReview,
                backLabel = if (reviewFromStation) "Back to station" else "Back to report",
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReportScreen(
    model: ReportViewModel,
    rehearsal: Boolean,
    onRehearsalChange: (Boolean) -> Unit,
    onFindStation: (String?) -> Unit,
    onReview: () -> Unit,
) {
    val context = LocalContext.current
    val draft = model.draft
    val latest by model.latest.collectAsStateWithLifecycle()
    var cameraOpen by rememberSaveable { mutableStateOf(false) }
    fun granted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) cameraOpen = true
        else model.showMessage("Camera access was denied. Tap Take photo to retry, or turn on Rehearsal mode.")
    }
    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val precise = granted(Manifest.permission.ACCESS_FINE_LOCATION)
        if (precise || granted(Manifest.permission.ACCESS_COARSE_LOCATION)) model.locate(precise)
        else model.showMessage("Location access was denied. Tap Use my location to retry, or turn on Rehearsal mode.")
    }

    Scaffold(containerColor = Sand) { insets ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(insets)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "GOLDEN PHOENIX 61064", modifier = Modifier.weight(1f),
                    color = Green, style = MaterialTheme.typography.labelLarge,
                )
                TextButton(onClick = { onFindStation(null) }) { Text("Trail") }
                TextButton(onClick = onReview) { Text("Review") }
            }
            Text(
                "Report a sighting", color = Green,
                style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold,
            )
            Text("Stinknet Trail Quest", style = MaterialTheme.typography.titleMedium, color = Green)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Rehearsal mode", fontWeight = FontWeight.SemiBold)
                    Text("Use labeled sample inputs", style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = rehearsal,
                    modifier = Modifier.semantics { contentDescription = "Rehearsal mode" },
                    onCheckedChange = onRehearsalChange,
                    enabled = !model.saving,
                )
            }
            Card(colors = CardDefaults.cardColors(containerColor = Paper)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    if (draft.cameraPhoto != null || draft.samplePhoto) {
                        PhotoPreview(draft.cameraPhoto, draft.samplePhoto)
                    }
                    Text(
                        if (draft.samplePhoto) "Sample image" else if (draft.cameraPhoto != null) "Camera photo"
                        else "Add a photo of the plant",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (granted(Manifest.permission.CAMERA)) cameraOpen = true
                                else cameraPermission.launch(Manifest.permission.CAMERA)
                            },
                            enabled = !model.saving,
                        ) { Text("Take photo") }
                        if (rehearsal) {
                            TextButton(onClick = model::useSamplePhoto, enabled = !model.saving) {
                                Text("Use sample photo")
                            }
                        }
                    }
                }
            }
            Text("Possible stinknet", style = MaterialTheme.typography.titleMedium, color = Green)
            draft.photoSuggestion?.let { suggestion ->
                Text(
                    suggestion.label,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text("A ranger can review the photo to check the plant ID.", style = MaterialTheme.typography.bodySmall)
            Text(
                draft.location?.let { locationLine(it.latitude, it.longitude, it.accuracyMeters, it.source) }
                    ?: "Add the location of the sighting.",
                style = MaterialTheme.typography.bodyMedium,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val precise = granted(Manifest.permission.ACCESS_FINE_LOCATION)
                        if (precise || granted(Manifest.permission.ACCESS_COARSE_LOCATION)) model.locate(precise)
                        else locationPermission.launch(arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        ))
                    },
                    enabled = !model.locating && !model.saving,
                ) { Text(if (model.locating) "Finding location…" else "Use my location") }
                if (rehearsal) {
                    TextButton(
                        onClick = model::useDemoLocation, enabled = !model.locating && !model.saving,
                    ) { Text("Use demo location") }
                }
            }
            OutlinedTextField(
                value = draft.note, onValueChange = model::setNote, enabled = !model.saving,
                label = { Text("Notes (optional)") }, modifier = Modifier.fillMaxWidth(), maxLines = 3,
            )
            Button(
                onClick = model::save, enabled = draft.ready && !model.saving && !model.locating,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
            ) { Text(if (model.saving) "Saving…" else "Save sighting", fontWeight = FontWeight.Bold) }
            model.message?.let {
                Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Green)
            }
            latest?.let { sighting ->
                SavedSighting(sighting, sighting.photoName?.let(model::savedPhoto))
                OutlinedButton(onClick = { onFindStation(sighting.id) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Find the station")
                }
            }
        }
    }

    if (cameraOpen) {
        CameraDialog(
            onClose = { cameraOpen = false },
            onPhoto = { model.acceptPhoto(it); cameraOpen = false },
        )
    }
}

@Composable
internal fun PhotoPreview(
    file: File?,
    sample: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth().height(140.dp),
    maxImageSize: Int = 1200,
) {
    var image by remember(file, maxImageSize) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(file, maxImageSize) {
        image = file?.let {
            withContext(Dispatchers.IO) {
                runCatching {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(it)) { decoder, info, _ ->
                        val longestSide = maxOf(info.size.width, info.size.height)
                        if (longestSide > maxImageSize) {
                            val scale = maxImageSize.toDouble() / longestSide
                            decoder.setTargetSize(
                                (info.size.width * scale).toInt().coerceAtLeast(1),
                                (info.size.height * scale).toInt().coerceAtLeast(1),
                            )
                        }
                    }.asImageBitmap()
                }.getOrNull()
            }
        }
    }
    if (sample) {
        Image(painterResource(R.drawable.sample_plant), "Illustrative sample plant", modifier,
            contentScale = ContentScale.Crop)
    } else {
        image?.let { Image(it, "Captured plant photo", modifier, contentScale = ContentScale.Crop) }
    }
}

@Composable
private fun SavedSighting(sighting: Sighting, photo: File?) {
    Card(colors = CardDefaults.cardColors(containerColor = Paper)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("Latest saved sighting", style = MaterialTheme.typography.titleMedium, color = Green)
            Text("Possible stinknet · ${ReviewStatus.labelFor(sighting.status)}")
            Text(if (sighting.photoSource == "SAMPLE") "Sample image" else "Camera photo")
            Text(locationLine(sighting.latitude, sighting.longitude, sighting.accuracyMeters, sighting.locationSource))
            Text(formatTimestamp(sighting.createdAt))
            if (sighting.note.isNotEmpty()) Text(sighting.note)
            PhotoPreview(photo, sighting.photoSource == "SAMPLE")
        }
    }
}

internal fun formatTimestamp(epochMillis: Long): String =
    DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a")
        .withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(epochMillis))

internal fun locationLine(lat: Double, lon: Double, accuracy: Float?, source: String): String {
    val label = if (source == "DEMO") "Demo location" else "Device location"
    val coords = String.format(Locale.US, "%.5f, %.5f", lat, lon)
    val precision = if (accuracy == null) "" else " · ±${accuracy.toInt()} m"
    return "$label · $coords$precision"
}

@Composable
private fun CameraDialog(onClose: () -> Unit, onPhoto: (File) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val controller = remember(context) { LifecycleCameraController(context) }
    var ready by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    DisposableEffect(controller, owner) {
        val executor = ContextCompat.getMainExecutor(context)
        var active = true
        val initialized = controller.initializationFuture
        initialized.addListener({
            if (active) {
                try {
                    initialized.get()
                    if (controller.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                        controller.cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                    } else {
                        controller.cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                    }
                    controller.setEnabledUseCases(CameraController.IMAGE_CAPTURE)
                    controller.bindToLifecycle(owner)
                    ready = true
                } catch (_: Exception) {
                    error = "Could not open the camera. Close this screen and try again."
                }
            }
        }, executor)
        onDispose {
            active = false
            controller.unbind()
        }
    }
    AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        title = { Text("Take plant photo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.fillMaxWidth().height(250.dp).background(Color.Black)) {
                    if (ready) {
                        AndroidView(factory = {
                            PreviewView(it).apply {
                                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                this.controller = controller
                            }
                        }, modifier = Modifier.fillMaxSize())
                    }
                }
                error?.let { Text(it) }
            }
        },
        confirmButton = {
            TextButton(enabled = ready && !busy, onClick = {
                val destination = try {
                    File.createTempFile("plant-", ".jpg", context.cacheDir)
                } catch (_: Exception) {
                    error = "Could not prepare a photo file. Free some storage and try again."
                    return@TextButton
                }
                busy = true
                controller.takePicture(
                    ImageCapture.OutputFileOptions.Builder(destination).build(),
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(results: ImageCapture.OutputFileResults) {
                            busy = false
                            onPhoto(destination)
                        }

                        override fun onError(exception: ImageCaptureException) {
                            destination.delete()
                            busy = false
                            error = "The photo was not captured. Try again."
                        }
                    },
                )
            }) { Text(if (busy) "Capturing…" else "Capture") }
        },
        dismissButton = { TextButton(onClick = onClose, enabled = !busy) { Text("Cancel") } },
    )
}
