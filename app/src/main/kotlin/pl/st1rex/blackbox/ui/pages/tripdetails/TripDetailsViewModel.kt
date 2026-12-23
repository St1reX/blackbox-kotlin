package pl.st1rex.blackbox.ui.pages.tripdetails

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.data.local.CompletedTrip
import pl.st1rex.blackbox.domain.analysis.TripAnalysis
import pl.st1rex.blackbox.domain.analysis.TripAnalyzer

internal class TripDetails(val trip: CompletedTrip, val analysis: TripAnalysis) {
    val route = mapRoute(analysis)
    val speed = reduceSeries(analysis.points, altitude = false)
    val altitude = reduceSeries(analysis.points, altitude = true)
}

/** Keeps completed analysis across rotations and cancels work when leaving the trip. */
internal class TripDetailsViewModel(id: UUID, repository: TripRepository) : ViewModel() {
    private val result = MutableStateFlow<Result<TripDetails?>?>(null)
    val state = result.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.Default) {
            result.value = try {
                Result.success(repository.read(id)?.let { trip ->
                    val analyzer = TripAnalyzer(trip.startedAtUtcMs, trip.endedAtUtcMs, trip.interrupted)
                    repository.forEachSample(id, analyzer::add)
                    val analysis = analyzer.finish()
                    TripDetails(trip, analysis)
                })
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Result.failure(error)
            }
        }
    }
}
