package dev.adriangrzebyk.trader.game.adapter.dynamodb

import dev.adriangrzebyk.trader.game.undo.Change
import dev.adriangrzebyk.trader.game.undo.PlayerChange
import software.amazon.awssdk.services.dynamodb.model.AttributeValue

/** A [PlayerChange] (D41) as the attribute map nested in its action's item (engineering standards §12). */
internal class PlayerChangeItem(val attributes: Map<String, AttributeValue>) {

	constructor(change: PlayerChange) : this(
		mapOf(
			MONEY to number(change.money),
			REPUTATION to number(change.reputation),
			SHIPS to changes(change.ships) { ShipItem(it).attributes },
			WAREHOUSES to changes(change.warehouses) { WarehouseItem(it).attributes },
			FACTORIES to changes(change.factories) { FactoryItem(it).attributes },
			PASSENGER_GROUPS to changes(change.passengerGroups) { PassengerGroupItem(it).attributes }
		) + listOfNotNull(change.loanTaken?.let { LOAN_TAKEN to AttributeValue.fromM(LoanItem(it).attributes) })
	)

	fun toPlayerChange(): PlayerChange = PlayerChange(
		money = attributes.attribute(MONEY).n().toInt(),
		reputation = attributes.attribute(REPUTATION).n().toInt(),
		ships = toChanges(SHIPS) { ShipItem(it).toShip() },
		warehouses = toChanges(WAREHOUSES) { WarehouseItem(it).toWarehouse() },
		factories = toChanges(FACTORIES) { FactoryItem(it).toFactory() },
		passengerGroups = toChanges(PASSENGER_GROUPS) { PassengerGroupItem(it).toPassengerGroup() },
		loanTaken = attributes[LOAN_TAKEN]?.m()?.let { LoanItem(it).toLoan() }
	)

	private fun <T : Any> toChanges(name: String, read: (Map<String, AttributeValue>) -> T): List<Change<T>> =
		attributes.attribute(name).l().map { Change(it.m()[BEFORE]?.m()?.let(read), read(it.m().attribute(AFTER).m())) }

	private companion object {
		const val MONEY = "money"
		const val REPUTATION = "reputation"
		const val SHIPS = "ships"
		const val WAREHOUSES = "warehouses"
		const val FACTORIES = "factories"
		const val PASSENGER_GROUPS = "passengerGroups"
		const val LOAN_TAKEN = "loanTaken"
		const val BEFORE = "before"
		const val AFTER = "after"

		fun <T : Any> changes(changes: List<Change<T>>, write: (T) -> Map<String, AttributeValue>): AttributeValue = AttributeValue.fromL(
			changes.map { change ->
				AttributeValue.fromM(
					mapOf(AFTER to AttributeValue.fromM(write(change.after))) +
						listOfNotNull(change.before?.let { BEFORE to AttributeValue.fromM(write(it)) })
				)
			}
		)
	}
}
