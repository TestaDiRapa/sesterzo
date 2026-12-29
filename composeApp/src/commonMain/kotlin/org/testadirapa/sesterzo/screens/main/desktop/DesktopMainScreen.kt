package org.testadirapa.sesterzo.screens.main.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import org.testadirapa.sesterzo.components.desktop.DesktopNavBar
import org.testadirapa.sesterzo.components.desktop.budget.DiscardChangesDialog
import org.testadirapa.sesterzo.components.scaffold.DesktopScaffold
import org.testadirapa.sesterzo.model.Amount
import org.testadirapa.sesterzo.model.Base64String
import org.testadirapa.sesterzo.model.BudgetElement
import org.testadirapa.sesterzo.model.DecryptedBudget
import org.testadirapa.sesterzo.model.DecryptedBudgetElement
import org.testadirapa.sesterzo.model.Space
import org.testadirapa.sesterzo.screens.main.desktop.budget.DesktopBudgetEntryScreen
import org.testadirapa.sesterzo.screens.main.desktop.settings.DesktopSettingsScreen
import org.testadirapa.sesterzo.screens.main.desktop.template.DesktopTemplateScreen
import org.testadirapa.sesterzo.screens.main.mobile.Page
import org.testadirapa.sesterzo.utils.BudgetReference
import org.testadirapa.sesterzo.viewmodel.BudgetViewModel
import org.testadirapa.sesterzo.viewmodel.components.MonthWorksheetViewModel

@Composable
fun DesktopMainScreen(
	space: Space,
	initialPage: Page,
	spaceThumbnail: Base64String?,
	budgetView: BudgetViewModel.BudgetView?,
	onPreviousBudget: () -> Unit,
	onNextBudget: () -> Unit,
	onMonthSelect: (BudgetReference) -> Unit,
	onCreateBudget: (BudgetReference) -> Unit,
	onMonthBudgetUpdate: (budget: DecryptedBudget, fixedExpenses: Map<String, Amount>, savings: Map<String, Amount>, onResult: (Boolean) -> Unit) -> Unit,
	onUpdateBudgetsTemplate: (type: BudgetElement.BudgetElementType, budgetElement: DecryptedBudgetElement, updateCurrent: Boolean) -> Unit,
	onSpaceUpdate: (space: Space, thumbnail: Base64String?) -> Unit,
	onError: (e: Throwable) -> Unit,
	onCreateSpace: (currentSpace: Space) -> Unit,
	onSwitchSpace: (Space, Base64String?) -> Unit,
) {

	var currentPage by remember { mutableStateOf(initialPage) }
	val worksheet = budgetView?.currentBudget?.let { current ->
		viewModel(key = "${space.id}-${current.budget.id}-worksheet") { MonthWorksheetViewModel() }
	}
	val worksheetState = worksheet?.state?.collectAsState()?.value
	val hasUnsavedChanges = worksheetState != null && worksheetState.hasChanges(budgetView.currentBudget)
	// What to do once the user confirms that the changes to the month can be lost
	var pendingLeave by remember { mutableStateOf<(() -> Unit)?>(null) }
	val leaveWorksheet = { action: () -> Unit ->
		val leave = {
			worksheet?.reset()
			action()
		}
		if (hasUnsavedChanges) pendingLeave = leave else leave()
	}

	DesktopScaffold(
		navBar = {
			DesktopNavBar(
				space = space,
				spaceThumbnail = spaceThumbnail,
				currentPage = currentPage,
				onCreateSpace = { leaveWorksheet { onCreateSpace(it) } },
				onSwitchSpace = { newSpace, thumbnail -> leaveWorksheet { onSwitchSpace(newSpace, thumbnail) } },
				onPageChange = { if (it != currentPage) leaveWorksheet { currentPage = it } },
				onError = onError,
			)
		},
		mainContent = {
			budgetView?.let { (val currentBudget, val previousBudget, val nextBudget) ->
				when (currentPage) {
					Page.Budget, Page.Entries -> if (worksheet != null) {
						DesktopBudgetEntryScreen(
							space = space,
							page = currentPage,
							budget = currentBudget,
							onPreviousBudget = previousBudget?.let { { leaveWorksheet(onPreviousBudget) } },
							onNextBudget = nextBudget?.let { { leaveWorksheet(onNextBudget) } },
							onMonthSelect = { leaveWorksheet { onMonthSelect(it) } },
							onCreateBudget = { leaveWorksheet { onCreateBudget(it) } },
							worksheet = worksheet,
							hasUnsavedChanges = hasUnsavedChanges,
							onMonthBudgetUpdate = onMonthBudgetUpdate,
							onBack = { leaveWorksheet {} },
							onError = onError,
						)
					}
					Page.Template -> {
						DesktopTemplateScreen(
							space = space,
							onUpdateBudgetsTemplate = onUpdateBudgetsTemplate,
							onError = onError,
						)
					}
					Page.Settings -> {
						DesktopSettingsScreen(
							space = space,
							spaceThumbnail = spaceThumbnail,
							onError = onError,
							onSpaceUpdate = onSpaceUpdate,
						)
					}
				}
			}
		}
	)

	pendingLeave?.also { leave ->
		DiscardChangesDialog(
			onKeepEditing = { pendingLeave = null },
			onDiscard = {
				pendingLeave = null
				leave()
			},
		)
	}
}
