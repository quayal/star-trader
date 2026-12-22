package dev.adriangrzebyk.trader.game.undo

import dev.adriangrzebyk.trader.game.Factory
import dev.adriangrzebyk.trader.game.PassengerGroup
import dev.adriangrzebyk.trader.game.Ship
import dev.adriangrzebyk.trader.game.Warehouse
import dev.adriangrzebyk.trader.game.loan.Loan

/**
 * Everything one action changed for its player (D41): [money] and [reputation] as differences, the rest as each thing was
 * before and after, [loanTaken] being the loan it opened. Only what the action touched, so other changes in between, a dice
 * roll or a deal with another player, neither stop an undo nor are undone by it. Private, like money and cargo (R29).
 */
data class PlayerChange(
	val money: Int,
	val reputation: Int,
	val ships: List<Change<Ship>>,
	val warehouses: List<Change<Warehouse>>,
	val factories: List<Change<Factory>>,
	val passengerGroups: List<Change<PassengerGroup>>,
	val loanTaken: Loan?
) {

	/** Whether it raised what the player may borrow (R90): a new ship or more warehouse blocks. */
	fun raisesBorrowingCap(): Boolean = ships.any { it.before == null } || warehouses.any { it.after.blocks > (it.before?.blocks ?: 0) }
}
