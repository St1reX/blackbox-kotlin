package pl.st1rex.blackbox.data.settings

import pl.st1rex.blackbox.data.maps.MapSource

/** Safe defaults also apply while DataStore is opening. Null defers the first-run decision. */
data class AppSettings(
    val setupShown: Boolean? = null,
    val mapSource: MapSource = MapSource.LOCAL,
    val confirmStop: Boolean = true,
    val keepScreenOn: Boolean = false,
    val recordMotion: Boolean = false,
    val gpsLossSeconds: Int = 10,
    val batteryWarningPercent: Int = 15,
    val storageWarningMb: Int = 500,
) {
    companion object {
        val gpsLossOptions = listOf(5, 10, 15, 20, 30)
        val batteryOptions = listOf(10, 15, 20, 25, 30)
        val storageOptions = listOf(100, 250, 500, 1000, 2000)
    }
}
