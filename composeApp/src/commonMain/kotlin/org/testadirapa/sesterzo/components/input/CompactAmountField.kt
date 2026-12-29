package org.testadirapa.sesterzo.components.input

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.testadirapa.sesterzo.AppCtx
import org.testadirapa.sesterzo.model.Amount
import org.testadirapa.sesterzo.model.Currency
import org.testadirapa.sesterzo.styles.colors.components.outlinedTextFieldColors
import org.testadirapa.sesterzo.styles.typography.amountTextStyleSmall

/** An [AmountField] for table rows: the padding of a Material text field does not fit in this height. */
@Composable
fun CompactAmountField(
	value: Amount,
	onValueChange: (Amount) -> Unit,
	description: String,
	backgroundColor: Color,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	isError: Boolean = false,
) {
	val focusManager = LocalFocusManager.current
	val interactionSource = remember { MutableInteractionSource() }
	val textStyle = amountTextStyleSmall().copy(color = colorScheme.onSurface)
	val currency = AppCtx.currency
	val state = remember(currency) { TextFieldState(currency.toFormText(value)) }
	var reported by remember(currency) { mutableStateOf(value) }
	val currentOnValueChange by rememberUpdatedState(onValueChange)

	LaunchedEffect(state) {
		snapshotFlow { currency.formReader(state.text.toString()) }.collect { amount ->
			if (amount != reported) {
				reported = amount
				currentOnValueChange(amount)
			}
		}
	}
	// The value can also change from outside, e.g. when it is reset to the template
	LaunchedEffect(state, value) {
		if (value != currency.formReader(state.text.toString())) {
			// While typing, the value is a few frames behind the text: a newer value cancels this effect
			repeat(2) { withFrameNanos {} }
			if (value != currency.formReader(state.text.toString())) {
				reported = value
				state.setTextAndPlaceCursorAtEnd(currency.toFormText(value))
			}
		}
	}

	val colors = outlinedTextFieldColors().copy(
		focusedContainerColor = backgroundColor,
		unfocusedContainerColor = backgroundColor,
		disabledContainerColor = backgroundColor,
		errorContainerColor = backgroundColor,
	)
	BasicTextField(
		state = state,
		enabled = enabled,
		inputTransformation = remember(currency) { AmountInputTransformation(currency) },
		lineLimits = TextFieldLineLimits.SingleLine,
		textStyle = textStyle,
		cursorBrush = SolidColor(colorScheme.primary),
		interactionSource = interactionSource,
		keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
		onKeyboardAction = { focusManager.moveFocus(FocusDirection.Down) },
		modifier = modifier.height(36.dp).semantics { contentDescription = description },
		decorator = OutlinedTextFieldDefaults.decorator(
			state = state,
			enabled = enabled,
			lineLimits = TextFieldLineLimits.SingleLine,
			outputTransformation = null,
			interactionSource = interactionSource,
			isError = isError,
			placeholder = {
				Text(text = currency.formWriter(0), color = colorScheme.onSurfaceVariant, style = textStyle)
			},
			prefix = {
				Row {
					Text(text = currency.symbol, color = colorScheme.onSurface, style = textStyle)
					Spacer(Modifier.width(6.dp))
				}
			},
			colors = colors,
			contentPadding = PaddingValues(horizontal = 16.dp),
			container = {
				OutlinedTextFieldDefaults.Container(
					enabled = enabled,
					isError = isError,
					interactionSource = interactionSource,
					colors = colors,
					shape = RoundedCornerShape(8.dp),
				)
			},
		),
	)
}

/** Zero is written as an empty field, that shows the placeholder. */
private fun Currency.toFormText(amount: Amount): String = if (amount == 0L) "" else formWriter(amount)

/** Rewrites what is typed as an amount of the [currency], and leaves the cursor where it is. */
private class AmountInputTransformation(private val currency: Currency) : InputTransformation {
	override fun TextFieldBuffer.transformInput() {
		val typed = asCharSequence().toString()
		val formatted = currency.toFormText(currency.formReader(typed))
		if (formatted != typed) {
			val cursor = selection.end
			replace(0, length, formatted)
			selection = TextRange(cursor.coerceAtMost(length))
		}
	}
}
