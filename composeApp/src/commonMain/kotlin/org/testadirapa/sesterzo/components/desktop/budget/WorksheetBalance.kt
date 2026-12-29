package org.testadirapa.sesterzo.components.desktop.budget

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.testadirapa.sesterzo.AppCtx
import org.testadirapa.sesterzo.components.budget.BalanceProgressBars
import org.testadirapa.sesterzo.components.budget.Dot
import org.testadirapa.sesterzo.components.input.FormButton
import org.testadirapa.sesterzo.model.Amount
import org.testadirapa.sesterzo.models.MonthBalance
import org.testadirapa.sesterzo.styles.colors.LocalFinanceColors
import org.testadirapa.sesterzo.styles.colors.SesterzoColors
import org.testadirapa.sesterzo.styles.typography.amountTextStyleSmall
import org.testadirapa.sesterzo.styles.typography.amountTextStyleVeryLarge
import sesterzo.composeapp.generated.resources.Res
import sesterzo.composeapp.generated.resources.add_entry_form_type_income
import sesterzo.composeapp.generated.resources.budget_distribution_left
import sesterzo.composeapp.generated.resources.budget_distribution_over
import sesterzo.composeapp.generated.resources.month_worksheet_column_share
import sesterzo.composeapp.generated.resources.month_worksheet_column_template
import sesterzo.composeapp.generated.resources.month_worksheet_discard
import sesterzo.composeapp.generated.resources.month_worksheet_left_less
import sesterzo.composeapp.generated.resources.month_worksheet_left_more
import sesterzo.composeapp.generated.resources.month_worksheet_left_same
import sesterzo.composeapp.generated.resources.month_worksheet_update
import sesterzo.composeapp.generated.resources.template_page_expenses
import sesterzo.composeapp.generated.resources.template_page_savings
import kotlin.math.abs

/**
 * The balance of the month against the [template] and against what is [saved].
 * If it [isWide] it uses two columns, to stay above the tables without covering them.
 */
@Composable
fun WorksheetBalance(
	monthLabel: String,
	balance: MonthBalance,
	template: MonthBalance,
	saved: MonthBalance,
	canUpdate: Boolean,
	canDiscard: Boolean,
	isSaving: Boolean,
	isWide: Boolean,
	onUpdate: () -> Unit,
	onDiscard: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Card(
		border = BorderStroke(width = 1.dp, color = colorScheme.outline),
		colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
		modifier = modifier,
	) {
		if (isWide) {
			Row(
				modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(24.dp),
			) {
				Column(modifier = Modifier.weight(1.3f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
					LeftSummary(balance = balance, saved = saved)
					// The amounts are in the table next to the bars
					Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
						BalanceProgressBars(
							actual = balance,
							expected = template,
							showAmounts = false,
							barModifier = Modifier.weight(1f),
						)
					}
					Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
						Box(modifier = Modifier.weight(1f)) {
							UpdateButton(monthLabel, canUpdate, isSaving, onUpdate)
						}
						DiscardButton(canDiscard && !isSaving, onDiscard)
					}
				}
				Box(modifier = Modifier.weight(1f)) {
					ComparisonTable(monthLabel, balance, template, rowPadding = 6.dp)
				}
			}
		} else {
			Column(
				modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
				verticalArrangement = Arrangement.spacedBy(16.dp),
			) {
				LeftSummary(balance = balance, saved = saved)
				Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
					BalanceProgressBars(actual = balance, expected = template, showAmounts = false)
				}
				ComparisonTable(monthLabel, balance, template, rowPadding = 10.dp)
				UpdateButton(monthLabel, canUpdate, isSaving, onUpdate)
				DiscardButton(canDiscard && !isSaving, onDiscard, modifier = Modifier.fillMaxWidth())
			}
		}
	}
}

@Composable
private fun LeftSummary(balance: MonthBalance, saved: MonthBalance) {
	Column(
		modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
		verticalArrangement = Arrangement.spacedBy(6.dp),
	) {
		Text(
			text = stringResource(
				if (balance.isOver) Res.string.budget_distribution_over else Res.string.budget_distribution_left
			),
			style = MaterialTheme.typography.titleMedium,
			color = colorScheme.onSurface,
		)
		Text(
			text = AppCtx.currency.writer(abs(balance.left)),
			style = amountTextStyleVeryLarge().copy(lineHeight = 32.sp),
			color = if (balance.isOver) LocalFinanceColors.current.spent else colorScheme.onSurface,
			maxLines = 1,
		)
		val change = balance.left - saved.left
		Text(
			text = when {
				change < 0 -> stringResource(Res.string.month_worksheet_left_less, AppCtx.currency.writer(-change))
				change > 0 -> stringResource(Res.string.month_worksheet_left_more, AppCtx.currency.writer(change))
				else -> stringResource(Res.string.month_worksheet_left_same)
			},
			style = MaterialTheme.typography.bodyMedium,
			color = colorScheme.onSurfaceVariant,
		)
	}
}

@Composable
private fun ComparisonTable(
	monthLabel: String,
	balance: MonthBalance,
	template: MonthBalance,
	rowPadding: Dp,
) {
	(val free, val spent, val saved) = LocalFinanceColors.current
	Column {
		Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
			val style = MaterialTheme.typography.labelMedium
			val color = colorScheme.onSurfaceVariant
			Text(stringResource(Res.string.month_worksheet_column_share), Modifier.weight(0.36f), color, style = style)
			Text(
				text = stringResource(Res.string.month_worksheet_column_template),
				style = style,
				color = color,
				textAlign = TextAlign.End,
				modifier = Modifier.weight(0.32f),
			)
			Text(
				text = monthLabel,
				style = style,
				color = color,
				textAlign = TextAlign.End,
				modifier = Modifier.weight(0.32f),
			)
		}
		val expenses = stringResource(Res.string.template_page_expenses)
		val savings = stringResource(Res.string.template_page_savings)
		val income = stringResource(Res.string.add_entry_form_type_income)
		val left = stringResource(Res.string.budget_distribution_left)
		ComparisonRow(income, colorScheme.primary, template.income, balance.income, rowPadding)
		ComparisonRow(expenses, spent, template.expenses, balance.expenses, rowPadding)
		ComparisonRow(savings, saved, template.savings, balance.savings, rowPadding)
		ComparisonRow(left, free, template.left, balance.left, rowPadding, isTotal = true)
	}
}

@Composable
private fun ComparisonRow(
	label: String,
	color: Color,
	template: Amount,
	month: Amount,
	padding: Dp,
	isTotal: Boolean = false,
) {
	HorizontalDivider(color = colorScheme.outlineVariant)
	Row(
		modifier = Modifier.fillMaxWidth().padding(vertical = padding).semantics(mergeDescendants = true) {},
		verticalAlignment = Alignment.CenterVertically,
	) {
		Row(
			modifier = Modifier.weight(0.36f),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(8.dp),
		) {
			Dot(color)
			Text(
				text = label,
				style = MaterialTheme.typography.bodyLarge,
				fontWeight = if (isTotal) FontWeight.Bold else FontWeight.Medium,
				color = colorScheme.onSurface,
				maxLines = 1,
			)
		}
		Text(
			text = AppCtx.currency.writer(template),
			style = amountTextStyleSmall(),
			color = colorScheme.onSurfaceVariant,
			textAlign = TextAlign.End,
			maxLines = 1,
			modifier = Modifier.weight(0.32f),
		)
		Text(
			text = AppCtx.currency.writer(month),
			style = amountTextStyleSmall(),
			fontWeight = FontWeight.Bold,
			color = colorScheme.onSurface,
			textAlign = TextAlign.End,
			maxLines = 1,
			modifier = Modifier.weight(0.32f),
		)
	}
}

@Composable
private fun UpdateButton(monthLabel: String, enabled: Boolean, isSaving: Boolean, onClick: () -> Unit) {
	FormButton(
		onClick = onClick,
		text = stringResource(Res.string.month_worksheet_update, monthLabel),
		enabled = enabled,
		isLoading = isSaving,
		colors = ButtonColors(
			containerColor = colorScheme.primary,
			contentColor = SesterzoColors.OnAmber,
			disabledContainerColor = colorScheme.surfaceContainerHigh,
			disabledContentColor = colorScheme.onSurfaceVariant,
		),
	)
}

@Composable
private fun DiscardButton(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
	Box(
		modifier = modifier
			.height(48.dp)
			.clip(RoundedCornerShape(8.dp))
			.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
			.padding(horizontal = 8.dp),
		contentAlignment = Alignment.Center,
	) {
		Text(
			text = stringResource(Res.string.month_worksheet_discard),
			style = MaterialTheme.typography.labelLarge,
			fontWeight = FontWeight.SemiBold,
			color = if (enabled) colorScheme.onPrimaryContainer else colorScheme.onTertiary,
			textAlign = TextAlign.Center,
		)
	}
}
