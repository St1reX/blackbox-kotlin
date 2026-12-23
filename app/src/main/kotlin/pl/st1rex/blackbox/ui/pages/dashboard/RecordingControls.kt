package pl.st1rex.blackbox.ui.pages.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.LifecycleResumeEffect
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GpsReading
import pl.st1rex.blackbox.tracking.gps.GpsStatus
import pl.st1rex.blackbox.tracking.recording.RecordingState
import pl.st1rex.blackbox.tracking.recording.RecoveryState
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.RecordingIndicator
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.theme.surfaceGradient
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Separates session state from independent provider and resource warnings. */
@Composable
internal fun SessionStatus(state: RecordingState, recovery: RecoveryState) {
    val colors = RikkaTheme.colors
    when {
        state == RecordingState.Recording -> RecordingLight()
        state.active -> RecordingIndicator(state)
        recovery == RecoveryState.CHECKING -> StatusLight(stringResource(R.string.recovery_checking), colors.onMuted)
        recovery == RecoveryState.FAILED -> StatusLight(stringResource(R.string.recovery_failed), colors.destructive)
        state is RecordingState.Error -> RecordingIndicator(state)
        recovery == RecoveryState.RECOVERED -> StatusLight(stringResource(R.string.recovery_done), colors.warning)
        else -> StatusLight(stringResource(R.string.dashboard_preview), colors.onMuted, Symbol.RECORD)
    }
}

/** Keeps Stop available during signal loss and prevents repeated commands during transitions. */
@Composable
fun RecordingControls(
    state: RecordingState,
    recovery: RecoveryState,
    status: GpsStatus,
    reading: GpsReading?,
    confirmStop: Boolean,
    live: DashboardUiState?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm)) {
        val action = when {
            state == RecordingState.Recording -> R.string.dashboard_stop
            recovery == RecoveryState.CHECKING -> null
            recovery == RecoveryState.FAILED -> R.string.recovery_retry
            state.active || status == GpsStatus.CHECKING -> null
            status == GpsStatus.DISABLED || reading == GpsReading.PermissionRequired -> R.string.device_setup
            else -> R.string.dashboard_start
        }
        var confirming by remember(state, confirmStop) { mutableStateOf(false) }
        if (action != null) {
            ActionButton(stringResource(action), {
                if (state == RecordingState.Recording && confirmStop) confirming = true else onAction()
            }, Modifier.fillMaxWidth(), inverse = state == RecordingState.Recording)
        }
        if (confirming) {
            StopConfirmation(live, onDismiss = { confirming = false }) {
                confirming = false
                onAction()
            }
        }
    }
}

/** Keeps the current totals visible until the user explicitly ends the session. */
@Composable
private fun StopConfirmation(live: DashboardUiState?, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val colors = RikkaTheme.colors
    val gap = RikkaTheme.spacing
    val type = RikkaTheme.typography
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().background(surfaceGradient, RikkaTheme.shapes.xl)
                .verticalScroll(rememberScrollState()).padding(gap.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(gap.md),
        ) {
            RecordingLight()
            BasicText(
                stringResource(R.string.stop_question),
                style = type.h2.copy(color = colors.onSurface, textAlign = TextAlign.Center),
            )
            TripMetrics(live, demo = false)
            BasicText(
                stringResource(R.string.stop_note),
                style = type.small.copy(color = colors.onMuted, textAlign = TextAlign.Center),
            )
            ActionButton(stringResource(R.string.stop_confirm), onConfirm, Modifier.fillMaxWidth())
            Box(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(stringResource(R.string.stop_cancel), style = type.p.copy(color = colors.onSurface))
            }
        }
    }
}

/** Restores the host view's original flag when leaving the dashboard or pausing the activity. */
@Composable
internal fun KeepDashboardAwake() {
    val view = LocalView.current
    LifecycleResumeEffect(view) {
        val original = view.keepScreenOn
        view.keepScreenOn = true
        onPauseOrDispose { view.keepScreenOn = original }
    }
}
