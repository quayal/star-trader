package dev.adriangrzebyk.trader.game.sale

import dev.adriangrzebyk.trader.board.Goods
import dev.adriangrzebyk.trader.board.StarSystem

/**
 * What one player offers another (D39): a whole warehouse with what it stores, a whole factory, or a ship with everything
 * aboard. Agents keep their own offer (R106), which names the agent without telling the buyer who it is.
 */
sealed interface OfferedAsset {

	/** How the public log and the offer name it: "the warehouse at Tau Ceti", "the ISO factory at Tau Ceti", "Wayfarer". */
	fun displayName(): String

	/** The warehouse at [system], its blocks and everything stored in it. */
	data class WarehouseAt(val system: StarSystem) : OfferedAsset {
		override fun displayName(): String = "the warehouse at ${system.displayName}"
	}

	/** The [goods] factory at [system], all its units. */
	data class FactoryOf(val system: StarSystem, val goods: Goods) : OfferedAsset {
		override fun displayName(): String = "the ${goods.name} factory at ${system.displayName}"
	}

	/** The ship [name] with its modules, cargo, crew and passengers. */
	data class ShipNamed(val name: String) : OfferedAsset {
		override fun displayName(): String = name
	}
}
