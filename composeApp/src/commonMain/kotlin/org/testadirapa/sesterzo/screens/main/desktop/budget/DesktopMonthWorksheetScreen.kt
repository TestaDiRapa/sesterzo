package org.testadirapa.sesterzo.screens.main.desktop.budget

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.testadirapa.sesterzo.components.desktop.budget.WorksheetBalance
import org.testadirapa.sesterzo.components.desktop.budget.WorksheetTable
import org.testadirapa.sesterzo.components.input.Switch
import org.testadirapa.sesterzo.components.input.TextField
import org.testadirapa.sesterzo.model.Amount
import org.testadirapa.sesterzo.model.DecryptedBudget
import org.testadirapa.sesterzo.model.DecryptedEntry
import org.testadirapa.sesterzo.model.Entry
import org.testadirapa.sesterzo.models.FormValue
import org.testadirapa.sesterzo.models.MonthBalance
import org.testadirapa.sesterzo.models.Optional
import org.testadirapa.sesterzo.models.amountsToSave
import org.testadirapa.sesterzo.models.matching
import org.testadirapa.sesterzo.models.soFarByLabel
import org.testadirapa.sesterzo.models.soFarWithoutLine
import org.testadirapa.sesterzo.models.total
import org.testadirapa.sesterzo.models.visible
import org.testadirapa.sesterzo.models.worksheetLines
import org.testadirapa.sesterzo.utils.LeaveHandler
import org.testadirapa.sesterzo.utils.monthName
import org.testadirapa.sesterzo.utils.toReference
import org.testadirapa.sesterzo.viewmodel.BudgetViewModel
import org.testadirapa.sesterzo.viewmodel.components.MonthWorksheetViewModel
import org.testadirapa.sesterzo.viewmodel.components.expensesSource
import org.testadirapa.sesterzo.viewmodel.components.savingsSource
import sesterzo.composeapp.generated.resources.Res
import sesterzo.composeapp.generated.resources.month_worksheet_column_saved
import sesterzo.composeapp.generated.resources.month_worksheet_column_spent
import sesterzo.composeapp.generated.resources.month_worksheet_find
import sesterzo.composeapp.generated.resources.month_worksheet_only_different
import sesterzo.composeapp.generated.resources.month_worksheet_subtitle
import sesterzo.composeapp.generated.resources.template_page_expenses
import sesterzo.composeapp.generated.resources.template_page_savings

private val MIN_TABLE_WIDTH = 560.dp
private val MIN_BALANCE_WIDTH = 300.dp
private val COLUMN_GAP = 24.dp

/** The body of the budget page: shows and edits the expenses and savings of a month. The template does not change. */
@Composable
fun DesktopMonthWorksheetScreen(
	budget: BudgetViewModel.BudgetWithTemplates,
	entries: List<DecryptedEntry>,
	viewModel: MonthWorksheetViewModel,
	hasUnsavedChanges: Boolean,
	onSave: (budget: DecryptedBudget, fixedExpenses: Map<String, Amount>, savings: Map<String, Amount>, onResult: (Boolean) -> Unit) -> Unit,
	onAddEntry: (Entry.EntryType, label: String) -> Unit,
	onBack: () -> Unit,
) {
	val state by viewModel.state.collectAsState()

	val expensesSource = budget.expensesSource
	val savingsSource = budget.savingsSource
	val spent = remember(entries) { soFarByLabel(entries, Entry.EntryType.Expense) }
	val saved = remember(entries) { soFarByLabel(entries, Entry.EntryType.Saving) }
	val received = remember(entries) { soFarByLabel(entries, Entry.EntryType.Income) }
	val expenses = remember(expensesSource, state.expenses, spent) {
		worksheetLines(expensesSource, state.expenses, spent)
	}
	val savings = remember(savingsSource, state.savings, saved) {
		worksheetLines(savingsSource, state.savings, saved)
	}
	// The income of the month also counts the entries that are not in the template or in the budget
	val income = (budget.incomeTemplate.elements + budget.budget.income + received).values.sum()
	val month = monthName(budget.budget.toReference().month, abbreviated = false)

	LeaveHandler(hasUnsavedChanges = hasUnsavedChanges, onBack = onBack)

	val balance = @Composable { isWide: Boolean, modifier: Modifier ->
		WorksheetBalance(
			monthLabel = month,
			balance = MonthBalance(income, expenses.total(), savings.total()),
			template = MonthBalance(
				income = budget.incomeTemplate.elements.values.sum(),
				expenses = expensesSource.template.values.sum(),
				savings = savingsSource.template.values.sum(),
			),
			saved = MonthBalance(
				income = income,
				expenses = expensesSource.amounts.values.sum(),
				savings = savingsSource.amounts.values.sum(),
			),
			canUpdate = hasUnsavedChanges && (expenses + savings).all { it.isValid },
			canDiscard = hasUnsavedChanges,
			isSaving = state.isSaving,
			isWide = isWide,
			onUpdate = {
				viewModel.startSaving()
				onSave(budget.budget, expenses.amountsToSave(), savings.amountsToSave(), viewModel::onSaved)
			},
			onDiscard = viewModel::discard,
			modifier = modifier,
		)
	}
	val tables = @Composable {
		SearchRow(
			query = state.query,
			onlyDifferent = state.onlyDifferent,
			differentCount = (expenses + savings).count { it.differs },
			onQueryChange = viewModel::setQuery,
			onOnlyDifferentChange = viewModel::setOnlyDifferent,
		)
		WorksheetTable(
			title = stringResource(Res.string.template_page_expenses),
			soFarLabel = stringResource(Res.string.month_worksheet_column_spent),
			monthLabel = month,
			total = expenses.total(),
			lines = expenses.visible(state.query, state.onlyDifferent),
			withoutLine = soFarWithoutLine(spent, expenses).matching(state.query),
			enabled = !state.isSaving,
			onNewLine = viewModel::newLine,
			onAddEntry = { onAddEntry(Entry.EntryType.Expense, it) },
			onChange = viewModel::updateExpenses,
		)
		Spacer(modifier = Modifier.height(16.dp))
		WorksheetTable(
			title = stringResource(Res.string.template_page_savings),
			soFarLabel = stringResource(Res.string.month_worksheet_column_saved),
			monthLabel = month,
			total = savings.total(),
			lines = savings.visible(state.query, state.onlyDifferent),
			withoutLine = soFarWithoutLine(saved, savings).matching(state.query),
			enabled = !state.isSaving,
			onNewLine = viewModel::newLine,
			onAddEntry = { onAddEntry(Entry.EntryType.Saving, it) },
			onChange = viewModel::updateSavings,
		)
		Spacer(modifier = Modifier.height(24.dp))
	}

	Column(
		modifier = Modifier
			.widthIn(max = 1200.dp)
			.fillMaxSize()
			.padding(start = 16.dp, end = 16.dp, top = 16.dp),
	) {
		Text(
			text = stringResource(Res.string.month_worksheet_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = colorScheme.onSurfaceVariant,
		)
		Spacer(modifier = Modifier.height(12.dp))
		BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
			val spare = maxWidth - MIN_TABLE_WIDTH - COLUMN_GAP - MIN_BALANCE_WIDTH
			if (spare >= 0.dp) {
				Row(horizontalArrangement = Arrangement.spacedBy(COLUMN_GAP)) {
					Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) { tables() }
					balance(false, Modifier.width(MIN_BALANCE_WIDTH + spare / 3).padding(bottom = 24.dp))
				}
			} else {
				// Too narrow for two columns: the balance stays above the tables, which scroll below it
				Column {
					balance(true, Modifier.fillMaxWidth())
					Spacer(modifier = Modifier.height(16.dp))
					Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) { tables() }
				}
			}
		}
	}
}

@Composable
private fun SearchRow(
	query: String,
	onlyDifferent: Boolean,
	differentCount: Int,
	onQueryChange: (String) -> Unit,
	onOnlyDifferentChange: (Boolean) -> Unit,
) {
	Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
		// The text field keeps some space for an error below it, which here is the gap before the table
		Box(modifier = Modifier.weight(1f)) {
			TextField(
				value = FormValue(value = Optional.Present(query)),
				onValueChange = onQueryChange,
				onClear = { onQueryChange("") },
				placeholder = stringResource(Res.string.month_worksheet_find),
				errorMessage = "",
			)
		}
		Row(
			modifier = Modifier
				.height(56.dp)
				.toggleable(
					value = onlyDifferent,
					role = Role.Switch,
					interactionSource = remember { MutableInteractionSource() },
					indication = null,
					onValueChange = onOnlyDifferentChange,
				),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(12.dp),
		) {
			Switch(checked = onlyDifferent, onCheckedChange = null)
			Text(
				text = stringResource(Res.string.month_worksheet_only_different, differentCount.toString()),
				style = MaterialTheme.typography.bodyLarge,
				color = colorScheme.onSurface,
			)
		}
	}
}
