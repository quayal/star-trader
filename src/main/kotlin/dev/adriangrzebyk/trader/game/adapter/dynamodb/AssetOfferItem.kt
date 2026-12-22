package dev.adriangrzebyk.trader.game.adapter.dynamodb

import dev.adriangrzebyk.trader.game.sale.AssetOffer
import software.amazon.awssdk.services.dynamodb.model.AttributeValue

/** An [AssetOffer] (D39) as the attribute map nested in its turn's item (engineering standards §12). */
internal class AssetOfferItem(val attributes: Map<String, AttributeValue>) {

	constructor(offer: AssetOffer) : this(
		mapOf(
			ID to number(offer.id),
			SELLER to AttributeValue.fromS(offer.sellerEmail),
			BUYER to AttributeValue.fromS(offer.buyerEmail),
			PRICE to number(offer.price)
		) + OfferedAssetItem(offer.asset).attributes
	)

	fun toAssetOffer(): AssetOffer = AssetOffer(
		id = attributes.attribute(ID).n().toInt(),
		sellerEmail = attributes.attribute(SELLER).s(),
		buyerEmail = attributes.attribute(BUYER).s(),
		asset = OfferedAssetItem(attributes).toOfferedAsset(),
		price = attributes.attribute(PRICE).n().toInt()
	)

	private companion object {
		const val ID = "id"
		const val SELLER = "seller"
		const val BUYER = "buyer"
		const val PRICE = "price"
	}
}
