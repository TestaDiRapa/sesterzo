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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.testadirapa.sesterzo.AppCtx
import org.testadirapa.sesterzo.components.input.AmountField
import org.testadirapa.sesterzo.components.input.FormButton
import org.testadirapa.sesterzo.components.input.Switch
import org.testadirapa.sesterzo.components.input.TextField
import org.testadirapa.sesterzo.components.ui.ModalTitle
import org.testadirapa.sesterzo.model.Amount
import org.testadirapa.sesterzo.models.FormValue
import org.testadirapa.sesterzo.models.Optional
import org.testadirapa.sesterzo.styles.typography.amountTextStyleLarge
import org.testadirapa.sesterzo.styles.typography.amountTextStyleMedium
import org.testadirapa.sesterzo.validators.NonNegativeValidator
import org.testadirapa.sesterzo.validators.defaultNameValidator
import sesterzo.composeapp.generated.resources.Res
import sesterzo.composeapp.generated.resources.add_entry_form_type_label_invalid_error
import sesterzo.composeapp.generated.resources.add_source_apply_to_month_subtitle
import sesterzo.composeapp.generated.resources.add_source_apply_to_month_title
import sesterzo.composeapp.generated.resources.add_source_edit
import sesterzo.composeapp.generated.resources.add_source_page_add_new_source
import sesterzo.composeapp.generated.resources.cancel_icon
import sesterzo.composeapp.generated.resources.update
import kotlin.collections.forEachIndexed

@Composable
fun <T> SourceUpdateForm(
	title: String,
	type: String,
	entriesColor: Color,
	sources: Map<String, Amount>,
	entity: T,
	loadingState: Boolean,
	onSourceUpdate: (entity: T, updatedAmounts: Map<String, Amount>, updatedCurrentBudget: Boolean) -> Unit,
	showUpdateCurrentBudgetSwitch: Boolean = true,
	warningText: String? = null,
) {
	var currentSearch by remember {
		mutableStateOf(FormValue(value = Optional.Absent, validator = defaultNameValidator))
	}
	var updateCurrentBudget by remember { mutableStateOf(true) }
	var updatedSources by remember(entity) {
		mutableStateOf(
			sources.entries.associateTo(LinkedHashMap()) { [k, v] ->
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
		FormHeader(
			title = title,
			type = type,
			total = updatedSources.mapNotNull { [_, value] -> value.takeIf { it.isValid } }.sumOf { it.validValue }
		)
		TextField(
			value = currentSearch,
			onValueChange = { currentSearch = currentSearch.update(it) },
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
				val currentLabel = currentSearch.value.orNull
				val filteredSources = updatedSources.filter { [label, _] ->
					currentLabel.isNullOrEmpty() ||
						(label.value.orNull?.startsWith(prefix = currentLabel, ignoreCase = true) ?: false)
				}
				when {
					filteredSources.isNotEmpty() -> {
						filteredSources.entries.forEachIndexed { index, [label, amount] ->
							SourceRow(
								label = label.validValue,
								value = amount,
								onDelete = {
									updatedSources -= label
								},
								color = entriesColor,
								onAmountChange = { newAmount ->
									updatedSources += (label to amount.update(newAmount))
								}
							)
							if (index != (filteredSources.size - 1)) {
								HorizontalDivider(color = colorScheme.outline)
							}
						}
					}
					currentSearch.isValid -> {
						val amount = updatedSources[currentSearch] ?: FormValue()
						SourceRow(
							label = currentSearch.validValue,
							value = amount,
							onDelete = {
								updatedSources -= currentSearch
							},
							color = entriesColor,
							onAmountChange = { newAmount ->
								updatedSources = (updatedSources + (currentSearch to amount.update(newAmount))) as LinkedHashMap<FormValue<String>, FormValue<Amount>>
							}
						)
					}
					else -> {
						// Error message with Res.string.add_entry_form_type_label_invalid_error
					}
				}
			}
		}
		Spacer(modifier = Modifier.height(8.dp))
		Spacer(modifier = Modifier.heightIn(8.dp, 48.dp))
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
		horizontalArrangement = Arrangement.SpaceBetween,
	) {
		Row(
			verticalAlignment = Alignment.CenterVertically,
		) {
			Box(
				modifier = Modifier
					.size(12.dp)
					.background(color, CircleShape)
			)
			Spacer(Modifier.width(8.dp))
			Text(
				text = label,
				color = colorScheme.onSurface,
				style = MaterialTheme.typography.bodyLarge,
				fontWeight = FontWeight.SemiBold,
			)
			CancelButton(onClick = onDelete)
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
			.clickable(onClick = onClick)
			.background(colorScheme.onError.copy(alpha = 0.30f), CircleShape),
		contentAlignment = Alignment.Center,
	) {
		Icon(
			modifier = Modifier.size(16.dp),
			painter = painterResource(Res.drawable.cancel_icon),
			contentDescription = null,
			tint = colorScheme.error,
		)
	}
}

@Composable
private fun FormHeader(
	title: String,
	type: String,
	total: Amount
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
		Text(
			text = AppCtx.currency.writer(total),
			color = colorScheme.onSurface,
			style = amountTextStyleLarge()
		)
	}
}