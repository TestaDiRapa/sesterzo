package org.testadirapa.sesterzo.viewmodel.components

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.testadirapa.sesterzo.model.Amount
import org.testadirapa.sesterzo.models.AddedLine
import org.testadirapa.sesterzo.models.TableDraft
import org.testadirapa.sesterzo.models.WorksheetSource
import org.testadirapa.sesterzo.models.hasChanges
import org.testadirapa.sesterzo.viewmodel.BudgetViewModel

val BudgetViewModel.BudgetWithTemplates.expensesSource: WorksheetSource
	get() = WorksheetSource(template = expensesTemplate.elements, month = budget.fixedExpenses)

val BudgetViewModel.BudgetWithTemplates.savingsSource: WorksheetSource
	get() = WorksheetSource(template = savingsTemplate.elements, month = budget.savings)

/**
 * The unsaved changes to one month. They live here and not in the screen because the screen is disposed when the
 * window becomes narrow enough for the mobile layout.
 */
class MonthWorksheetViewModel : ViewModel() {
	private val _state = MutableStateFlow(State())
	val state: StateFlow<State> = _state

	private var lastLineId = 0

	/** Drops the changes and the filters. */
	fun reset() = _state.update { State(isSaving = it.isSaving) }

	fun discard() = _state.update { it.copy(expenses = TableDraft(), savings = TableDraft()) }

	fun setQuery(query: String) = _state.update { it.copy(query = query) }

	fun setOnlyDifferent(onlyDifferent: Boolean) = _state.update { it.copy(onlyDifferent = onlyDifferent) }

	fun updateExpenses(change: (TableDraft) -> TableDraft) = _state.update { it.copy(expenses = change(it.expenses)) }

	fun updateSavings(change: (TableDraft) -> TableDraft) = _state.update { it.copy(savings = change(it.savings)) }

	fun newLine(label: String = "", amount: Amount = 0): AddedLine =
		AddedLine(id = ++lastLineId, label = label, amount = amount)

	fun startSaving() = _state.update { it.copy(isSaving = true) }

	/** If the budget was not saved, the changes stay. */
	fun onSaved(success: Boolean) {
		_state.update { it.copy(isSaving = false) }
		if (success) discard()
	}

	data class State(
		val isSaving: Boolean = false,
		val expenses: TableDraft = TableDraft(),
		val savings: TableDraft = TableDraft(),
		val query: String = "",
		val onlyDifferent: Boolean = false,
	) {
		fun hasChanges(budget: BudgetViewModel.BudgetWithTemplates): Boolean =
			expenses.hasChanges(budget.expensesSource) || savings.hasChanges(budget.savingsSource)
	}
}
