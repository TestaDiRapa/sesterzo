package org.testadirapa.sesterzo.components.budget

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.testadirapa.sesterzo.AppCtx
import org.testadirapa.sesterzo.model.Amount
import org.testadirapa.sesterzo.models.MonthBalance
import org.testadirapa.sesterzo.models.notchedBarFractions
import org.testadirapa.sesterzo.styles.colors.LocalFinanceColors
import org.testadirapa.sesterzo.styles.typography.amountTextStyleSmall
import sesterzo.composeapp.generated.resources.Res
import sesterzo.composeapp.generated.resources.budget_distribution_left
import sesterzo.composeapp.generated.resources.template_page_expenses
import sesterzo.composeapp.generated.resources.template_page_savings

/**
 * Expenses, savings and what is left, each on its own bar with a notch on the [expected] amount.
 * The caller chooses if they are in a row or in a column, and [barModifier] is applied to each of them.
 */
@Composable
fun BalanceProgressBars(
	actual: MonthBalance,
	expected: MonthBalance,
	showAmounts: Boolean = true,
	barModifier: Modifier = Modifier,
) {
	ExpectedProgress(
		label = stringResource(Res.string.template_page_expenses),
		actual = actual.expenses,
		expected = expected.expenses,
		color = LocalFinanceColors.current.spent,
		showAmounts = showAmounts,
		modifier = barModifier,
	)
	ExpectedProgress(
		label = stringResource(Res.string.template_page_savings),
		actual = actual.savings,
		expected = expected.savings,
		color = LocalFinanceColors.current.saved,
		showAmounts = showAmounts,
		modifier = barModifier,
	)
	ExpectedProgress(
		label = stringResource(Res.string.budget_distribution_left),
		actual = actual.left,
		expected = expected.left,
		color = LocalFinanceColors.current.free,
		showAmounts = showAmounts,
		modifier = barModifier,
	)
}

/** An [actual] amount against the [expected] one, that is marked by a notch on the bar. */
@Composable
private fun ExpectedProgress(
	label: String,
	actual: Amount,
	expected: Amount,
	color: Color,
	showAmounts: Boolean,
	modifier: Modifier,
) {
	Column(
		modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
		verticalArrangement = Arrangement.spacedBy(4.dp),
	) {
		Row(
			modifier = Modifier.fillMaxWidth(),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Text(
				text = label,
				color = colorScheme.onSurfaceVariant,
				style = MaterialTheme.typography.bodyMedium,
				modifier = Modifier.weight(1f),
			)
			if (showAmounts) {
				Text(
					text = AppCtx.currency.writer(actual),
					color = if (actual < 0) LocalFinanceColors.current.spent else colorScheme.onSurface,
					style = amountTextStyleSmall(),
				)
				Text(
					text = " / ",
					color = colorScheme.onSurfaceVariant,
					style = MaterialTheme.typography.bodyMedium,
				)
				Text(
					text = AppCtx.currency.writer(expected),
					color = colorScheme.onSurfaceVariant,
					style = amountTextStyleSmall(),
				)
			}
		}
		NotchedProgressBar(actual = actual, expected = expected, color = color)
	}
}

@Composable
private fun NotchedProgressBar(
	actual: Amount,
	expected: Amount,
	color: Color,
) {
	val fractions = notchedBarFractions(actual = actual, expected = expected)
	val fill by animateFloatAsState(fractions.fill, tween(300))
	val notch by animateFloatAsState(fractions.notch, tween(300))
	val notchColor = colorScheme.onSurface

	Canvas(modifier = Modifier.fillMaxWidth().height(14.dp)) {
		val barHeight = 6.dp.toPx()
		val barTop = (size.height - barHeight) / 2
		val bar = Path().apply {
			addRoundRect(RoundRect(Rect(0f, barTop, size.width, barTop + barHeight), CornerRadius(barHeight / 2)))
		}
		clipPath(bar) {
			drawRect(color.copy(alpha = 0.2f))
			drawRect(color, size = Size(size.width * fill, size.height))
		}

		// Taller than the bar, so it is visible also when the bar goes over it
		val notchWidth = 3.dp.toPx()
		drawRoundRect(
			color = notchColor,
			topLeft = Offset((size.width * notch - notchWidth / 2).coerceIn(0f, size.width - notchWidth), 0f),
			size = Size(notchWidth, size.height),
			cornerRadius = CornerRadius(notchWidth / 2),
		)
	}
}
