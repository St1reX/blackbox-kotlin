package pl.st1rex.blackbox.domain.statistics

import pl.st1rex.blackbox.tracking.RecorderConfig

/** Provisional limits for offline analysis, independent of recording decisions. */
internal object StatisticsConfig {
    const val GAP_NS = RecorderConfig.FIX_TIMEOUT_MS * 1_000_000L
    const val STOP_CONFIRMATION_NS = 5_000_000_000L
    const val START_MPS = 3.0 / 3.6
    const val STOP_MPS = 1.0 / 3.6
    const val MAX_POSITION_ERROR_METERS = 30.0
    const val MAX_SPEED_ERROR_MPS = 2.0
    const val MAX_SPEED_MPS = 100.0
    const val MAX_ACCELERATION_MPS2 = 12.0
    const val CLOCK_TOLERANCE_MS = 2_000L
}
