package dev.adriangrzebyk.trader.game.adapter.dynamodb

import dev.adriangrzebyk.trader.board.Goods
import dev.adriangrzebyk.trader.board.StarSystem
import dev.adriangrzebyk.trader.game.sale.OfferedAsset
import software.amazon.awssdk.services.dynamodb.model.AttributeValue

/** An [OfferedAsset] (D39) as attributes merged into its offer's map (engineering standards §12). */
internal class OfferedAssetItem(val attributes: Map<String, AttributeValue>) {

	constructor(asset: OfferedAsset) : this(
		when (asset) {
			is OfferedAsset.WarehouseAt -> mapOf(KIND to AttributeValue.fromS(WAREHOUSE), SYSTEM to AttributeValue.fromS(asset.system.name))
			is OfferedAsset.FactoryOf -> mapOf(
				KIND to AttributeValue.fromS(FACTORY),
				SYSTEM to AttributeValue.fromS(asset.system.name),
				GOODS to AttributeValue.fromS(asset.goods.name)
			)
			is OfferedAsset.ShipNamed -> mapOf(KIND to AttributeValue.fromS(SHIP_KIND), SHIP to AttributeValue.fromS(asset.name))
		}
	)

	fun toOfferedAsset(): OfferedAsset = when (attributes.attribute(KIND).s()) {
		WAREHOUSE -> OfferedAsset.WarehouseAt(StarSystem.valueOf(attributes.attribute(SYSTEM).s()))
		FACTORY -> OfferedAsset.FactoryOf(StarSystem.valueOf(attributes.attribute(SYSTEM).s()), Goods.valueOf(attributes.attribute(GOODS).s()))
		else -> OfferedAsset.ShipNamed(attributes.attribute(SHIP).s())
	}

	private companion object {
		const val KIND = "kind"
		const val SYSTEM = "system"
		const val GOODS = "goods"
		const val SHIP = "ship"
		const val WAREHOUSE = "WAREHOUSE"
		const val FACTORY = "FACTORY"
		const val SHIP_KIND = "SHIP"
	}
}
