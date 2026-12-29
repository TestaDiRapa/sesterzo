package org.testadirapa.sesterzo.components.template

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.testadirapa.sesterzo.components.input.Switch
import org.testadirapa.sesterzo.model.Amount
import org.testadirapa.sesterzo.model.BudgetElement
import org.testadirapa.sesterzo.model.DecryptedBudgetElement
import org.testadirapa.sesterzo.viewmodel.components.TemplateScreenViewModel
import sesterzo.composeapp.generated.resources.Res
import sesterzo.composeapp.generated.resources.add_source_apply_to_month_subtitle
import sesterzo.composeapp.generated.resources.add_source_apply_to_month_title

@Composable
fun TemplateSourceUpdateForm(
	title: String,
	type: String,
	entriesColor: Color,
	templates: TemplateScreenViewModel.Templates?,
	entity: DecryptedBudgetElement,
	loadingState: Boolean,
	onSourceUpdate: (entity: DecryptedBudgetElement, updatedAmounts: Map<String, Amount>, updatedCurrentBudget: Boolean) -> Unit,
	warningText: String? = null,
) {
	SourceUpdateForm(
		title = title,
		type = type,
		entriesColor = entriesColor,
		savingsAmount = templates?.savingsTemplate?.elements?.values?.sum()
			.takeIf { entity.type != BudgetElement.BudgetElementType.Savings },
		expensesAmount = templates?.expensesTemplate?.elements?.values?.sum()
			.takeIf { entity.type != BudgetElement.BudgetElementType.FixedExpenses },
		incomeAmount = templates?.incomesTemplate?.elements?.values?.sum()
			.takeIf { entity.type != BudgetElement.BudgetElementType.Income },
		sources = entity.elements,
		entity = entity,
		loadingState = loadingState,
		onSourceUpdate = onSourceUpdate,
		warningText = warningText,
		entriesHeader = null,
		entriesFilter = { _, _, _ -> true },
		onGenerateSubtitle = null,
		footer = { updateCurrentBudget, toggle ->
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
						onValueChange = toggle,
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
	)
}