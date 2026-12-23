package pl.st1rex.blackbox.ui.components

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.BuildConfig
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.StorageReport
import pl.st1rex.blackbox.data.local.DATABASE_VERSION
import pl.st1rex.blackbox.data.storageReports

/** Reads Room totals only when a visible detail view needs them. */
@Composable
internal fun storageReport(detailed: Boolean): Result<StorageReport>? {
    val app = LocalContext.current.applicationContext as BlackboxApplication
    val reports = remember(app, detailed) { app.storageReports(detailed) }
    return reports.collectAsStateWithLifecycle(null, minActiveState = Lifecycle.State.RESUMED).value
}

/** Separates database totals from free space and the optional map archive. */
@Composable
internal fun StorageCard() {
    val context = LocalContext.current
    val report = storageReport(true)
    val data = report?.getOrNull()
    if (data == null) {
        Notice(stringResource(if (report == null) R.string.storage_loading else R.string.storage_unavailable))
        return
    }
    SatinGroup {
        SatinRow(Symbol.DATABASE, stringResource(R.string.space_warning), Formatter.formatFileSize(context, data.freeBytes))
        RowDivider()
        SatinRow(Symbol.TABLE, stringResource(R.string.storage_title), Formatter.formatFileSize(context, data.databaseBytes))
        RowDivider()
        SatinRow(Symbol.MAP, stringResource(R.string.map_short), Formatter.formatFileSize(context, data.mapBytes))
    }
    data.counts?.let { counts ->
        SatinGroup {
            SatinRow(Symbol.ROUTE, stringResource(R.string.storage_trips), counts.trips.toString())
            RowDivider()
            SatinRow(Symbol.ALERT, stringResource(R.string.storage_partial), counts.interrupted.toString())
            RowDivider()
            SatinRow(Symbol.TRASH, stringResource(R.string.storage_trashed), counts.trashed.toString())
        }
        SatinGroup {
            SatinRow(Symbol.PIN, stringResource(R.string.saved_samples), counts.samples.toString())
            RowDivider()
            SatinRow(Symbol.PULSE, stringResource(R.string.storage_events), counts.events.toString())
        }
    }
}

/** Combines the packaged version and the same schema constant passed to Room. */
@Composable
fun versionLabel(): String = stringResource(R.string.app_version, BuildConfig.VERSION_NAME, DATABASE_VERSION)
