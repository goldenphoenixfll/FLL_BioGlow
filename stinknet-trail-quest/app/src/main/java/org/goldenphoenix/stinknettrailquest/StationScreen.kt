package org.goldenphoenix.stinknettrailquest

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle

internal object DemoBootBrush {
    const val id = "gp-demo-01"
    const val name = "Demo Boot Brush"
    const val payload = "stinknetquest:station:$id"
}

internal enum class StationSource { QR, DEMO }

@Composable
internal fun FindStationScreen(
    rehearsal: Boolean,
    onBack: () -> Unit,
    onStation: (StationSource) -> Unit,
) {
    val context = LocalContext.current
    var scannerOpen by rememberSaveable { mutableStateOf(false) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permissionDenied = !it
        scannerOpen = it
    }

    StationPage("Find the station", "Back to report", onBack) {
        Text("Demo trail map", style = MaterialTheme.typography.titleMedium, color = Green)
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE3C4))) {
            TrailMap(showStart = rehearsal)
        }
        if (rehearsal) {
            Text("Blue dot · Demo start", style = MaterialTheme.typography.bodySmall)
        }
        Text("Green marker · Boot-brush station", style = MaterialTheme.typography.bodySmall)
        Text("The illustrated trail is for the demo.", style = MaterialTheme.typography.bodyMedium)

        Card(colors = CardDefaults.cardColors(containerColor = Paper)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(DemoBootBrush.name, color = Green, style = MaterialTheme.typography.titleLarge)
                Text("Follow the illustrated route. When you arrive, scan the station sign to check in and see cleaning instructions.")
            }
        }

        Button(
            onClick = {
                permissionDenied = false
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
                ) scannerOpen = true
                else cameraPermission.launch(Manifest.permission.CAMERA)
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
        ) { Text("Scan station QR", fontWeight = FontWeight.Bold) }
        if (permissionDenied) {
            Text(
                "Camera access is off. Try again or allow camera access in Android Settings.",
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        if (rehearsal) {
            OutlinedButton(
                onClick = { onStation(StationSource.DEMO) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Use demo station") }
        }
    }

    if (scannerOpen) {
        StationScanner(
            onClose = { scannerOpen = false },
            onValidCode = {
                scannerOpen = false
                onStation(StationSource.QR)
            },
        )
    }
}

@Composable
internal fun StationInstructions(
    model: ReportViewModel,
    source: StationSource,
    checkInId: String,
    sightingId: String?,
    onBack: () -> Unit,
    onReview: () -> Unit,
) {
    val events by remember(model, checkInId) { model.cleaning(checkInId) }.collectAsStateWithLifecycle(null)
    val saving = model.cleaningInProgress != null
    StationPage("Clean your boots", "Back to trail", onBack) {
        Text(
            if (source == StationSource.QR) "Station QR scanned" else "Demo station · Rehearsal",
            color = Green,
            style = MaterialTheme.typography.labelLarge,
        )
        Card(colors = CardDefaults.cardColors(containerColor = Paper)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(DemoBootBrush.name, color = Green, style = MaterialTheme.typography.titleLarge)
                Text("Brush both soles over the collection tray.")
                Text("Check the tread and keep loose debris in the tray.")
            }
        }
        val recorded = events?.singleOrNull()
        if (events == null) {
            Text("Loading check-in…")
        } else if (recorded == null) {
            Button(
                onClick = { model.recordCleaning(checkInId, source, sightingId) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving,
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
            ) { Text(if (saving) "Recording…" else "I cleaned my boots", fontWeight = FontWeight.Bold) }
        } else {
            Text(
                "Cleaning recorded · Self-reported",
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.titleMedium,
                color = Green,
            )
            Text(formatTimestamp(recorded.recordedAt))
            Button(onClick = onReview, modifier = Modifier.fillMaxWidth()) { Text("Open ranger review") }
        }
        if (model.cleaningError == checkInId && recorded == null) {
            Text(
                "Could not record the cleaning. Tap I cleaned my boots to retry.",
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
internal fun StationPage(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Scaffold(containerColor = Sand) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                TextButton(onClick = onBack) { Text(backLabel) }
            }
            Text(title, style = MaterialTheme.typography.headlineLarge,
                color = Green, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun TrailMap(showStart: Boolean) {
    val description = if (showStart) "Illustrated trail from the demo start to the boot-brush station"
    else "Illustrated trail with the boot-brush station"
    Canvas(
        Modifier.fillMaxWidth().height(220.dp).semantics { contentDescription = description },
    ) {
        fun point(x: Float, y: Float) = Offset(size.width * x, size.height * y)

        drawCircle(Color(0xFFDBCDA4), size.height * .30f, point(.18f, .26f))
        drawCircle(Color(0xFFE5D3AB), size.height * .40f, point(.84f, .86f))
        val route = Path().apply {
            moveTo(point(.16f, .84f).x, point(.16f, .84f).y)
            cubicTo(
                point(.32f, .79f).x, point(.32f, .79f).y,
                point(.20f, .45f).x, point(.20f, .45f).y,
                point(.46f, .54f).x, point(.46f, .54f).y,
            )
            cubicTo(
                point(.64f, .62f).x, point(.64f, .62f).y,
                point(.64f, .30f).x, point(.64f, .30f).y,
                point(.82f, .26f).x, point(.82f, .26f).y,
            )
        }
        drawPath(route, Paper, style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round))
        drawPath(route, Green, style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round))
        if (showStart) {
            drawCircle(Paper, 8.dp.toPx(), point(.16f, .84f))
            drawCircle(Color(0xFF2168A6), 5.dp.toPx(), point(.16f, .84f))
        }
        val station = point(.82f, .26f)
        drawCircle(Paper, 15.dp.toPx(), station)
        drawCircle(Green, 12.dp.toPx(), station)
        drawCircle(Gold, 5.dp.toPx(), station)
    }
}
