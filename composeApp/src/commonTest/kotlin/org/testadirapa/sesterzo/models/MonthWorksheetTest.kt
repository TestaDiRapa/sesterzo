package org.testadirapa.sesterzo.models

import kotlinx.datetime.LocalDate
import org.testadirapa.sesterzo.model.Amount
import org.testadirapa.sesterzo.model.DecryptedEntry
import org.testadirapa.sesterzo.model.Entry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MonthWorksheetTest {
	private val source = WorksheetSource(
		template = mapOf("Rent" to 78000L, "Utilities" to 9500L, "Eating out" to 12000L),
		month = mapOf("Eating out" to 16000L, "Gifts" to 18000L),
	)

	private fun lines(
		draft: TableDraft = TableDraft(),
		source: WorksheetSource = this.source,
		soFar: Map<String, Amount> = emptyMap(),
	) = worksheetLines(source, draft, soFar)

	private fun List<WorksheetLine>.line(label: String) = single { it.label == label }

	private fun entry(label: String, amount: Amount, type: Entry.EntryType, deleted: Boolean = false) = DecryptedEntry(
		id = "$label-$amount",
		updated = 0,
		deleted = deleted,
		budgetId = "budget-2026-12",
		spaceId = "space",
		date = LocalDate(2026, 12, 1),
		createdBy = "user",
		deletedBy = null,
		type = type,
		label = label,
		description = null,
		amount = amount,
	)

	@Test
	fun monthOverridesTemplateAndAddsLines() {
		val lines = lines()
		assertEquals(listOf("Rent", "Utilities", "Eating out", "Gifts"), lines.map { it.label })
		assertFalse(lines.line("Rent").differs)
		assertEquals(4000, lines.line("Eating out").difference)
		assertTrue(lines.line("Gifts").isOnlyThisMonth && lines.line("Gifts").differs)
		assertEquals(121500, lines.total())
	}

	@Test
	fun savesOnlyNewAndDifferentLines() {
		assertEquals(mapOf("Eating out" to 16000L, "Gifts" to 18000L), lines().amountsToSave())
		val stale = source.copy(month = mapOf("Rent" to 78000L))
		assertEquals(emptyMap(), lines(source = stale).amountsToSave())
	}

	@Test
	fun zeroSkipsATemplateLineAndResetRestoresIt() {
		val skipped = TableDraft().withAmount("Rent", 0)
		assertEquals(0, lines(skipped).amountsToSave()["Rent"])
		assertTrue(lines(skipped).all { it.isValid })
		assertTrue(skipped.hasChanges(source))
		val reset = skipped.withAmount("Rent", 78000)
		assertFalse("Rent" in lines(reset).amountsToSave())
		assertFalse(reset.hasChanges(source))
	}

	@Test
	fun resettingASavedOverrideIsAChange() {
		val reset = TableDraft().withAmount("Eating out", 12000)
		assertTrue(reset.hasChanges(source))
		assertEquals(mapOf("Gifts" to 18000L), lines(reset).amountsToSave())
	}

	@Test
	fun aMonthOnlyLineOfZeroIsStillSaved() {
		assertEquals(0, lines(TableDraft().withAmount("Gifts", 0)).amountsToSave()["Gifts"])
	}

	@Test
	fun onlyMonthLinesCanBeRemoved() {
		val draft = TableDraft().withAmount("Gifts", 1).withRemoved("Gifts").withRemoved("Rent")
		assertEquals(listOf("Rent", "Utilities", "Eating out"), lines(draft).map { it.label })
		assertTrue(draft.hasChanges(source))
		assertFalse(TableDraft().withRemoved("Rent").hasChanges(source))
	}

	@Test
	fun aRemovedLineCanBeAddedAgain() {
		val draft = TableDraft().withRemoved("Gifts").withAdded(AddedLine(1, "Gifts", 500))
		assertNull(lines(draft).line("Gifts").nameError)
		assertEquals(500, lines(draft).amountsToSave()["Gifts"])
	}

	@Test
	fun newNamesAreValidatedAndTrimmed() {
		fun errorOf(label: String) = lines(TableDraft().withAdded(AddedLine(1, label, 0))).first().nameError
		assertEquals(NameError.Invalid, errorOf(""))
		assertEquals(NameError.Invalid, errorOf("   "))
		assertEquals(NameError.Invalid, errorOf("a".repeat(61)))
		assertNull(errorOf("a".repeat(60)))
		assertEquals(NameError.Duplicate, errorOf(" Rent "))
		assertNull(errorOf("Trip"))
		assertEquals(700, lines(TableDraft().withAdded(AddedLine(1, " Trip ", 700))).amountsToSave()["Trip"])
	}

	@Test
	fun twoNewLinesWithTheSameNameAreBothInvalid() {
		val draft = TableDraft().withAdded(AddedLine(1, "Trip", 1)).withAdded(AddedLine(2, "Trip ", 2))
		assertEquals(2, lines(draft).count { it.nameError == NameError.Duplicate })
	}

	@Test
	fun negativeAmountsAreInvalidAndNotCounted() {
		val lines = lines(TableDraft().withAmount("Rent", -1))
		assertFalse(lines.line("Rent").isValid)
		assertEquals(43500, lines.total())
	}

	@Test
	fun soFarSumsActiveEntriesOfTheType() {
		val entries = listOf(
			entry("Rent", 100, Entry.EntryType.Expense),
			entry("Rent", 250, Entry.EntryType.Expense),
			entry("Rent", 999, Entry.EntryType.Expense, deleted = true),
			entry("Rent", 5, Entry.EntryType.Saving),
		)
		assertEquals(mapOf("Rent" to 350L), soFarByLabel(entries, Entry.EntryType.Expense))
	}

	@Test
	fun entriesWithoutALineAreReportedUntilALineTakesTheirName() {
		val soFar = mapOf("Rent" to 1L, "Taxi" to 2L)
		assertEquals(mapOf("Taxi" to 2L), soFarWithoutLine(soFar, lines(soFar = soFar)))
		val draft = TableDraft().withAdded(AddedLine(1, "Taxi", 2))
		assertEquals(emptyMap(), soFarWithoutLine(soFar, lines(draft, soFar = soFar)))
		assertEquals(2, lines(draft, soFar = soFar).first().soFar)
	}

	@Test
	fun filtersByNameAndDifference() {
		val lines = lines(TableDraft().withAdded(AddedLine(1, "", 0)))
		assertEquals(listOf("", "Eating out"), lines.visible(" EAT ", onlyDifferent = false).map { it.label })
		assertEquals(listOf("", "Eating out", "Gifts"), lines.visible("", onlyDifferent = true).map { it.label })
	}

	@Test
	fun changesSurviveAReloadAndOtherLinesTakeTheNewValues() {
		val draft = TableDraft().withAmount("Utilities", 14000).withAmount("Gifts", 100)
		val reloaded = source.copy(month = mapOf("Rent" to 80000L))
		val lines = lines(draft, source = reloaded)
		assertEquals(80000, lines.line("Rent").amount)
		assertEquals(14000, lines.line("Utilities").amount)
		assertEquals(100, lines.line("Gifts").amount)
	}

	@Test
	fun balanceIsOverOnlyBelowZero() {
		assertEquals(23363, MonthBalance(284000, 215637, 45000).left)
		assertFalse(MonthBalance(100, 60, 40).isOver)
		assertTrue(MonthBalance(100, 60, 41).isOver)
	}
}
