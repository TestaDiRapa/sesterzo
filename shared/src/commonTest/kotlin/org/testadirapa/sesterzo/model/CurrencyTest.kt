package org.testadirapa.sesterzo.model

import kotlin.test.Test
import kotlin.test.assertEquals

class CurrencyTest {
	@Test
	fun writesCentsBelowTen() {
		assertEquals("€ 12,05", Currency.EUR.writer(1205))
		assertEquals("€ 12,50", Currency.EUR.writer(1250))
		assertEquals("€ 0,00", Currency.EUR.writer(0))
	}

	@Test
	fun writesASingleSignForNegativeAmounts() {
		assertEquals("€ -45,50", Currency.EUR.writer(-4550))
		assertEquals("€ -0,05", Currency.EUR.writer(-5))
	}

	@Test
	fun formTextReadsBackToTheSameAmount() {
		listOf(1L, 5L, 10L, 99L, 100L, 1205L, 1250L, 215637L).forEach {
			assertEquals(it, Currency.EUR.formReader(Currency.EUR.formWriter(it)))
		}
	}
}
