package dev.adriangrzebyk.trader.game.undo

/**
 * An action [playerEmail] may still undo (D41): in Opportunity until they're done with opportunities, in Investment until it
 * closes. [label] tells them what it was, private to them; [announced] is its public log line, null when it had none (a
 * secret action is undone in secret). [tipOffSlot] is the board slot of the opportunity it took (R111), or null.
 */
data class UndoableAction(
	val id: Int,
	val playerEmail: String,
	val label: String,
	val announced: String?,
	val tipOffSlot: Int?,
	val change: PlayerChange
) {

	/** This action as action [id] of its turn. */
	fun withId(id: Int): UndoableAction = copy(id = id)

	/** The public log line of undoing it, or null when nobody was told of it. */
	fun undoneLog(): String? = announced?.let { "Undone: $it" }

	/** Whether [later], by the same player, is a loan given against what this action added (R90): it's undone first. */
	fun backsLoanOf(later: UndoableAction): Boolean =
		later.playerEmail == playerEmail && later.id > id && later.change.loanTaken != null && change.raisesBorrowingCap()
}
