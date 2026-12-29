package org.testadirapa.sesterzo.models

import org.testadirapa.sesterzo.model.Amount
import org.testadirapa.sesterzo.model.DecryptedEntry
import org.testadirapa.sesterzo.model.Entry
import org.testadirapa.sesterzo.validators.NonNegativeValidator
import org.testadirapa.sesterzo.validators.defaultNameValidator

/** The saved amounts of one table: the monthly template, and what this month overrides or adds. */
data class WorksheetSource(
	val template: Map<String, Amount>,
	val month: Map<String, Amount>,
) {
	val amounts: Map<String, Amount> get() = template + month
}

/** A line created in the worksheet and not saved yet, so its name can still change. */
data class AddedLine(
	val id: Int,
	val label: String,
	val amount: Amount,
)

/**
 * The unsaved changes of one table. Only the changes are kept, not a copy of the lines: if the budget is reloaded
 * (e.g. after a conflict), the lines that were not touched take the new values and the changes stay.
 */
data class TableDraft(
	val amounts: Map<String, Amount> = emptyMap(),
	val removed: Set<String> = emptySet(),
	val added: List<AddedLine> = emptyList(),
) {
	fun withAmount(label: String, amount: Amount) = copy(amounts = amounts + (label to amount))

	fun withAdded(line: AddedLine) = copy(added = listOf(line) + added)

	fun withUpdated(line: AddedLine) = copy(added = added.map { if (it.id == line.id) line else it })

	fun withoutAdded(id: Int) = copy(added = added.filter { it.id != id })

	fun withRemoved(label: String) = copy(amounts = amounts - label, removed = removed + label)
}

enum class NameError { Invalid, Duplicate }

data class WorksheetLine(
	val label: String,
	/** Null if the line exists only this month. */
	val template: Amount?,
	val amount: Amount,
	val soFar: Amount,
	/** Null if the line is already saved. */
	val added: AddedLine? = null,
	val nameError: NameError? = null,
) {
	val isOnlyThisMonth: Boolean get() = template == null
	val differs: Boolean get() = amount != template
	val difference: Amount get() = amount - (template ?: 0)
	val isAmountValid: Boolean get() = NonNegativeValidator.isValid(amount)
	val isValid: Boolean get() = isAmountValid && nameError == null
}

/** [entries] of a [type] that are not deleted, summed by label. */
fun soFarByLabel(entries: List<DecryptedEntry>, type: Entry.EntryType): Map<String, Amount> =
	entries
		.filter { !it.deleted && it.type == type }
		.groupBy { it.label }
		.mapValues { it.value.sumOf { entry -> entry.amount } }

/** The lines of a table: first the new ones, then the saved ones with the changes of the [draft]. */
fun worksheetLines(
	source: WorksheetSource,
	draft: TableDraft,
	soFar: Map<String, Amount>,
): List<WorksheetLine> {
	// The changed amounts come last, so a changed line stays even if another device removed it.
	val saved = (source.amounts + draft.amounts)
		.filterKeys { it in source.template || it !in draft.removed }
		.map {
			WorksheetLine(
				label = it.key,
				template = source.template[it.key],
				amount = it.value,
				soFar = soFar[it.key] ?: 0,
			)
		}
	val names = saved.map { it.label.trim() } + draft.added.map { it.label.trim() }
	val added = draft.added.map { line ->
		val name = line.label.trim()
		WorksheetLine(
			label = name,
			template = null,
			amount = line.amount,
			soFar = soFar[name] ?: 0,
			added = line,
			nameError = when {
				!defaultNameValidator.isValid(name) -> NameError.Invalid
				names.count { it == name } > 1 -> NameError.Duplicate
				else -> null
			},
		)
	}
	return added + saved
}

/** The labels that have entries but no line. They are not planned, so they never count in the totals. */
fun soFarWithoutLine(soFar: Map<String, Amount>, lines: List<WorksheetLine>): Map<String, Amount> =
	soFar - lines.map { it.label }.toSet()

/** A new line is always visible, otherwise it would disappear while it is being named. */
fun List<WorksheetLine>.visible(query: String, onlyDifferent: Boolean): List<WorksheetLine> = filter {
	it.added != null || ((!onlyDifferent || it.differs) && it.label.matches(query))
}

fun Map<String, Amount>.matching(query: String): Map<String, Amount> = filterKeys { it.matches(query) }

private fun String.matches(query: String) = contains(query.trim(), ignoreCase = true)

/** What has to be stored in the budget: only the lines that are new or that differ from the template. */
fun List<WorksheetLine>.amountsToSave(): Map<String, Amount> =
	filter { it.differs }.associate { it.label to it.amount }

/** Invalid amounts are ignored: they cannot be saved. */
fun List<WorksheetLine>.total(): Amount = filter { it.isAmountValid }.sumOf { it.amount }

fun TableDraft.hasChanges(source: WorksheetSource): Boolean =
	added.isNotEmpty() ||
		removed.any { it in source.month && it !in source.template } ||
		amounts.any { source.amounts[it.key] != it.value }

data class MonthBalance(
	val income: Amount,
	val expenses: Amount,
	val savings: Amount,
) {
	val left: Amount get() = income - expenses - savings
	val isOver: Boolean get() = left < 0
}
