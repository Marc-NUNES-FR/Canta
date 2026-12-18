package io.github.samolego.canta.ui.dialog

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.app.AppBadgeInfo
import io.github.samolego.canta.data.app.AppExport
import io.github.samolego.canta.data.app.ExportOptions
import io.github.samolego.canta.data.app.ExportScope
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.cancel
import io.github.samolego.canta.generated.resources.copy
import io.github.samolego.canta.generated.resources.export_apps
import io.github.samolego.canta.generated.resources.export_badge
import io.github.samolego.canta.generated.resources.export_badge_all
import io.github.samolego.canta.generated.resources.export_badge_unclassified
import io.github.samolego.canta.generated.resources.export_copied
import io.github.samolego.canta.generated.resources.export_no_apps
import io.github.samolego.canta.generated.resources.export_scope
import io.github.samolego.canta.generated.resources.export_scope_all
import io.github.samolego.canta.generated.resources.export_scope_current
import io.github.samolego.canta.generated.resources.export_scope_installed
import io.github.samolego.canta.generated.resources.export_scope_selected
import io.github.samolego.canta.generated.resources.export_scope_uninstalled
import io.github.samolego.canta.generated.resources.share
import io.github.samolego.canta.generated.resources.status_installed
import io.github.samolego.canta.generated.resources.status_uninstalled
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private const val EXPORT_FILE_NAME = "canta-apps.txt"

/**
 * Export the app list as plain text: choose a scope (selection, current
 * list, installed/uninstalled) and an optional badge restriction, then
 * copy or share the result.
 */
@Composable
fun ExportAppsDialog(
    appListModel: AppListViewModel,
    platform: CantaPlatform,
    onDismissRequest: () -> Unit,
) {
    var scope by remember { mutableStateOf(ExportScope.SELECTED) }
    var badge by remember { mutableStateOf<AppBadgeInfo?>(null) }
    var includeUnclassified by remember { mutableStateOf(true) }
    val coroutineScope = rememberCoroutineScope()

    val exportedApps = AppExport.appsFor(
        apps = appListModel.apps,
        currentList = appListModel.appList,
        selected = appListModel.selectedApps,
        options = ExportOptions(scope, badge, includeUnclassified),
    )

    // Localized labels, resolved here so the export is built off-composition.
    val statusInstalled = stringResource(Res.string.status_installed)
    val statusUninstalled = stringResource(Res.string.status_uninstalled)
    val badgeNames = AppBadgeInfo.entries.associateWith { badge ->
        badge.name.lowercase().replaceFirstChar { it.uppercase() }
    }
    val scopeNames = ExportScope.entries.associateWith { scopeLabel(it) }

    val text = AppExport.buildText(
        apps = exportedApps,
        options = ExportOptions(scope, badge, includeUnclassified),
        timestamp = Clock.System.now().toString().take(19).replace('T', ' '),
        statusLabel = { app -> if (app.isUninstalled) statusUninstalled else statusInstalled },
        badgeLabel = { badgeNames[it] ?: it.name },
        scopeLabel = { scopeNames[it] ?: it.name },
    )

    CantaDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(Res.string.export_apps),
        widthFraction = 0.9f,
        scrollable = true,
        buttons = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(Res.string.cancel)) }
            TextButton(
                enabled = exportedApps.isNotEmpty(),
                onClick = {
                    coroutineScope.launch {
                        platform.copyToClipboard(text)
                        platform.showMessage(getString(Res.string.export_copied))
                    }
                    onDismissRequest()
                },
            ) { Text(stringResource(Res.string.copy)) }
            TextButton(
                enabled = exportedApps.isNotEmpty(),
                onClick = {
                    coroutineScope.launch { platform.shareText(EXPORT_FILE_NAME, text) }
                    onDismissRequest()
                },
            ) { Text(stringResource(Res.string.share)) }
        },
    ) {
        Text(stringResource(Res.string.export_scope), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        RadioRow(
            selected = scope == ExportScope.SELECTED,
            label = stringResource(Res.string.export_scope_selected),
            enabled = appListModel.selectedApps.isNotEmpty(),
            onClick = { scope = ExportScope.SELECTED },
        )
        RadioRow(
            selected = scope == ExportScope.CURRENT_LIST,
            label = stringResource(Res.string.export_scope_current),
            onClick = { scope = ExportScope.CURRENT_LIST },
        )
        RadioRow(
            selected = scope == ExportScope.ALL,
            label = stringResource(Res.string.export_scope_all),
            onClick = { scope = ExportScope.ALL },
        )
        RadioRow(
            selected = scope == ExportScope.INSTALLED,
            label = stringResource(Res.string.export_scope_installed),
            onClick = { scope = ExportScope.INSTALLED },
        )
        RadioRow(
            selected = scope == ExportScope.UNINSTALLED,
            label = stringResource(Res.string.export_scope_uninstalled),
            onClick = { scope = ExportScope.UNINSTALLED },
        )

        Spacer(Modifier.height(12.dp))
        Text(stringResource(Res.string.export_badge), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        RadioRow(
            selected = badge == null,
            label = stringResource(Res.string.export_badge_all),
            onClick = { badge = null; includeUnclassified = true },
        )
        AppBadgeInfo.entries.forEach { entry ->
            RadioRow(
                selected = badge == entry,
                label = badgeNames[entry] ?: entry.name,
                onClick = { badge = entry },
            )
        }
        RadioRow(
            selected = badge == null && !includeUnclassified,
            enabled = badge == null,
            label = stringResource(Res.string.export_badge_unclassified),
            onClick = { badge = null; includeUnclassified = false },
        )

        Spacer(Modifier.height(12.dp))
        Text(
            text = if (exportedApps.isEmpty()) stringResource(Res.string.export_no_apps)
            else stringResource(Res.string.export_count, exportedApps.size),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun scopeLabel(scope: ExportScope): String = when (scope) {
    ExportScope.SELECTED -> stringResource(Res.string.export_scope_selected)
    ExportScope.CURRENT_LIST -> stringResource(Res.string.export_scope_current)
    ExportScope.ALL -> stringResource(Res.string.export_scope_all)
    ExportScope.INSTALLED -> stringResource(Res.string.export_scope_installed)
    ExportScope.UNINSTALLED -> stringResource(Res.string.export_scope_uninstalled)
}

/** A radio button with a label, where the whole row is one selectable item. */
@Composable
private fun RadioRow(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        RadioButton(selected = selected, onClick = null, enabled = enabled)
    }
}