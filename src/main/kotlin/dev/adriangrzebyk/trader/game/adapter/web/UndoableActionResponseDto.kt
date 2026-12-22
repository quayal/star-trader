package dev.adriangrzebyk.trader.game.adapter.web

import dev.adriangrzebyk.trader.game.UndoableView

/**
 * An action the viewer may still undo (D41), private to them: its [id], what it was ([label]), what undoing it does to their
 * cash ([money], negative when it takes some back), and why it can't be undone right now ([blocked]), or null when it can.
 */
data class UndoableActionResponseDto(val id: Int, val label: String, val money: Int, val blocked: String?) {

	constructor(undoable: UndoableView) : this(
		undoable.action.id,
		undoable.action.label,
		-undoable.action.change.money,
		undoable.refusal
	)
}
