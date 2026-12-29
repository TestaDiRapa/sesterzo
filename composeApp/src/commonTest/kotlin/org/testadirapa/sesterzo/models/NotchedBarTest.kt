package org.testadirapa.sesterzo.models

import org.testadirapa.sesterzo.model.Amount
import kotlin.test.Test
import kotlin.test.assertEquals

class NotchedBarTest {
	private fun check(actual: Amount, expected: Amount, fill: Float, notch: Float) {
		val fractions = notchedBarFractions(actual, expected)
		assertEquals(fill, fractions.fill, 0.001f)
		assertEquals(notch, fractions.notch, 0.001f)
	}

	@Test
	fun underTheExpectedAmount() = check(actual = 5000, expected = 10000, fill = 0.4f, notch = 0.8f)

	@Test
	fun exactlyTheExpectedAmount() = check(actual = 10000, expected = 10000, fill = 0.8f, notch = 0.8f)

	@Test
	fun overTheExpectedAmount() = check(actual = 11000, expected = 10000, fill = 0.88f, notch = 0.8f)

	@Test
	fun farOverMovesTheNotchBack() = check(actual = 20000, expected = 10000, fill = 1f, notch = 0.5f)

	@Test
	fun nothingExpected() = check(actual = 5000, expected = 0, fill = 1f, notch = 0f)

	@Test
	fun nothingAtAll() = check(actual = 0, expected = 0, fill = 0f, notch = 0f)

	@Test
	fun negativeAmountsAreEmpty() {
		check(actual = -5000, expected = 10000, fill = 0f, notch = 0.8f)
		check(actual = -5000, expected = -10000, fill = 0f, notch = 0f)
	}
}
