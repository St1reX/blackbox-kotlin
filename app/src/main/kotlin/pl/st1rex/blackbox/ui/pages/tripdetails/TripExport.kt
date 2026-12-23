package pl.st1rex.blackbox.ui.pages.tripdetails

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.export.ExportFormat
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.InfoCard

private val fileTime = DateTimeFormatter.ofPattern("uuuuMMdd_HHmmss'Z'", Locale.ROOT).withZone(ZoneOffset.UTC)

/** Keeps the document launcher registered even when the export card scrolls off screen. */
@Composable
internal fun rememberTripExport(id: UUID, model: TripDetailsViewModel): (ExportFormat, Long) -> Unit {
    val resolver = LocalContext.current.applicationContext.contentResolver
    var pending by rememberSaveable(id) { mutableStateOf<ExportFormat?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val format = pending
        pending = null
        if (result.resultCode == Activity.RESULT_OK && format != null) {
            val uri = result.data?.data
            if (uri == null) model.pickerFailed() else model.export(resolver, uri, format)
        }
    }
    val state by model.exportState.collectAsStateWithLifecycle()
    val writing = state as? ExportState.Writing
    if (writing != null) {
        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        ) {
            InfoCard(stringResource(R.string.export_title), stringResource(R.string.export_progress, writing.percent)) {
                ActionButton(stringResource(R.string.export_cancel), model::cancelExport, Modifier.fillMaxWidth())
            }
        }
    }
    return { format, start ->
        if (pending == null && writing == null) {
            pending = format
            model.prepareExport()
            val timestamp = fileTime.format(Instant.ofEpochMilli(start))
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType(format.mimeType)
                .putExtra(Intent.EXTRA_LOCAL_ONLY, true)
                .putExtra(Intent.EXTRA_TITLE, "BLACKBOX_${timestamp}_${id.toString().take(8)}.${format.extension}")
            try {
                picker.launch(intent)
            } catch (_: ActivityNotFoundException) {
                pending = null
                model.pickerFailed()
            } catch (_: SecurityException) {
                pending = null
                model.pickerFailed()
            }
        }
    }
}

/** Offers raw export even when none of the recorded positions qualify for the route. */
@Composable
internal fun TripExportCard(model: TripDetailsViewModel, hasRoute: Boolean, onChoose: (ExportFormat) -> Unit) {
    val state by model.exportState.collectAsStateWithLifecycle()
    val message = when (val status = state) {
        is ExportState.Saved -> stringResource(R.string.export_saved, status.format.name)
        ExportState.PickerFailed -> stringResource(R.string.export_picker_failed)
        ExportState.Failed -> stringResource(R.string.export_failed)
        ExportState.Cancelled -> stringResource(R.string.export_cancelled)
        else -> stringResource(if (hasRoute) R.string.export_description else R.string.export_raw_only)
    }
    InfoCard(stringResource(R.string.export_title), message) {
        if (hasRoute) {
            ActionButton(stringResource(R.string.export_gpx), { onChoose(ExportFormat.GPX) }, Modifier.fillMaxWidth())
        }
        ActionButton(stringResource(R.string.export_csv), { onChoose(ExportFormat.CSV) }, Modifier.fillMaxWidth())
    }
}
