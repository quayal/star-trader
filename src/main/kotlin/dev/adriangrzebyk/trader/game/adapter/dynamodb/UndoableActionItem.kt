package dev.adriangrzebyk.trader.game.adapter.dynamodb

import dev.adriangrzebyk.trader.game.undo.UndoableAction
import software.amazon.awssdk.services.dynamodb.model.AttributeValue

/** An [UndoableAction] (D41) as the attribute map nested in its turn's item (engineering standards §12). */
internal class UndoableActionItem(val attributes: Map<String, AttributeValue>) {

	constructor(action: UndoableAction) : this(
		mapOf(
			ID to number(action.id),
			PLAYER to AttributeValue.fromS(action.playerEmail),
			LABEL to AttributeValue.fromS(action.label),
			CHANGE to AttributeValue.fromM(PlayerChangeItem(action.change).attributes)
		) + listOfNotNull(
			action.announced?.let { ANNOUNCED to AttributeValue.fromS(it) },
			action.tipOffSlot?.let { TIP_OFF_SLOT to number(it) }
		)
	)

	fun toUndoableAction(): UndoableAction = UndoableAction(
		id = attributes.attribute(ID).n().toInt(),
		playerEmail = attributes.attribute(PLAYER).s(),
		label = attributes.attribute(LABEL).s(),
		announced = attributes[ANNOUNCED]?.s(),
		tipOffSlot = attributes[TIP_OFF_SLOT]?.n()?.toInt(),
		change = PlayerChangeItem(attributes.attribute(CHANGE).m()).toPlayerChange()
	)

	private companion object {
		const val ID = "id"
		const val PLAYER = "player"
		const val LABEL = "label"
		const val ANNOUNCED = "announced"
		const val TIP_OFF_SLOT = "tipOffSlot"
		const val CHANGE = "change"
	}
}
