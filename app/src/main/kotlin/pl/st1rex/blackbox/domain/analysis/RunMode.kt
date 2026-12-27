package pl.st1rex.blackbox.domain.analysis

/** Names are persisted in Room and ZIP. Only the displayed thresholds use km/h. */
internal enum class RunMode(val startKmh: Int, val finishKmh: Int) {
    ZERO_TO_100(0, 100),
    HUNDRED_TO_200(100, 200),
    SIXTY_TO_120(60, 120),
    HUNDRED_TO_ZERO(100, 0);

    // Match the precision of GPS speed before widening it for calculations.
    val startMps = (startKmh / 3.6).toFloat().toDouble()
    val finishMps = (finishKmh / 3.6).toFloat().toDouble()
    val braking = finishKmh < startKmh
}
