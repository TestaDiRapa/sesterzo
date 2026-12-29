package org.testadirapa.sesterzo.components.budget

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.testadirapa.sesterzo.AppCtx
import org.testadirapa.sesterzo.model.Amount
import org.testadirapa.sesterzo.styles.colors.LocalFinanceColors
import org.testadirapa.sesterzo.styles.typography.amountTextStyleMedium
import org.testadirapa.sesterzo.styles.typography.amountTextStyleVeryLarge
import sesterzo.composeapp.generated.resources.Res
import sesterzo.composeapp.generated.resources.add_entry_form_type_income
import sesterzo.composeapp.generated.resources.budget_distribution_left
import sesterzo.composeapp.generated.resources.budget_distribution_over
import sesterzo.composeapp.generated.resources.template_page_expenses
import sesterzo.composeapp.generated.resources.template_page_savings
import kotlin.math.abs

/** How the planned income splits into expenses, savings and what is left. */
@Composable
fun BudgetDistribution(
	income: Amount,
	expenses: Amount,
	savings: Amount,
	modifier: Modifier = Modifier,
) {
	(val spent, val saved) = LocalFinanceColors.current

	Column(
		modifier = modifier.fillMaxWidth(),
		verticalArrangement = Arrangement.spacedBy(10.dp),
	) {
		Row(
			modifier = Modifier.fillMaxWidth(),
			horizontalArrangement = Arrangement.spacedBy(12.dp),
		) {
			AmountColumn(
				label = stringResource(Res.string.add_entry_form_type_income),
				amount = income,
				amountColor = colorScheme.onSurface,
				modifier = Modifier.weight(1f),
			)
			AmountColumn(
				label = stringResource(Res.string.template_page_expenses),
				amount = expenses,
				amountColor = spent,
				dotColor = spent,
				modifier = Modifier.weight(1f),
			)
			AmountColumn(
				label = stringResource(Res.string.template_page_savings),
				amount = savings,
				amountColor = saved,
				dotColor = saved,
				modifier = Modifier.weight(1f),
			)
		}
		DistributionBar(income = income, expenses = expenses, savings = savings)
		LeftRow(left = income - expenses - savings)
	}
}

@Composable
private fun AmountColumn(
	label: String,
	amount: Amount,
	amountColor: Color,
	modifier: Modifier = Modifier,
	dotColor: Color? = null,
) {
	// Merged, so a screen reader reads the label and its amount together
	Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
		Row(
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(6.dp),
		) {
			dotColor?.let { Dot(it) }
			Text(
				text = label,
				style = MaterialTheme.typography.bodyMedium,
				color = colorScheme.onSurfaceVariant,
			)
		}
		Text(
			text = AppCtx.currency.writer(amount),
			style = amountTextStyleMedium(),
			color = amountColor,
			maxLines = 1,
		)
	}
}

@Composable
private fun LeftRow(left: Amount) {
	(val free, val spent) = LocalFinanceColors.current
	val isOver = left < 0

	Row(
		modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(6.dp),
	) {
		Dot(if (isOver) spent else free)
		Text(
			text = stringResource(
				if (isOver) Res.string.budget_distribution_over else Res.string.budget_distribution_left
			),
			style = MaterialTheme.typography.titleMedium,
			fontWeight = FontWeight.Bold,
			color = colorScheme.onSurface,
			modifier = Modifier.weight(1f),
		)
		Text(
			text = AppCtx.currency.writer(abs(left)),
			style = amountTextStyleVeryLarge(),
			color = if (isOver) spent else colorScheme.onSurface,
			maxLines = 1,
		)
	}
}

@Composable
internal fun Dot(color: Color) {
	Box(Modifier.size(8.dp).background(color, CircleShape))
}

@Composable
internal fun DistributionBar(
	income: Amount,
	expenses: Amount,
	savings: Amount,
	height: Dp = 10.dp,
) {
	(val free, val spent, val saved) = LocalFinanceColors.current
	// At least 1, so an empty budget does not divide by zero
	val total = maxOf(income, expenses + savings, 1L).toFloat()
	val expensesFraction by animateFloatAsState(expenses / total, tween(300))
	val savingsFraction by animateFloatAsState(savings / total, tween(300))

	Canvas(
		modifier = Modifier
			.fillMaxWidth()
			.height(height)
			.clip(CircleShape),
	) {
		val gap = 2.dp.toPx()
		var x = 0f

		fun segment(color: Color, width: Float) {
			if (width <= 0f) return
			drawRect(color, topLeft = Offset(x, 0f), size = Size(width, size.height))
			x += width + gap
		}

		segment(spent, size.width * expensesFraction)
		segment(saved, size.width * savingsFraction)
		segment(free, size.width - x)
	}
}