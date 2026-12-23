package pl.st1rex.blackbox.ui.components

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.BuildConfig
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.local.DATABASE_VERSION
import pl.st1rex.blackbox.data.storageReports

/** Observes the current file sizes and optional Room totals only while visible. */
@Composable
fun StorageCard(detailed: Boolean) {
    val context = LocalContext.current
    val app = context.applicationContext as BlackboxApplication
    val reports = remember(app, detailed) { app.storageReports(detailed) }
    val report by reports.collectAsStateWithLifecycle(null, minActiveState = Lifecycle.State.RESUMED)
    val data = report?.getOrNull()
    val description = if (report == null) {
        stringResource(R.string.storage_loading)
    } else if (data == null) {
        stringResource(R.string.storage_unavailable)
    } else {
        val sizes = stringResource(
            R.string.storage_sizes,
            Formatter.formatFileSize(context, data.databaseBytes),
            Formatter.formatFileSize(context, data.mapBytes),
            Formatter.formatFileSize(context, data.freeBytes),
        )
        val totals = data.counts
        if (totals == null) sizes else sizes + "\n" + stringResource(
            R.string.storage_counts, totals.trips, totals.samples, totals.events, totals.interrupted, totals.trashed,
        )
    }
    InfoCard(stringResource(R.string.storage_title), description)
}

/** Combines the packaged version and the same schema constant passed to Room. */
@Composable
fun versionLabel(): String = stringResource(R.string.app_version, BuildConfig.VERSION_NAME, DATABASE_VERSION)
