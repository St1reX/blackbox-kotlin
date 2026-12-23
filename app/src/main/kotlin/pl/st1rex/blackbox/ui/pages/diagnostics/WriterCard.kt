package pl.st1rex.blackbox.ui.pages.diagnostics

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.RecorderConfig
import pl.st1rex.blackbox.ui.components.RowDivider
import pl.st1rex.blackbox.ui.components.SatinGroup
import pl.st1rex.blackbox.ui.components.SatinRow
import pl.st1rex.blackbox.ui.components.Symbol

/** Shows committed samples, pending writes and the age of the last write. */
@Composable
internal fun WriterCard() {
    val recorder = (LocalContext.current.applicationContext as BlackboxApplication).recorder
    val progress by recorder.progress.collectAsStateWithLifecycle()
    val queued by recorder.queueSize.collectAsStateWithLifecycle()
    val last = progress?.lastWriteElapsedMs
    val age = if (last == null) "—" else {
        val ticks = remember {
            flow {
                while (true) {
                    emit(SystemClock.elapsedRealtime())
                    delay(1_000L)
                }
            }
        }
        val now by ticks.collectAsStateWithLifecycle(SystemClock.elapsedRealtime(), minActiveState = Lifecycle.State.RESUMED)
        stringResource(R.string.write_age, (now - last).coerceAtLeast(0) / 1_000L)
    }
    SatinGroup {
        SatinRow(Symbol.TABLE, stringResource(R.string.saved_samples), progress?.savedSamples?.toString() ?: "—")
        RowDivider()
        SatinRow(Symbol.DATABASE, stringResource(R.string.diag_queue), "$queued / ${RecorderConfig.QUEUE_CAPACITY}")
        RowDivider()
        SatinRow(Symbol.TIME, stringResource(R.string.diag_last_write), age)
    }
}
