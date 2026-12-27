package dev.busung.s25uroot

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * A small entry point on Overview. It owns its state so the diagnostics feature stays out of the
 * already-large activity and does not add another global navigation destination.
 */
@Composable
internal fun DiagnosticsLauncher() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var report by remember { mutableStateOf<DiagnosticsReport?>(null) }
    var loading by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().clickable {
            open = true
            if (!loading) {
                loading = true
                scope.launch {
                    val result = runCatching { DiagnosticsCollector.collect(context) }
                    report = result.getOrNull()
                    result.exceptionOrNull()?.let {
                        AppLog.error(AppLogTags.APP, "Diagnostics collection failed", it)
                    }
                    loading = false
                }
            }
        },
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                Icons.Rounded.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(stringResource(R.string.diagnostics_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.diagnostics_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(stringResource(R.string.diagnostics_title)) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when {
                        loading -> {
                            CircularProgressIndicator()
                            Text(stringResource(R.string.diagnostics_running))
                        }
                        report == null -> Text(stringResource(R.string.diagnostics_failed))
                        else -> {
                            Text(report!!.deviceSummary, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                stringResource(
                                    R.string.diagnostics_summary,
                                    report!!.problemCount,
                                    report!!.warningCount,
                                    report!!.unknownCount,
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            HorizontalDivider()
                            report!!.checks.forEach { check ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    val (icon, tint) = when (check.severity) {
                                        DiagnosticSeverity.Pass -> Icons.Rounded.CheckCircle to MaterialTheme.colorScheme.primary
                                        DiagnosticSeverity.Warning -> Icons.Rounded.Warning to MaterialTheme.colorScheme.tertiary
                                        DiagnosticSeverity.Problem -> Icons.Rounded.Error to MaterialTheme.colorScheme.error
                                        DiagnosticSeverity.Unknown -> Icons.Rounded.Info to MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(check.title, style = MaterialTheme.typography.titleSmall)
                                        Text(check.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                AppDialogActions(
                    listOf(
                        AppAction(
                            label = R.string.diagnostics_copy,
                            role = AppActionRole.Priority,
                            enabled = report != null && !loading,
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(
                                    ClipData.newPlainText("RootMyGalaxy++ diagnostics", report!!.asText()),
                                )
                                Toast.makeText(context, R.string.diagnostics_copied, Toast.LENGTH_SHORT).show()
                            },
                        ),
                        AppAction(
                            label = R.string.action_close,
                            onClick = { open = false },
                        ),
                    ),
                )
            },
        )
    }
}
