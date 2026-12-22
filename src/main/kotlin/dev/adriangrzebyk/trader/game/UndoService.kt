package dev.adriangrzebyk.trader.game

/** Undoing an action nobody else has acted on yet (D41). */
class UndoService(private val gameStore: GameStore) {

	/** [callerEmail] undoes their action [actionId] inside [GameStore.update], so a double press undoes once (A04). */
	fun undo(gameId: String, callerEmail: String, actionId: Int): Game = gameStore.update(gameId) { it.undo(callerEmail, actionId) }
}
