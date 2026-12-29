package org.testadirapa.sesterzo.components.budget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.datetime.Month
import org.jetbrains.compose.resources.stringResource
import org.testadirapa.sesterzo.AppCtx
import org.testadirapa.sesterzo.model.Amount
import org.testadirapa.sesterzo.models.MonthBalance
import org.testadirapa.sesterzo.styles.typography.amountTextStyleLarge
import org.testadirapa.sesterzo.utils.monthName
import sesterzo.composeapp.generated.resources.Res
import sesterzo.composeapp.generated.resources.add_entry_form_type_income
import sesterzo.composeapp.generated.resources.budget_summary_stats_card_days_left

@Composable
fun BudgetStats(
	month: Month,
	daysLeft: Int,
	actual: MonthBalance,
	expected: MonthBalance,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier,
	) {
		Row(
			modifier = Modifier.fillMaxWidth(),
			horizontalArrangement = Arrangement.SpaceBetween,
		) {
			Text(
				text = monthName(month, abbreviated = false).uppercase(),
				style = MaterialTheme.typography.titleMedium,
				color = colorScheme.onSurfaceVariant,
			)
			Text(
				text = "$daysLeft ${stringResource(Res.string.budget_summary_stats_card_days_left)}",
				style = MaterialTheme.typography.titleMedium,
				color = colorScheme.onSurfaceVariant,
			)
		}

		Spacer(Modifier.height(10.dp))

		StatColumn(
			label = stringResource(Res.string.add_entry_form_type_income),
			amount = actual.income,
			color = colorScheme.onSurface,
		)

		Spacer(Modifier.height(14.dp))

		Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
			BalanceProgressBars(actual = actual, expected = expected)
		}
	}
}

@Composable
private fun StatColumn(
	label: String,
	amount: Amount,
	color: Color
) {
	Column {
		Text(
			text = label,
			color = colorScheme.onTertiaryContainer,
			textAlign = TextAlign.Center,
			style = MaterialTheme.typography.bodyMedium,
		)
		Spacer(Modifier.height(8.dp))
		Text(
			text = AppCtx.currency.writer(amount),
			color = color,
			style = amountTextStyleLarge(),
			fontWeight = FontWeight.Bold,
		)
	}
}
