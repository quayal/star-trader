package dev.adriangrzebyk.trader.game.undo

/**
 * One thing an undoable action changed (D41): how it was [before], null when the action made it, and how it was [after].
 * It can be put back only while it's still as the action left it.
 */
data class Change<T : Any>(val before: T?, val after: T) {

	/** Whether [items] still hold it as the action left it: nothing changed it since. */
	fun isLatestIn(items: List<T>): Boolean = after in items

	/** [items] with it as it was before the action. */
	fun undoneIn(items: List<T>): List<T> = if (before == null) items - after else items.map { if (it == after) before else it }

	companion object {
		/** What differs in [after] from [before], the same thing in both having the same [key]. */
		fun <T : Any, K> between(before: List<T>, after: List<T>, key: (T) -> K): List<Change<T>> =
			after.filter { it !in before }.map { changed -> Change(before.firstOrNull { key(it) == key(changed) }, changed) }
	}
}
