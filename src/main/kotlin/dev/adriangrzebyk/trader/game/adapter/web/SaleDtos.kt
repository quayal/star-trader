package dev.adriangrzebyk.trader.game.adapter.web

import dev.adriangrzebyk.trader.board.Goods
import dev.adriangrzebyk.trader.board.StarSystem
import dev.adriangrzebyk.trader.game.sale.AssetOffer
import dev.adriangrzebyk.trader.game.sale.OfferedAsset
import java.math.BigDecimal

/**
 * `{ kind, system, goods, ship, buyerId, price }`: an offer of one asset to another player (D39). [kind] is WAREHOUSE (at
 * [system]), FACTORY (of [goods] at [system]) or SHIP (named [ship]).
 */
data class OfferAssetRequestDto(
	val kind: String? = null,
	val system: String? = null,
	val goods: String? = null,
	val ship: String? = null,
	val buyerId: String? = null,
	val price: BigDecimal? = null
) {

	/** The asset named, or null when something's missing or unknown; the game then says what to choose. */
	fun asset(): OfferedAsset? {
		val starSystem = StarSystem.entries.firstOrNull { it.name == system }
		val good = Goods.entries.firstOrNull { it.name == goods }
		return when (kind) {
			"WAREHOUSE" -> starSystem?.let { OfferedAsset.WarehouseAt(it) }
			"FACTORY" -> starSystem?.let { at -> good?.let { OfferedAsset.FactoryOf(at, it) } }
			"SHIP" -> ship?.let { OfferedAsset.ShipNamed(it) }
			else -> null
		}
	}

	fun wholePrice(): Int? = price?.let { runCatching { it.intValueExact() }.getOrNull() }
}

/**
 * An offer the viewer made or was made (D39), private to the two of them (R29): its [id], seller and buyer, [kind] and
 * [name] of the asset ("the warehouse at Tau Ceti"), and the [price].
 */
data class AssetOfferResponseDto(
	val id: Int,
	val sellerId: String,
	val buyerId: String,
	val kind: String,
	val name: String,
	val price: Int
) {

	constructor(offer: AssetOffer, ids: PlayerIds) : this(
		offer.id,
		ids.of(offer.sellerEmail),
		ids.of(offer.buyerEmail),
		when (offer.asset) {
			is OfferedAsset.WarehouseAt -> "WAREHOUSE"
			is OfferedAsset.FactoryOf -> "FACTORY"
			is OfferedAsset.ShipNamed -> "SHIP"
		},
		offer.asset.displayName(),
		offer.price
	)
}

/** `{ playerId, amount }`: money sent to another player (D44). */
data class SendMoneyRequestDto(val playerId: String? = null, val amount: BigDecimal? = null) {

	/** The amount as a whole number, or null when it isn't one, so the domain refuses it with its own message. */
	fun wholeAmount(): Int? = amount?.let { runCatching { it.intValueExact() }.getOrNull() }
}
