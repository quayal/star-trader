package dev.adriangrzebyk.trader.game.loan

/**
 * What settling a debt from cash came to (R94, R129; D39): [collected] HT paid, private to the payer (R29), and
 * [writtenOff] HT that nothing was left to cover. The game never sells anything for the player: they sold what they
 * chose before it was settled.
 */
data class LoanCollection(val collected: Int, val writtenOff: Int) {

	/** Whether some of it couldn't be paid, which is when the public log says so, without amounts. */
	fun wasWrittenOff(): Boolean = writtenOff > 0

	/** The public line for a loan (R94): "Vega Lines's loan fell due and couldn't be paid in full; …"; null when paid. */
	fun logText(corporation: String): String? =
		"$corporation's loan fell due and couldn't be paid in full; the rest is written off.".takeIf { wasWrittenOff() }

	/** The public line for a fine (R129), as [logText]; null when paid in full. */
	fun fineLogText(corporation: String): String? =
		"$corporation couldn't pay its fine in full; the rest is written off.".takeIf { wasWrittenOff() }
}
