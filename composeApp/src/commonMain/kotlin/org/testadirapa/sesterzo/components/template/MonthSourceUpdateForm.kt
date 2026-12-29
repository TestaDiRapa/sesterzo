package org.testadirapa.sesterzo.components.template

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.testadirapa.sesterzo.AppCtx
import org.testadirapa.sesterzo.model.Amount
import org.testadirapa.sesterzo.model.DecryptedBudget
import org.testadirapa.sesterzo.model.DecryptedBudgetElement
import org.testadirapa.sesterzo.model.Entry
import org.testadirapa.sesterzo.styles.typography.amountTextStyleLarge
import org.testadirapa.sesterzo.viewmodel.BudgetViewModel
import sesterzo.composeapp.generated.resources.Res
import sesterzo.composeapp.generated.resources.budget_left_in_template
import sesterzo.composeapp.generated.resources.month_budget_update_only_in_month

private typealias MonthData = Triple<DecryptedBudget, DecryptedBudgetElement, Entry.EntryType>

enum class DisplayMode(val entryType: Entry.EntryType) {
	Expenses(Entry.EntryType.Expense),
	Savings(Entry.EntryType.Saving),
}

@Composable
fun MonthSourceUpdateForm(
	title: String,
	type: String,
	entriesColor: Color,
	budget: BudgetViewModel.BudgetWithTemplates,
	incomeSources: Map<String, Amount>,
	mode: DisplayMode,
	loadingState: Boolean,
	onSourceUpdate: (entity: MonthData, updatedAmounts: Map<String, Amount>, updatedCurrentBudget: Boolean) -> Unit,
	warningText: String? = null,
) {
	val [templateSources, budgetSources] = when(mode) {
		DisplayMode.Expenses -> budget.expensesTemplate.elements to budget.budget.fixedExpenses
		DisplayMode.Savings -> budget.savingsTemplate.elements to budget.budget.savings
	}
	val overriddenLabels = budgetSources.filter { [label, amount] -> templateSources[label] != amount }.keys
	SourceUpdateForm(
		title = title,
		type = type,
		entriesColor = entriesColor,
		savingsAmount = when(mode) {
			DisplayMode.Expenses -> (budget.savingsTemplate.elements + budget.budget.savings).values.sum()
			DisplayMode.Savings -> null
		},
		expensesAmount = when(mode) {
			DisplayMode.Savings -> (budget.expensesTemplate.elements + budget.budget.fixedExpenses).values.sum()
			DisplayMode.Expenses -> null
		},
		incomeAmount = (budget.incomeTemplate.elements + budget.budget.income + incomeSources).values.sum(),
		sources = templateSources + budgetSources,
		entity = when(mode) {
			DisplayMode.Expenses -> Triple(budget.budget, budget.expensesTemplate, mode.entryType)
			DisplayMode.Savings -> Triple(budget.budget, budget.savingsTemplate, mode.entryType)
		},
		loadingState = loadingState,
		onSourceUpdate = onSourceUpdate,
		warningText = warningText,
		footer = null,
		entriesHeader = { updatedSources ->
			val updatedAmounts = updatedSources.entries.associate { [label, amount] ->
				label.value.orNull to amount.value.orNull
			}
			val remainingValue = templateSources.filter { [label, amount] ->
				label !in updatedAmounts || updatedAmounts[label] == amount
			}.values.sum()
			Row(
				modifier = Modifier
					.background(colorScheme.surfaceVariant)
					.padding(16.dp)
					.height(32.dp)
					.fillMaxWidth(),
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.SpaceBetween,
			) {
				Text(
					text = stringResource(Res.string.budget_left_in_template),
					color = colorScheme.onSurface,
					style = MaterialTheme.typography.bodyLarge,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
					modifier = Modifier.weight(1f, fill = false),
				)
				Text(
					text = AppCtx.currency.writer(remainingValue),
					color = colorScheme.onSurface,
					style = amountTextStyleLarge()
				)
			}
		},
		entriesFilter = { label, amount, query ->
			query.isNotEmpty() || label in overriddenLabels || templateSources[label] != amount
		},
		onGenerateSubtitle = { label, value ->
			if (label in templateSources) {
				val difference = value - templateSources.getValue(label)
				if (difference >= 0) {
					"+ ${AppCtx.currency.writer(difference)}"
				} else {
					"- ${AppCtx.currency.writer(-1*difference)}"
				}
			} else {
				stringResource(Res.string.month_budget_update_only_in_month)
			}
		}
	)
}