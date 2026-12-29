package org.testadirapa.sesterzo.components.mobile.budget

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.testadirapa.sesterzo.AppCtx
import org.testadirapa.sesterzo.components.budget.BudgetSummaryCard
import org.testadirapa.sesterzo.components.budget.BudgetSummaryStatsCard
import org.testadirapa.sesterzo.components.entries.AddEntryForm
import org.testadirapa.sesterzo.components.template.SourceUpdateForm
import org.testadirapa.sesterzo.model.Amount
import org.testadirapa.sesterzo.model.DecryptedBudget
import org.testadirapa.sesterzo.model.DecryptedEntry
import org.testadirapa.sesterzo.model.Entry
import org.testadirapa.sesterzo.model.Space
import org.testadirapa.sesterzo.styles.colors.LocalFinanceColors
import org.testadirapa.sesterzo.utils.BudgetReference
import org.testadirapa.sesterzo.utils.daysToEndOfValidity
import org.testadirapa.sesterzo.utils.toReference
import org.testadirapa.sesterzo.viewmodel.BudgetViewModel
import sesterzo.composeapp.generated.resources.Res
import sesterzo.composeapp.generated.resources.main_page_mode_expenses
import sesterzo.composeapp.generated.resources.main_page_mode_savings
import sesterzo.composeapp.generated.resources.main_page_template_form_subtitle
import sesterzo.composeapp.generated.resources.main_page_template_form_warning
import sesterzo.composeapp.generated.resources.template_page_expenses
import sesterzo.composeapp.generated.resources.template_page_savings

private enum class DisplayMode(val entryType: Entry.EntryType) {
	Expenses(Entry.EntryType.Expense),
	Savings(Entry.EntryType.Saving),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetComponent(
	space: Space,
	budget: BudgetViewModel.BudgetWithTemplates,
	scaffoldPadding: PaddingValues,
	entries: List<DecryptedEntry>,
	loadingState: Boolean,
	budgetLoadingState: Boolean,
	onCreateEntry: (budgetReference: BudgetReference, day: LocalDate, type: Entry.EntryType, label: String, amount: Amount, description: String?) -> Unit,
	onBudgetUpdate: (budget: DecryptedBudget, newAmounts: Map<String, Amount>, type: Entry.EntryType) -> Unit,
) {
	var showTemplateUpdateFormSheet by remember { mutableStateOf(false) }
	var addEntryFormInfo by remember { mutableStateOf<Pair<String, Entry.EntryType>?>(null) }
	val entryFormSheetState = rememberBottomSheetState(
		initialValue = SheetValue.Hidden,
		enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
	)
	val templateFormSheetState = rememberBottomSheetState(
		initialValue = SheetValue.Hidden,
		enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
	)
	var displayMode by remember { mutableStateOf(DisplayMode.Expenses) }
	Column(
		modifier = Modifier.padding(scaffoldPadding).verticalScroll(rememberScrollState()),
	) {
		Spacer(modifier = Modifier.height(16.dp))
		val budgetReference = budget.budget.toReference()
		val incomeSources = entries
			.filter { (val deleted, val type) -> !deleted && type == Entry.EntryType.Income }
			.groupBy { it.label }
			.mapValues { [_, v] -> v.sumOf { it.amount } }
		BudgetSummaryStatsCard(
			month = budgetReference.month,
			daysLeft = budgetReference.daysToEndOfValidity(),
			incomeTotal = incomeSources.values.sum(),
			spentTotal = entries.filter { (val deleted, val type) -> !deleted && type == Entry.EntryType.Expense }.sumOf { it.amount },
			savedTotal = entries.filter { (val deleted, val type) -> !deleted && type == Entry.EntryType.Saving }.sumOf { it.amount },
			incomeSources = incomeSources
		)
		Spacer(modifier = Modifier.height(16.dp))
		ModeSelector(
			mode = displayMode,
			entries = entries,
			onModeSelected = { mode ->
				displayMode = mode
			}
		)
		Spacer(modifier = Modifier.height(16.dp))
		BudgetSummaryCard(
			title = when(displayMode) {
				DisplayMode.Expenses -> stringResource(Res.string.main_page_mode_expenses)
				DisplayMode.Savings -> stringResource(Res.string.main_page_mode_savings)
			},
			scheduled = when(displayMode) {
				DisplayMode.Expenses -> budget.expensesTemplate.elements + budget.budget.fixedExpenses
				DisplayMode.Savings -> budget.savingsTemplate.elements + budget.budget.savings
			},
			entries = entries.filter { (val deleted, val type) -> !deleted && type == displayMode.entryType },
			overLimitTextColor = when(displayMode) {
				DisplayMode.Expenses -> LocalFinanceColors.current.spent
				DisplayMode.Savings -> LocalFinanceColors.current.saved
			},
			onRowClick = { label ->
				addEntryFormInfo = label to displayMode.entryType
			},
			onEdit = {
				showTemplateUpdateFormSheet = true
			}
		)
	}
	if (addEntryFormInfo != null) {
		ModalBottomSheet(
			onDismissRequest = { addEntryFormInfo = null },
			sheetState = entryFormSheetState,
			containerColor = colorScheme.surface,
		) {
			AddEntryForm(
				space = space,
				currentBudgetReference = budget.budget.toReference(),
				onCreate = { budgetReference, day, type, label, amount, description ->
					onCreateEntry(budgetReference, day, type, label, amount, description)
					addEntryFormInfo = null
				},
				loadingState = loadingState,
				entryType = addEntryFormInfo?.second ?: Entry.EntryType.Expense,
				label = addEntryFormInfo?.first,
			)
		}
	}

	if (showTemplateUpdateFormSheet) {
		ModalBottomSheet(
			onDismissRequest = { showTemplateUpdateFormSheet = false },
			sheetState = templateFormSheetState,
			containerColor = colorScheme.surface,
		) {
			SourceUpdateForm(
				title = when(displayMode) {
					DisplayMode.Expenses -> stringResource(Res.string.template_page_expenses)
					DisplayMode.Savings -> stringResource(Res.string.template_page_savings)
				},
				entriesColor = when (displayMode) {
					DisplayMode.Expenses -> LocalFinanceColors.current.spent
					DisplayMode.Savings -> LocalFinanceColors.current.saved
				},
				incomeAmount = (budget.incomeTemplate.elements + budget.budget.income).values.sum(),
				savingsAmount = when(displayMode) {
					DisplayMode.Expenses -> (budget.savingsTemplate.elements + budget.budget.savings).values.sum()
					DisplayMode.Savings -> null
				},
				expensesAmount = when(displayMode) {
					DisplayMode.Savings -> (budget.expensesTemplate.elements + budget.budget.fixedExpenses).values.sum()
					DisplayMode.Expenses -> null
				},
				type = stringResource(Res.string.main_page_template_form_subtitle),
				sources = when(displayMode) {
					DisplayMode.Expenses -> budget.expensesTemplate.elements + budget.budget.fixedExpenses
					DisplayMode.Savings -> budget.savingsTemplate.elements + budget.budget.savings
				},
				entity = when(displayMode) {
					DisplayMode.Expenses -> Triple(budget.budget, budget.expensesTemplate, displayMode.entryType)
					DisplayMode.Savings -> Triple(budget.budget, budget.savingsTemplate, displayMode.entryType)
				},
				loadingState = budgetLoadingState,
				onSourceUpdate = { [budget, template, type], updatedAmounts, _ ->
					val amounts = updatedAmounts.filter { [k, v] ->
						template.elements[k] != v
					}
					onBudgetUpdate(budget, amounts, type)
					showTemplateUpdateFormSheet = false
				},
				showUpdateCurrentBudgetSwitch = false,
				warningText = stringResource(Res.string.main_page_template_form_warning)
			)
		}
	}

}

@Composable
private fun ModeSelector(
	mode: DisplayMode,
	entries: List<DecryptedEntry>,
	onModeSelected: (DisplayMode) -> Unit,
) {
	Card(
		border = BorderStroke(width = 1.dp, color = colorScheme.outline),
		colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
	) {
		Row(
			modifier = Modifier.fillMaxWidth().padding(6.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(8.dp)
		) {
			ModeSelectorCard(
				text = stringResource(Res.string.main_page_mode_expenses),
				amount = entries.filter { (val deleted, val type) -> !deleted && type == Entry.EntryType.Expense }.sumOf { it.amount },
				isSelected = mode == DisplayMode.Expenses,
				modifier = Modifier
					.weight(1f)
					.clickable(onClick = { onModeSelected(DisplayMode.Expenses) }),
			)
			ModeSelectorCard(
				text = stringResource(Res.string.main_page_mode_savings),
				amount = entries.filter { (val deleted, val type) -> !deleted && type == Entry.EntryType.Saving }.sumOf { it.amount },
				isSelected = mode == DisplayMode.Savings,
				modifier = Modifier
					.weight(1f)
					.clickable(onClick = { onModeSelected(DisplayMode.Savings) }),
			)
		}
	}
}

@Composable
private fun ModeSelectorCard(
	text: String,
	amount: Amount,
	isSelected: Boolean,
	modifier: Modifier,
) {
	Card(
		border = BorderStroke(
			width = if (isSelected) 1.dp else 0.dp,
			color = if (isSelected) colorScheme.outline else colorScheme.surface
		),
		colors = CardDefaults.cardColors(
			containerColor = if (isSelected) colorScheme.surfaceVariant else colorScheme.surface
		),
		modifier = modifier
	) {
		Row(
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.SpaceBetween,
			modifier = Modifier
				.fillMaxWidth()
				.padding(vertical = 12.dp, horizontal = 12.dp)
		) {
			Text(
				text = text,
				style = MaterialTheme.typography.labelLarge,
				fontWeight = FontWeight.Bold,
				color = if (isSelected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
				modifier = Modifier.weight(1f)
			)
			Text(
				text = AppCtx.currency.writer(amount),
				style = MaterialTheme.typography.labelMedium,
				color = colorScheme.onSurfaceVariant,
				textAlign = TextAlign.End,
				modifier = Modifier.weight(1f)
			)
		}
	}
}