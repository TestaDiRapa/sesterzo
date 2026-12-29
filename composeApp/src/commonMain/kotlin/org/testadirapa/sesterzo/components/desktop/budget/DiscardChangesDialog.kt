package org.testadirapa.sesterzo.components.desktop.budget

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import sesterzo.composeapp.generated.resources.Res
import sesterzo.composeapp.generated.resources.month_worksheet_discard
import sesterzo.composeapp.generated.resources.month_worksheet_leave_keep
import sesterzo.composeapp.generated.resources.month_worksheet_leave_text
import sesterzo.composeapp.generated.resources.month_worksheet_leave_title

@Composable
fun DiscardChangesDialog(
	onKeepEditing: () -> Unit,
	onDiscard: () -> Unit,
) {
	AlertDialog(
		onDismissRequest = onKeepEditing,
		title = {
			Text(
				text = stringResource(Res.string.month_worksheet_leave_title),
				style = MaterialTheme.typography.titleLarge,
			)
		},
		text = {
			Text(
				text = stringResource(Res.string.month_worksheet_leave_text),
				style = MaterialTheme.typography.bodyLarge,
			)
		},
		confirmButton = {
			TextButton(onClick = onDiscard) {
				Text(stringResource(Res.string.month_worksheet_discard), color = colorScheme.error)
			}
		},
		dismissButton = {
			TextButton(onClick = onKeepEditing) {
				Text(stringResource(Res.string.month_worksheet_leave_keep), color = colorScheme.onSurface)
			}
		},
		containerColor = colorScheme.surface,
		titleContentColor = colorScheme.onSurface,
		textContentColor = colorScheme.onSurfaceVariant,
	)
}
