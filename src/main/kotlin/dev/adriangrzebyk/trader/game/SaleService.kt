package dev.adriangrzebyk.trader.game

import dev.adriangrzebyk.trader.game.sale.OfferedAsset

/** Selling and sending money between players (D44), and settling a fine by the seller's own choices (D39), each inside [GameStore.update] (A04). */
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

	/** [callerEmail] sends [amount] HT to [recipientEmail] (D44). */
	fun sendMoney(gameId: String, callerEmail: String, recipientEmail: String?, amount: Int?): Game =
		gameStore.update(gameId) { it.sendMoney(callerEmail, recipientEmail, amount) }

	/** [callerEmail] pays the fine Control waits for; Control then goes on with [dice]. */
	fun payFine(gameId: String, callerEmail: String): Game = gameStore.update(gameId) { it.payFine(callerEmail, dice) }
}
