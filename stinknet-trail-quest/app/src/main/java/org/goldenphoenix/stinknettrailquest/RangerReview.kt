package org.goldenphoenix.stinknettrailquest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun RangerReview(
    model: ReportViewModel,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onBack: () -> Unit,
    backLabel: String,
) {
    val sightings by model.sightings.collectAsStateWithLifecycle()
    if (selectedId != null) {
        StationPage("Sighting details", "Back to sightings", onBack) {
            Text("Local demo", color = Green)
            sightings.firstOrNull { it.id == selectedId }?.let { sighting ->
                SightingDetails(model, sighting)
            }
        }
        return
    }

    Scaffold(containerColor = Sand) { insets ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(insets),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                TextButton(onClick = onBack) { Text(backLabel) }
                Text(
                    "Ranger review",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Green,
                )
                Text("Local demo", color = Green)
            }
            if (sightings.isEmpty()) {
                item { Text("Saved sightings will appear here.") }
            }
            items(sightings, key = { it.id }) { sighting ->
                Card(
                    onClick = { onSelect(sighting.id) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Paper),
                ) {
                    Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val photo = sighting.photoName?.let(model::savedPhoto)
                        if (photo != null) {
                            PhotoPreview(photo, sample = false, modifier = Modifier.size(72.dp), maxImageSize = 320)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Possible stinknet", style = MaterialTheme.typography.titleMedium, color = Green)
                            Text(ReviewStatus.labelFor(sighting.status), fontWeight = FontWeight.SemiBold)
                            Text(
                                locationLine(sighting.latitude, sighting.longitude, sighting.accuracyMeters, sighting.locationSource),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(formatTimestamp(sighting.createdAt))
                            if (sighting.note.isNotBlank()) Text(sighting.note, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SightingDetails(model: ReportViewModel, sighting: Sighting) {
    val sample = sighting.photoSource == "SAMPLE"
    Card(colors = CardDefaults.cardColors(containerColor = Paper)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Possible stinknet", style = MaterialTheme.typography.titleLarge, color = Green)
            Text(
                ReviewStatus.labelFor(sighting.status),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                fontWeight = FontWeight.SemiBold,
            )
            Text(if (sample) "Sample image" else "Camera photo")
            PhotoPreview(sighting.photoName?.let(model::savedPhoto), sample)
            Text("Captured · ${formatTimestamp(sighting.createdAt)}")
            Text(locationLine(sighting.latitude, sighting.longitude, sighting.accuracyMeters, sighting.locationSource))
            if (sighting.note.isNotBlank()) Text(sighting.note)
            sighting.reviewedAt?.let { Text("Reviewed · ${formatTimestamp(it)}") }
        }
    }
    Button(
        onClick = { model.review(sighting.id, ReviewStatus.VERIFIED) },
        modifier = Modifier.fillMaxWidth(),
        enabled = !model.reviewInProgress && sighting.status != ReviewStatus.VERIFIED.name,
    ) { Text("Verify sighting") }
    OutlinedButton(
        onClick = { model.review(sighting.id, ReviewStatus.NEEDS_FOLLOW_UP) },
        modifier = Modifier.fillMaxWidth(),
        enabled = !model.reviewInProgress && sighting.status != ReviewStatus.NEEDS_FOLLOW_UP.name,
    ) { Text("Needs follow-up") }
    model.reviewError?.let {
        Text(it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
}
