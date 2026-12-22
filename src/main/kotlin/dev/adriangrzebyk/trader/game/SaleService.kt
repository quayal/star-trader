package dev.adriangrzebyk.trader.game

import dev.adriangrzebyk.trader.game.sale.OfferedAsset

/** Selling between players and settling a fine by the seller's own choices (D39), each inside [GameStore.update] (A04). */
class SaleService(private val gameStore: GameStore, private val dice: Dice) {

	/** [callerEmail] offers [asset] to [buyerEmail] for [price] HT. */
	fun offerAsset(gameId: String, callerEmail: String, asset: OfferedAsset?, buyerEmail: String?, price: Int?): Game =
		gameStore.update(gameId) { it.offerAsset(callerEmail, asset, buyerEmail, price) }

	/** [callerEmail] accepts or declines the offer [offerId] made to them, once even when pressed twice. */
	fun answerAssetOffer(gameId: String, callerEmail: String, offerId: Int, accept: Boolean): Game =
		gameStore.update(gameId) { it.answerAssetOffer(callerEmail, offerId, accept) }

	/** [callerEmail] withdraws their offer [offerId]. */
	fun withdrawAssetOffer(gameId: String, callerEmail: String, offerId: Int): Game =
		gameStore.update(gameId) { it.withdrawAssetOffer(callerEmail, offerId) }

	/** [callerEmail] pays the fine Control waits for; Control then goes on with [dice]. */
	fun payFine(gameId: String, callerEmail: String): Game = gameStore.update(gameId) { it.payFine(callerEmail, dice) }
}
