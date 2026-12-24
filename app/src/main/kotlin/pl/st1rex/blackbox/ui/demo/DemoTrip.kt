package pl.st1rex.blackbox.ui.demo

/** Read-only display values shared by the dashboard and history previews. */
object DemoTrip {
    const val distance = "24,81 km"
    const val duration = "00:28:42"

    private val speedsKmh = listOf(
        42, 43, 46, 45, 50, 57, 55, 60, 67, 68, 66, 70, 76, 80, 77,
        79, 74, 65, 63, 56, 49, 50, 45, 38, 40, 35, 41, 47, 49, 54,
        63, 61, 70, 72, 81, 83, 91, 94, 92, 98, 96, 93, 86, 85, 78,
        76, 67, 64, 69, 66, 70, 78, 76, 81, 88, 85, 90, 92, 89, 87,
    )
    val speedKmh = speedsKmh.last()
    val minimumKmh = speedsKmh.min()
    val maximumKmh = speedsKmh.max()
    const val trendCeiling = 120
    val trend = speedsKmh.map { it.toFloat() / trendCeiling }
}
