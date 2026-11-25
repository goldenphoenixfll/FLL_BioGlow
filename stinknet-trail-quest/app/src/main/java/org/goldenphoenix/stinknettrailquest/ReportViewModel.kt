package org.goldenphoenix.stinknettrailquest

import android.annotation.SuppressLint
import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume

data class ReportLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?,
    val source: String,
)

data class ReportDraft(
    val cameraPhoto: File? = null,
    val samplePhoto: Boolean = false,
    val location: ReportLocation? = null,
    val note: String = "",
    val photoSuggestion: PlantSuggestion? = null,
) {
    val ready: Boolean get() = (cameraPhoto != null || samplePhoto) && location != null
}

class ReportViewModel(private val app: Application) : AndroidViewModel(app) {
    private val store = SightingStore(app)
    private var classificationJob: Job? = null
    val latest = store.latest.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val sightings = store.sightings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var cleaningInProgress by mutableStateOf<String?>(null)
        private set
    var cleaningError by mutableStateOf<String?>(null)
        private set
    var reviewInProgress by mutableStateOf(false)
        private set
    var reviewError by mutableStateOf<String?>(null)
        private set

    fun cleaning(checkInId: String): Flow<List<CleaningEvent>> = store.cleaning(checkInId)

    internal fun recordCleaning(checkInId: String, source: StationSource, sightingId: String?) {
        if (cleaningInProgress != null) return
        cleaningInProgress = checkInId
        cleaningError = null
        viewModelScope.launch {
            try {
                store.recordCleaning(
                    CleaningEvent(checkInId, DemoBootBrush.id, System.currentTimeMillis(), source.name, sightingId)
                )
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                cleaningError = checkInId
            } finally {
                cleaningInProgress = null
            }
        }
    }

    fun clearReviewError() { reviewError = null }

    internal fun review(id: String, status: ReviewStatus) {
        if (reviewInProgress) return
        reviewInProgress = true
        clearReviewError()
        viewModelScope.launch {
            try {
                store.review(id, status)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                reviewError = "Could not save the decision. Try again."
            } finally {
                reviewInProgress = false
            }
        }
    }

    var draft by mutableStateOf(ReportDraft())
        private set
    var locating by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    fun setNote(note: String) { draft = draft.copy(note = note.take(250)) }

    fun showMessage(message: String) { this.message = message }

    fun acceptPhoto(file: File) {
        classificationJob?.cancel()
        draft.cameraPhoto?.delete()
        draft = draft.copy(cameraPhoto = file, samplePhoto = false, photoSuggestion = PlantSuggestion.CHECKING)
        message = null
        classificationJob = viewModelScope.launch {
            val suggestion = try {
                withContext(Dispatchers.IO) { StinknetClassifier.classify(app, file) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                PlantSuggestion.UNAVAILABLE
            } catch (error: LinkageError) {
                PlantSuggestion.UNAVAILABLE
            }
            if (draft.cameraPhoto == file) draft = draft.copy(photoSuggestion = suggestion)
        }
    }

    fun useSamplePhoto() {
        classificationJob?.cancel()
        draft.cameraPhoto?.delete()
        draft = draft.copy(cameraPhoto = null, samplePhoto = true, photoSuggestion = null)
        message = null
    }

    fun useDemoLocation() {
        if (locating) return
        draft = draft.copy(location = ReportLocation(33.3062, -111.8413, null, "DEMO"))
        message = null
    }

    fun disableRehearsal() {
        if (draft.samplePhoto) draft = draft.copy(samplePhoto = false)
        if (draft.location?.source == "DEMO") draft = draft.copy(location = null)
    }

    @SuppressLint("MissingPermission")
    fun locate(precise: Boolean) {
        if (locating || saving) return
        locating = true
        message = null
        viewModelScope.launch {
            try {
                val fix = withTimeoutOrNull(12_000) {
                    suspendCancellableCoroutine<ReportLocation?> { continuation ->
                        val token = CancellationTokenSource()
                        continuation.invokeOnCancellation { token.cancel() }
                        val priority = if (precise) Priority.PRIORITY_HIGH_ACCURACY
                            else Priority.PRIORITY_BALANCED_POWER_ACCURACY
                        LocationServices.getFusedLocationProviderClient(app)
                            .getCurrentLocation(priority, token.token)
                            .addOnCompleteListener { task ->
                                if (!continuation.isActive) return@addOnCompleteListener
                                val location = if (task.isSuccessful) task.result else null
                                continuation.resume(location?.let {
                                    ReportLocation(it.latitude, it.longitude,
                                        it.accuracy.takeIf { _ -> it.hasAccuracy() }, "DEVICE")
                                })
                            }
                    }
                }
                if (fix != null) draft = draft.copy(location = fix)
                else message = "No location fix. Check that location is on and retry, or choose a demo location."
            } catch (error: SecurityException) {
                message = "Location permission is unavailable. You can retry or use a demo location."
            } finally {
                locating = false
            }
        }
    }

    fun savedPhoto(name: String): File = store.photo(name)

    fun save() {
        val input = draft
        val location = input.location ?: return
        if (!input.ready || saving || locating) return
        saving = true
        message = null
        val id = UUID.randomUUID().toString()
        val sighting = Sighting(
            id = id,
            photoName = input.cameraPhoto?.let { "$id.jpg" },
            photoSource = if (input.samplePhoto) "SAMPLE" else "CAMERA",
            latitude = location.latitude,
            longitude = location.longitude,
            accuracyMeters = location.accuracyMeters,
            locationSource = location.source,
            note = input.note.trim(),
            createdAt = input.cameraPhoto?.lastModified()?.takeIf { it > 0 } ?: System.currentTimeMillis(),
        )
        viewModelScope.launch {
            try {
                store.save(sighting, input.cameraPhoto)
                input.cameraPhoto?.delete()
                draft = ReportDraft()
                message = "Sighting saved on this device."
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                message = "Could not save the sighting. Your draft is still here. Try again."
            } finally {
                saving = false
            }
        }
    }
}
