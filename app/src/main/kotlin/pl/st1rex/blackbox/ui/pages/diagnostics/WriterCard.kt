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
import pl.st1rex.blackbox.tracking.recording.messageId
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.formatTripTime
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Distinguishes committed samples from pending writes and timestamps observed failures. */
@Composable
internal fun WriterCard() {
    val recorder = (LocalContext.current.applicationContext as BlackboxApplication).recorder
    val progress by recorder.progress.collectAsStateWithLifecycle()
    val queued by recorder.queueSize.collectAsStateWithLifecycle()
    val failure by recorder.lastFailure.collectAsStateWithLifecycle()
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
    val description = stringResource(
        R.string.write_report, progress?.savedSamples?.toString() ?: "—", queued, RecorderConfig.QUEUE_CAPACITY, age,
    )
    InfoCard(stringResource(R.string.write_title), description) {
        val issue = failure
        if (issue != null) {
            StatusLight(
                stringResource(R.string.last_failure, formatTripTime(issue.timeUtcMs), stringResource(issue.error.messageId())),
                RikkaTheme.colors.warning,
            )
        } else {
            StatusLight(stringResource(R.string.no_failure), RikkaTheme.colors.onMuted)
        }
    }
}
