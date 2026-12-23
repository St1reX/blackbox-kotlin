package pl.st1rex.blackbox.tracking.recording

/** A session survives signal loss and only starts on an explicit command. */
sealed class RecordingState(val active: Boolean) {
    data object Idle : RecordingState(false)
    data object Starting : RecordingState(true)
    data object Recording : RecordingState(true)
    data object Stopping : RecordingState(true)
    data class Error(val reason: RecordingError) : RecordingState(false)
}

enum class RecordingError {
    NEEDS_SETUP, START_FAILED, WRITE_FAILED, INTERRUPTED, LOW_STORAGE, LOW_BATTERY, OVERHEATED,
}

enum class RecoveryState { CHECKING, READY, RECOVERED, FAILED }
