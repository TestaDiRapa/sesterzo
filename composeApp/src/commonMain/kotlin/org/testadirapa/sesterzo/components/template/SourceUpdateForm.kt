package org.testadirapa.sesterzo.components.template

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.testadirapa.sesterzo.components.budget.BudgetDistribution
import org.testadirapa.sesterzo.components.input.AmountField
import org.testadirapa.sesterzo.components.input.FormButton
import org.testadirapa.sesterzo.components.input.Switch
import org.testadirapa.sesterzo.components.input.TextField
import org.testadirapa.sesterzo.components.ui.ModalTitle
import org.testadirapa.sesterzo.model.Amount
import org.testadirapa.sesterzo.models.FormValue
import org.testadirapa.sesterzo.models.Optional
import org.testadirapa.sesterzo.styles.typography.amountTextStyleMedium
import org.testadirapa.sesterzo.validators.NonNegativeValidator
import org.testadirapa.sesterzo.validators.defaultNameValidator
import sesterzo.composeapp.generated.resources.Res
import sesterzo.composeapp.generated.resources.add_entry_form_type_label_invalid_error
import sesterzo.composeapp.generated.resources.add_source_apply_to_month_subtitle
import sesterzo.composeapp.generated.resources.add_source_apply_to_month_title
import sesterzo.composeapp.generated.resources.add_source_edit
import sesterzo.composeapp.generated.resources.add_source_page_add_new_source
import sesterzo.composeapp.generated.resources.add_source_page_empty
import sesterzo.composeapp.generated.resources.add_source_page_remove
import sesterzo.composeapp.generated.resources.cancel_icon
import sesterzo.composeapp.generated.resources.update

@Composable
fun <T> SourceUpdateForm(
	title: String,
	type: String,
	entriesColor: Color,
	savingsAmount: Amount?,
	expensesAmount: Amount?,
	incomeAmount: Amount?,
	sources: Map<String, Amount>,
	entity: T,
	loadingState: Boolean,
	onSourceUpdate: (entity: T, updatedAmounts: Map<String, Amount>, updatedCurrentBudget: Boolean) -> Unit,
	showUpdateCurrentBudgetSwitch: Boolean = true,
	warningText: String? = null,
) {
	var currentSearch by remember(entity) { mutableStateOf(emptySearch()) }
	var updateCurrentBudget by remember { mutableStateOf(true) }
	var updatedSources: Map<FormValue<String>, FormValue<Amount>> by remember(entity) {
		mutableStateOf(
			sources.entries.associate { [k, v] ->
				FormValue(
					value = Optional.Present(k),
					validator = defaultNameValidator,
				) to FormValue(
					value = Optional.Present(v),
					validator = NonNegativeValidator
				)
			}
		)
	}
	Column(
		modifier = Modifier
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 16.dp, vertical = 8.dp)
	) {
		FormHeader(title = title, type = type)
		TextField(
			value = currentSearch,
			onValueChange = { currentSearch = if (it.isEmpty()) emptySearch() else currentSearch.update(it) },
			onClear = { currentSearch = emptySearch() },
			title = null,
			placeholder = stringResource(Res.string.add_source_page_add_new_source),
			errorMessage = stringResource(Res.string.add_entry_form_type_label_invalid_error),
			modifier = Modifier.fillMaxWidth().height(75.dp),
		)
		Card(
			modifier = Modifier
				.fillMaxWidth()
				.heightIn(max = 500.dp),
			border = BorderStroke(width = 1.dp, color = colorScheme.outline),
			colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
		) {
			Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
				val searchedLabel = currentSearch.value.orNull?.trim().orEmpty()
				val filteredSources = updatedSources.filter { [label, _] ->
					label.value.orNull.orEmpty().startsWith(prefix = searchedLabel, ignoreCase = true)
				}
				// The searched label is offered as a new row, unless a source with that name already exists.
				val newSource = currentSearch.update(searchedLabel).takeIf { candidate ->
					candidate.isValid && updatedSources.keys.none { it.value.orNull?.trim() == searchedLabel }
				}
				val visibleSources = if (newSource != null) {
					filteredSources + (newSource to FormValue(value = Optional.Absent, validator = NonNegativeValidator))
				} else {
					filteredSources
				}
				visibleSources.entries.forEachIndexed { index, [label, amount] ->
					val labelText = label.value.orNull.orEmpty()
					// Keyed by label so that the amount keeps the focus when a new row is added to the sources.
					key(labelText) {
						SourceRow(
							label = labelText,
							value = amount,
							onDelete = {
								updatedSources = updatedSources - label
								if (labelText.trim() == searchedLabel) {
									// Otherwise the deleted source would immediately be offered as a new row.
									currentSearch = emptySearch()
								}
							},
							color = entriesColor,
							onAmountChange = { newAmount ->
								updatedSources = updatedSources + (label to amount.update(newAmount))
							}
						)
						if (index != visibleSources.size - 1) {
							HorizontalDivider(color = colorScheme.outline)
						}
					}
				}
				if (visibleSources.isEmpty()) {
					Text(
						text = stringResource(
							if (currentSearch.displayError) {
								Res.string.add_entry_form_type_label_invalid_error
							} else {
								Res.string.add_source_page_empty
							}
						),
						color = colorScheme.onSurfaceVariant,
						style = MaterialTheme.typography.bodyMedium,
						modifier = Modifier.padding(16.dp),
					)
				}
			}
		}
		Spacer(modifier = Modifier.height(16.dp))
		HorizontalDivider(color = colorScheme.outline)
		Spacer(modifier = Modifier.height(16.dp))
		val total = updatedSources.mapNotNull { [_, value] -> value.takeIf { it.isValid } }.sumOf { it.validValue }
		BudgetDistribution(
			income = incomeAmount ?: total,
			expenses = expensesAmount ?: total,
			savings = savingsAmount ?: total,
		)
		HorizontalDivider(color = colorScheme.outline)
		if (showUpdateCurrentBudgetSwitch) {
			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(12.dp),
				modifier = Modifier
					.fillMaxWidth()
					.padding(horizontal = 4.dp, vertical = 4.dp)
					.toggleable(
						value = updateCurrentBudget,
						role = Role.Switch,
						interactionSource = remember { MutableInteractionSource() },
						indication = null,
						onValueChange = {
							updateCurrentBudget = !updateCurrentBudget
						},
					)
			) {
				Column(modifier = Modifier.weight(1f)) {
					Text(
						text = stringResource(Res.string.add_source_apply_to_month_title),
						color = colorScheme.onSurface,
						style = MaterialTheme.typography.bodyLarge
					)
					Spacer(Modifier.height(2.dp))
					Text(
						text = stringResource(Res.string.add_source_apply_to_month_subtitle),
						color = colorScheme.onSurfaceVariant,
						style = MaterialTheme.typography.bodyMedium
					)
				}
				Switch(
					checked = updateCurrentBudget,
					onCheckedChange = null,
					enabled = true,
				)
			}
		}
		warningText?.let {
			Row(
				modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
			) {
				Text(
					text = it,
					color = colorScheme.onSurface,
					style = MaterialTheme.typography.bodyLarge
				)
			}
		}
		FormButton(
			onClick = {
				onSourceUpdate(
					entity,
					updatedSources.entries.associate { [first, second] ->
						first.validValue to second.validValue
					},
					updateCurrentBudget
				)
			},
			text = "${stringResource(Res.string.update)} ${type.lowercase()}",
			enabled = updatedSources.isNotEmpty()
				&& updatedSources.all { [k, v] -> k.isValid && v.isValid }
				&& updatedSources.map { [k, _] -> k.validValue.trim() }.toSet().size == updatedSources.size,
			isLoading = loadingState,
			colors = ButtonColors(
				containerColor = colorScheme.primary,
				contentColor = colorScheme.onPrimary,
				disabledContainerColor = colorScheme.surfaceContainerHigh,
				disabledContentColor = colorScheme.onTertiary,
			)
		)
	}
}

private fun emptySearch(): FormValue<String> =
	FormValue(value = Optional.Absent, validator = defaultNameValidator)

@Composable
private fun SourceRow(
	color: Color,
	label: String,
	value: FormValue<Amount>,
	onDelete: () -> Unit,
	onAmountChange: (Amount) -> Unit,
) {
	val inputHeight = 48.dp
	Row(
		modifier = Modifier
			.padding(8.dp)
			.fillMaxWidth(),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(8.dp),
	) {
		Row(
			modifier = Modifier.weight(1f),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Box(
				modifier = Modifier
					.width(5.dp)
					.height(40.dp)
					.background(color, RoundedCornerShape(5.dp))
			)
			Spacer(Modifier.width(8.dp))
			Text(
				text = label,
				color = colorScheme.onSurface,
				style = MaterialTheme.typography.bodyLarge,
				fontWeight = FontWeight.SemiBold,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
				modifier = Modifier.weight(1f, fill = false),
			)
			Spacer(Modifier.width(8.dp))
		}
		AmountField(
			value = value,
			onValueChange = { newValue ->
				onAmountChange(newValue)
			},
			hasPlaceholder = true,
			textStyle = amountTextStyleMedium(),
			backgroundColor = colorScheme.surfaceVariant,
			modifier = Modifier
				.width(130.dp)
				.height(inputHeight)
		)
		CancelButton(onClick = onDelete)
	}
}

@Composable
private fun CancelButton(
	onClick: () -> Unit,
) {
	Box(
		Modifier
			.size(24.dp)
			.clip(CircleShape)
			.clickable(role = Role.Button, onClick = onClick)
			.background(colorScheme.onError.copy(alpha = 0.30f), CircleShape),
		contentAlignment = Alignment.Center,
	) {
		Icon(
			modifier = Modifier.size(24.dp),
			painter = painterResource(Res.drawable.cancel_icon),
			contentDescription = stringResource(Res.string.add_source_page_remove),
			tint = colorScheme.error,
		)
	}
}

@Composable
private fun FormHeader(
	title: String,
	type: String,
) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.padding(top = 10.dp, bottom = 14.dp),
		verticalAlignment = Alignment.Bottom,
	) {
		ModalTitle(
			subtitle = stringResource(Res.string.add_source_edit),
			subtitleSpec = type,
			title = title,
			modifier = Modifier.weight(1f),
		)
	}
}