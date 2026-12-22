package dev.adriangrzebyk.trader.game.sale

import dev.adriangrzebyk.trader.game.Factory
import dev.adriangrzebyk.trader.game.PassengerGroup
import dev.adriangrzebyk.trader.game.Ship
import dev.adriangrzebyk.trader.game.Warehouse

/**
 * What left the seller in a sale to another player (D39), on its way to the buyer: the result of one step
 * ([dev.adriangrzebyk.trader.game.Player.sellAsset]) that the next ([dev.adriangrzebyk.trader.game.Player.buyAsset]) takes.
 */
sealed interface SoldAsset {

	/** A whole [warehouse], with its blocks, goods and stored modules. */
	data class SoldWarehouse(val warehouse: Warehouse) : SoldAsset

	/** A whole [factory], with all its units and any disabled turns. */
	data class SoldFactory(val factory: Factory) : SoldAsset

	/** A [ship] with everything aboard, and the [passengers] booked on it, whose delivery is the buyer's now. */
	data class SoldShip(val ship: Ship, val passengers: List<PassengerGroup>) : SoldAsset
}
