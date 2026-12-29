package org.testadirapa.sesterzo.models

import org.testadirapa.sesterzo.model.Amount

/** Where the filled part of a bar ends and where its notch is, from 0 to 1. */
data class NotchedBarFractions(val fill: Float, val notch: Float)

/**
 * The [expected] amount is at 80% of the bar, so there is space to go over it. If [actual] does not fit in that space,
 * it fills the bar and the notch moves back. Negative amounts are drawn as 0.
 */
fun notchedBarFractions(actual: Amount, expected: Amount): NotchedBarFractions {
	val fill = actual.coerceAtLeast(0).toFloat()
	val notch = expected.coerceAtLeast(0).toFloat()
	val total = maxOf(notch / 0.8f, fill)
	return if (total > 0f) NotchedBarFractions(fill / total, notch / total) else NotchedBarFractions(0f, 0f)
}
