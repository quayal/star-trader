package dev.adriangrzebyk.trader.game.control

import dev.adriangrzebyk.trader.game.InvalidGameOperationException

/**
 * A reputation-control fine (R129) of [amount] HT that [email]'s cash didn't cover (D39): Control waits while they sell
 * what they choose, then pay it. The fine was public already, so this is too.
 */
data class FineOwed(val email: String, val amount: Int) {

	/** Whether it's [email]'s fine. */
	fun isOwedBy(email: String): Boolean = this.email == email

	/** Refuses anyone but the fined player paying it. */
	fun requireOwedBy(email: String) {
		if (!isOwedBy(email)) {
			throw InvalidGameOperationException("You have no fine to pay.")
		}
	}
}
