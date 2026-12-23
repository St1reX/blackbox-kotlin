package pl.st1rex.blackbox.ui.pages.dashboard

import pl.st1rex.blackbox.tracking.recording.SessionProgress
import pl.st1rex.blackbox.tracking.resources.DeviceResources

/** Committed session data and device status, independent of the current GPS fix. */
data class DashboardUiState(
    val progress: SessionProgress? = null,
    val resources: DeviceResources? = null,
    val nowMs: Long = 0,
)
