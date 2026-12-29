package org.testadirapa.sesterzo.components.desktop.budget

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.testadirapa.sesterzo.AppCtx
import org.testadirapa.sesterzo.components.input.CompactAmountField
import org.testadirapa.sesterzo.components.input.InlineTextField
import org.testadirapa.sesterzo.model.Amount
import org.testadirapa.sesterzo.models.AddedLine
import org.testadirapa.sesterzo.models.FormValue
import org.testadirapa.sesterzo.models.NameError
import org.testadirapa.sesterzo.models.Optional
import org.testadirapa.sesterzo.models.TableDraft
import org.testadirapa.sesterzo.models.WorksheetLine
import org.testadirapa.sesterzo.styles.typography.amountTextStyleMedium
import org.testadirapa.sesterzo.styles.typography.amountTextStyleSmall
import org.testadirapa.sesterzo.validators.defaultNameValidator
import sesterzo.composeapp.generated.resources.Res
import sesterzo.composeapp.generated.resources.add_entry_form_type_add_button_desktop
import sesterzo.composeapp.generated.resources.add_entry_form_type_label_invalid_error
import sesterzo.composeapp.generated.resources.cancel_icon
import sesterzo.composeapp.generated.resources.error_multiple_sources_with_same_name
import sesterzo.composeapp.generated.resources.month_worksheet_add_line
import sesterzo.composeapp.generated.resources.month_worksheet_amount_description
import sesterzo.composeapp.generated.resources.month_worksheet_column_difference
import sesterzo.composeapp.generated.resources.month_worksheet_column_line
import sesterzo.composeapp.generated.resources.month_worksheet_column_template
import sesterzo.composeapp.generated.resources.month_worksheet_empty
import sesterzo.composeapp.generated.resources.month_worksheet_invalid_amount
import sesterzo.composeapp.generated.resources.month_worksheet_name_placeholder
import sesterzo.composeapp.generated.resources.month_worksheet_new_line
import sesterzo.composeapp.generated.resources.month_worksheet_no_line
import sesterzo.composeapp.generated.resources.month_worksheet_remove
import sesterzo.composeapp.generated.resources.month_worksheet_reset
import sesterzo.composeapp.generated.resources.plus
import kotlin.math.abs

private const val NAME_WEIGHT = 27f
private const val AMOUNT_WEIGHT = 16f
private const val MONTH_WEIGHT = 21f
private const val DIFFERENCE_WEIGHT = 20f
private const val NO_AMOUNT = "–"

@Composable
fun WorksheetTable(
	title: String,
	soFarLabel: String,
	monthLabel: String,
	total: Amount,
	lines: List<WorksheetLine>,
	withoutLine: Map<String, Amount>,
	enabled: Boolean,
	onNewLine: (label: String, amount: Amount) -> AddedLine,
	onAddEntry: (label: String) -> Unit,
	onChange: ((TableDraft) -> TableDraft) -> Unit,
) {
	Card(
		border = BorderStroke(width = 1.dp, color = colorScheme.outline),
		colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
		modifier = Modifier.fillMaxWidth(),
	) {
		Row(
			modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 12.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(12.dp),
		) {
			Text(
				text = title,
				style = MaterialTheme.typography.titleMedium,
				fontWeight = FontWeight.SemiBold,
				color = colorScheme.onSurface,
			)
			Text(
				text = AppCtx.currency.writer(total),
				style = amountTextStyleMedium(),
				color = colorScheme.onSurface,
				modifier = Modifier.weight(1f),
			)
			AddLineButton(enabled = enabled, onClick = { onChange { it.withAdded(onNewLine("", 0)) } })
		}
		HorizontalDivider(color = colorScheme.outline)
		HeaderRow(soFarLabel = soFarLabel, monthLabel = monthLabel)
		lines.forEach { line ->
			key(line.added?.id ?: line.label) {
				HorizontalDivider(color = colorScheme.outlineVariant)
				LineRow(
					line = line,
					monthLabel = monthLabel,
					enabled = enabled,
					onAddEntry = { onAddEntry(line.label) },
					onChange = onChange,
				)
			}
		}
		withoutLine.forEach { entry ->
			key("without-line", entry.key) {
				HorizontalDivider(color = colorScheme.outlineVariant)
				WithoutLineRow(
					label = entry.key,
					soFar = entry.value,
					enabled = enabled,
					onAddEntry = { onAddEntry(entry.key) },
					onAdd = { onChange { it.withAdded(onNewLine(entry.key, entry.value)) } },
				)
			}
		}
		if (lines.isEmpty() && withoutLine.isEmpty()) {
			HorizontalDivider(color = colorScheme.outlineVariant)
			Text(
				text = stringResource(Res.string.month_worksheet_empty),
				style = MaterialTheme.typography.bodyMedium,
				color = colorScheme.onSurfaceVariant,
				modifier = Modifier.padding(12.dp),
			)
		}
	}
}

@Composable
private fun AddLineButton(enabled: Boolean, onClick: () -> Unit) {
	Row(
		modifier = Modifier
			.height(44.dp)
			.clip(RoundedCornerShape(8.dp))
			.clickable(enabled = enabled, role = Role.Button, onClick = onClick),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(6.dp),
	) {
		// The strokes of this icon are too thin to be drawn smaller
		Icon(
			painter = painterResource(Res.drawable.plus),
			contentDescription = null,
			tint = colorScheme.onPrimaryContainer,
			modifier = Modifier.size(18.dp),
		)
		Text(
			text = stringResource(Res.string.month_worksheet_add_line),
			style = MaterialTheme.typography.titleSmall,
			fontWeight = FontWeight.Bold,
			color = colorScheme.onPrimaryContainer,
			maxLines = 1,
		)
	}
}

@Composable
private fun HeaderRow(soFarLabel: String, monthLabel: String) {
	Row(modifier = Modifier.fillMaxWidth()) {
		HeaderCell(stringResource(Res.string.month_worksheet_column_line), NAME_WEIGHT, TextAlign.Start)
		HeaderCell(stringResource(Res.string.month_worksheet_column_template), AMOUNT_WEIGHT, TextAlign.End)
		HeaderCell(soFarLabel, AMOUNT_WEIGHT, TextAlign.End)
		HeaderCell(monthLabel, MONTH_WEIGHT, TextAlign.Start)
		HeaderCell(stringResource(Res.string.month_worksheet_column_difference), DIFFERENCE_WEIGHT, TextAlign.End)
	}
}

@Composable
private fun RowScope.HeaderCell(text: String, weight: Float, align: TextAlign) {
	Text(
		text = text,
		style = MaterialTheme.typography.labelMedium,
		color = colorScheme.onSurfaceVariant,
		textAlign = align,
		modifier = Modifier.weight(weight).padding(horizontal = 12.dp, vertical = 8.dp),
	)
}

@Composable
private fun RowScope.AmountCell(text: String) {
	Text(
		text = text,
		style = amountTextStyleSmall(),
		color = colorScheme.onSurfaceVariant,
		textAlign = TextAlign.End,
		maxLines = 1,
		modifier = Modifier.weight(AMOUNT_WEIGHT).padding(horizontal = 12.dp),
	)
}

@Composable
private fun NameText(label: String, modifier: Modifier = Modifier) {
	Text(
		text = label,
		style = MaterialTheme.typography.bodyLarge,
		fontWeight = FontWeight.SemiBold,
		color = colorScheme.onSurface,
		modifier = modifier,
	)
}

/** The read-only cells of a line: a click on them adds an entry to the line. */
@Composable
private fun RowScope.EntryCells(
	enabled: Boolean,
	onAddEntry: () -> Unit,
	cells: @Composable RowScope.() -> Unit,
) {
	val clickable = if (enabled) {
		Modifier.clickable(
			onClickLabel = stringResource(Res.string.add_entry_form_type_add_button_desktop),
			role = Role.Button,
			onClick = onAddEntry,
		)
	} else {
		Modifier
	}
	Row(
		modifier = Modifier
			.weight(NAME_WEIGHT + 2 * AMOUNT_WEIGHT)
			.then(clickable)
			.heightIn(min = 44.dp),
		verticalAlignment = Alignment.CenterVertically,
		content = cells,
	)
}

@Composable
private fun LineRow(
	line: WorksheetLine,
	monthLabel: String,
	enabled: Boolean,
	onAddEntry: () -> Unit,
	onChange: ((TableDraft) -> TableDraft) -> Unit,
) {
	val added = line.added
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.heightIn(min = 44.dp)
			.background(if (line.differs) colorScheme.surfaceVariant else colorScheme.surface),
		verticalAlignment = Alignment.CenterVertically,
	) {
		// A line that is not saved yet has no name to give to an entry
		EntryCells(enabled = enabled && added == null, onAddEntry = onAddEntry) {
			Column(modifier = Modifier.weight(NAME_WEIGHT).padding(horizontal = 12.dp, vertical = 4.dp)) {
				if (added == null) {
					NameText(line.label)
				} else {
					NameField(
						line = added,
						error = line.nameError,
						enabled = enabled,
						onValueChange = { name -> onChange { it.withUpdated(added.copy(label = name)) } },
					)
				}
			}
			AmountCell(line.template?.let { AppCtx.currency.writer(it) } ?: NO_AMOUNT)
			AmountCell(AppCtx.currency.writer(line.soFar))
		}
		Column(modifier = Modifier.weight(MONTH_WEIGHT).padding(horizontal = 12.dp, vertical = 4.dp)) {
			CompactAmountField(
				value = line.amount,
				onValueChange = { amount ->
					onChange {
						if (added == null) it.withAmount(line.label, amount) else it.withUpdated(added.copy(amount = amount))
					}
				},
				description = stringResource(Res.string.month_worksheet_amount_description, line.label, monthLabel),
				backgroundColor = if (line.differs) colorScheme.surface else colorScheme.surfaceVariant,
				enabled = enabled,
				isError = !line.isAmountValid,
				modifier = Modifier.fillMaxWidth(),
			)
			if (!line.isAmountValid) {
				ErrorText(stringResource(Res.string.month_worksheet_invalid_amount))
			}
		}
		Row(
			modifier = Modifier.weight(DIFFERENCE_WEIGHT).padding(horizontal = 12.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.End,
		) {
			if (line.differs) {
				Text(
					text = differenceText(line),
					style = amountTextStyleSmall(),
					color = colorScheme.onSurface,
					maxLines = 1,
				)
				UndoButton(
					description = if (line.template == null) {
						stringResource(Res.string.month_worksheet_remove, line.label)
					} else {
						stringResource(Res.string.month_worksheet_reset, line.label)
					},
					enabled = enabled,
					onClick = {
						onChange {
							when {
								added != null -> it.withoutAdded(added.id)
								line.template != null -> it.withAmount(line.label, line.template)
								else -> it.withRemoved(line.label)
							}
						}
					},
				)
			}
		}
	}
}

@Composable
private fun differenceText(line: WorksheetLine): String = when {
	line.isOnlyThisMonth -> stringResource(Res.string.month_worksheet_new_line)
	line.difference > 0 -> "+ ${AppCtx.currency.writer(line.difference)}"
	else -> "- ${AppCtx.currency.writer(abs(line.difference))}"
}

@Composable
private fun NameField(
	line: AddedLine,
	error: NameError?,
	enabled: Boolean,
	onValueChange: (String) -> Unit,
) {
	val focusRequester = remember { FocusRequester() }
	// The error of a line that was just added shows only after the name was edited or left empty
	var wasFocused by remember { mutableStateOf(false) }
	var showError by remember { mutableStateOf(line.label.isNotEmpty()) }
	LaunchedEffect(line.id) {
		if (line.label.isEmpty()) focusRequester.requestFocus()
	}
	InlineTextField(
		value = FormValue(
			value = if (showError) Optional.Present(line.label) else Optional.Absent,
			validator = defaultNameValidator,
		),
		placeholder = stringResource(Res.string.month_worksheet_name_placeholder),
		onValueChange = {
			showError = true
			onValueChange(it)
		},
		enabled = enabled,
		modifier = Modifier
			.fillMaxWidth()
			.focusRequester(focusRequester)
			.onFocusChanged {
				if (it.isFocused) wasFocused = true else if (wasFocused) showError = true
			},
	)
	when (error.takeIf { showError }) {
		NameError.Invalid -> ErrorText(stringResource(Res.string.add_entry_form_type_label_invalid_error))
		NameError.Duplicate -> ErrorText(stringResource(Res.string.error_multiple_sources_with_same_name))
		null -> {}
	}
}

@Composable
private fun ErrorText(text: String) {
	Text(text = text, style = MaterialTheme.typography.bodySmall, color = colorScheme.error)
}

@Composable
private fun UndoButton(description: String, enabled: Boolean, onClick: () -> Unit) {
	Box(
		modifier = Modifier
			.offset(x = 5.dp)
			.size(width = 28.dp, height = 44.dp)
			.clip(RoundedCornerShape(8.dp))
			.clickable(enabled = enabled, role = Role.Button, onClick = onClick),
		contentAlignment = Alignment.Center,
	) {
		Icon(
			painter = painterResource(Res.drawable.cancel_icon),
			contentDescription = description,
			tint = colorScheme.onSurfaceVariant,
			modifier = Modifier.size(18.dp),
		)
	}
}

/** Entries whose label has no line: they are shown, but they are not part of the plan until a line is added. */
@Composable
private fun WithoutLineRow(
	label: String,
	soFar: Amount,
	enabled: Boolean,
	onAddEntry: () -> Unit,
	onAdd: () -> Unit,
) {
	Row(
		modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		EntryCells(enabled = enabled, onAddEntry = onAddEntry) {
			NameText(label, modifier = Modifier.weight(NAME_WEIGHT).padding(horizontal = 12.dp, vertical = 4.dp))
			AmountCell(NO_AMOUNT)
			AmountCell(AppCtx.currency.writer(soFar))
		}
		Text(
			text = stringResource(Res.string.month_worksheet_no_line),
			style = MaterialTheme.typography.bodyMedium,
			color = colorScheme.onSurfaceVariant,
			modifier = Modifier.weight(MONTH_WEIGHT).padding(horizontal = 12.dp),
		)
		Box(
			modifier = Modifier.weight(DIFFERENCE_WEIGHT).padding(horizontal = 12.dp),
			contentAlignment = Alignment.CenterEnd,
		) {
			AddLineButton(enabled = enabled, onClick = onAdd)
		}
	}
}
