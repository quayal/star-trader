package dev.adriangrzebyk.trader.game.adapter.dynamodb

import dev.adriangrzebyk.trader.board.Goods
import dev.adriangrzebyk.trader.board.StarSystem
import dev.adriangrzebyk.trader.game.Factory
import dev.adriangrzebyk.trader.game.PassengerGroup
import dev.adriangrzebyk.trader.game.ShipLocation
import dev.adriangrzebyk.trader.game.Warehouse
import dev.adriangrzebyk.trader.game.emptyShip
import dev.adriangrzebyk.trader.game.loan.Loan
import dev.adriangrzebyk.trader.game.loan.LoanTerm
import dev.adriangrzebyk.trader.game.undo.Change
import dev.adriangrzebyk.trader.game.undo.PlayerChange
import dev.adriangrzebyk.trader.game.undo.UndoableAction
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class UndoableActionItemTest {

	private val ship = emptyShip("Wayfarer", StarSystem.TAU_CETI, ShipLocation.PORT)

	@Test
	fun shouldRoundTripEveryKindOfChange() {
		val action = UndoableAction(
			3,
			"ada@example.com",
			"New ship Wayfarer",
			"Orion Freight ordered Wayfarer",
			2,
			PlayerChange(
				-120,
				2,
				listOf(Change(null, ship), Change(ship, ship.load(Goods.ISO, 1))),
				listOf(Change(null, Warehouse(StarSystem.TAU_CETI, 2, mapOf(Goods.ISO to 3)))),
				listOf(Change(Factory(StarSystem.TAU_CETI, Goods.ISO, 1, 0), Factory(StarSystem.TAU_CETI, Goods.ISO, 3, 0))),
				listOf(Change(null, PassengerGroup("Wayfarer", StarSystem.TAU_CETI, StarSystem.BETA_HYDRI, 2))),
				Loan(100, 5, 4, LoanTerm.FOUR)
			)
		)

		assertThat(UndoableActionItem(UndoableActionItem(action).attributes).toUndoableAction()).isEqualTo(action)
	}

	@Test
	fun shouldRoundTripASecretActionWithoutALoanOrATipOff() {
		val action = UndoableAction(
			1,
			"ada@example.com",
			"Cargo module",
			null,
			null,
			PlayerChange(0, 0, emptyList(), emptyList(), emptyList(), emptyList(), null)
		)

		assertThat(UndoableActionItem(UndoableActionItem(action).attributes).toUndoableAction()).isEqualTo(action)
	}
}
