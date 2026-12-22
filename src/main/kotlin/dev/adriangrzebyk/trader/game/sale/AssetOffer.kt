package dev.adriangrzebyk.trader.game.sale

import dev.adriangrzebyk.trader.game.InvalidGameOperationException

/**
 * [sellerEmail]'s offer of [asset] to [buyerEmail] for [price] HT (D39), open until the buyer answers, the seller withdraws
 * it, or the phase it was made in closes. Private to the two of them (R29) until it's accepted, when the sale is logged
 * without the price.
 */
data class AssetOffer(val id: Int, val sellerEmail: String, val buyerEmail: String, val asset: OfferedAsset, val price: Int) {

	init {
		require(price >= MIN_PRICE) { "An offer asks at least $MIN_PRICE HT." }
	}

	/** Whether [email] may see or answer it: its seller or its buyer. */
	fun concerns(email: String): Boolean = sellerEmail == email || buyerEmail == email

	/** This offer as offer [id] of its turn. */
	fun withId(id: Int): AssetOffer = copy(id = id)

	/** Whether it offers the same thing as [other], from the same seller: a new one replaces it. */
	fun sameAssetAs(other: AssetOffer): Boolean = sellerEmail == other.sellerEmail && asset == other.asset

	/** Refuses anyone but its buyer answering it. */
	fun requireBuyer(email: String) {
		if (buyerEmail != email) {
			throw InvalidGameOperationException("This offer isn't for you.")
		}
	}

	/** Refuses anyone but its seller withdrawing it. */
	fun requireSeller(email: String) {
		if (sellerEmail != email) {
			throw InvalidGameOperationException("Only the seller can withdraw this offer.")
		}
	}

	/** The public line once it's bought, without the price (R29): "Ann Freight sold Wayfarer to Gus Haulers". */
	fun soldLog(seller: String, buyer: String): String = "$seller sold ${asset.displayName()} to $buyer"

	companion object {
		/** The least an offer may ask (D39): something has to change hands. */
		const val MIN_PRICE = 1
	}
}
