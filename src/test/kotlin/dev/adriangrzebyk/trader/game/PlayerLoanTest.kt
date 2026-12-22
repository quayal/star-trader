package dev.adriangrzebyk.trader.game

import dev.adriangrzebyk.trader.board.Goods
import dev.adriangrzebyk.trader.board.StarSystem.MU_HERCULIS
import dev.adriangrzebyk.trader.board.StarSystem.TAU_CETI
import dev.adriangrzebyk.trader.game.loan.Loan
import dev.adriangrzebyk.trader.game.loan.LoanTerm
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

// R90–R96: a player's loan, its collection, final money and selling factory units.
class PlayerLoanTest {

	private val prices = MarketPrices.board()

	/** What a unit of the Tau Ceti ISO factory sells for (R96): 5 × the board price there. */
	private val isoUnit = 5 * prices.priceOf(MarketGood(TAU_CETI, Goods.ISO))

	/** 300 HT, two starting ships (sale value 26 HT each: half of the Clarinet's 40 + 4 Cargo, Light weapons, Safe jump). */
	private val player = Player.newcomer("ada@example.com", "Ada", "Orion Freight").startWith(
		300,
		listOf(emptyShip("Wayfarer", TAU_CETI, ShipLocation.PORT), emptyShip("Lantern", MU_HERCULIS, ShipLocation.PORT)),
		0
	)

	@Test
	fun shouldCapTheLoanAtShipsWarehouseBlocksAndCash() {
		// R90: 100 × 2 ships + 20 × 3 blocks + 300 cash
		val withBlocks = player.copy(warehouses = listOf(Warehouse(TAU_CETI, 2, emptyMap()), Warehouse(MU_HERCULIS, 1, emptyMap())))

		assertThat(withBlocks.borrowingCap()).isEqualTo(560)
	}

	@Test
	fun shouldPayTheLoanInAtOnceAndFixItsInterest() {
		val borrowed = player.takeLoan(300, LoanTerm.FOUR, 2)

		assertThat(borrowed.money).isEqualTo(600)
		assertThat(borrowed.loan).isEqualTo(Loan(300, 14, 2, LoanTerm.FOUR))
	}

	@Test
	fun shouldRefuseALoanAboveTheCapAWhileOneIsOpenOrWithoutATerm() {
		assertThatThrownBy { player.takeLoan(501, LoanTerm.FOUR, 1) }
			.isInstanceOf(InvalidInvestmentException::class.java)
			.hasMessage("You can borrow at most 500 HT.")
		assertThatThrownBy { player.takeLoan(100, LoanTerm.FOUR, 1).takeLoan(10, LoanTerm.EIGHT, 1) }
			.hasMessage("You already have a loan; repay it before taking another.")
		assertThatThrownBy { player.takeLoan(100, null, 1) }.hasMessage("Choose a term of 4 or 8 turns.")
		assertThatThrownBy { player.takeLoan(0, LoanTerm.FOUR, 1) }.hasMessage("Enter a whole number of HT, 1 or more.")
	}

	@Test
	fun shouldPayInterestOnlyWhileItsDueAndAffordable() {
		// R92
		val borrowed = player.takeLoan(300, LoanTerm.FOUR, 1)

		assertThatThrownBy { borrowed.payInterest(1) }.hasMessage("No interest is due this turn.")
		assertThat(borrowed.payInterest(2).money).isEqualTo(586)
		assertThatThrownBy { borrowed.copy(money = 9).payInterest(2) }
			.isInstanceOf(InvalidInvestmentException::class.java)
			.hasMessage("Interest is 14 HT; you have 9 HT.")
	}

	@Test
	fun shouldRepayTheWholeLoanWithAnyUnpaidInterest() {
		// R93
		val borrowed = player.takeLoan(300, LoanTerm.FOUR, 1)

		val repaid = borrowed.repayLoan(interestUnpaid = true)

		assertThat(repaid.loan).isNull()
		assertThat(repaid.money).isEqualTo(600 - 314)
		assertThatThrownBy { borrowed.copy(money = 299).repayLoan(false) }.hasMessage("Repaying costs 300 HT; you have 299 HT.")
	}

	@Test
	fun shouldLoseFourReputationAndOweTheInterestWhenItGoesUnpaid() {
		// R92, R86
		val penalized = player.takeLoan(300, LoanTerm.FOUR, 1).withUnpaidInterest()

		assertThat(penalized.player.reputation.value).isEqualTo(16)
		assertThat(penalized.player.loan!!.amount).isEqualTo(314)
		assertThat(penalized.lines).containsExactly("Orion Freight's reputation: −4 for unpaid loan interest → 16")
	}

	@Test
	fun shouldCollectFromCashWhenItCoversTheLoan() {
		// R94-1
		val (collected, collection) = player.takeLoan(200, LoanTerm.FOUR, 1).collectLoan()

		assertThat(collected.money).isEqualTo(300)
		assertThat(collected.loan).isNull()
		assertThat(collection.wasWrittenOff()).isFalse()
		assertThat(collection.logText("Orion Freight")).isNull()
	}

	@Test
	fun shouldTakeOnlyCashAndWriteOffTheRest() {
		// D39: nothing is seized; the player chose what to sell before the loan fell due
		val owing = player.copy(money = 40, factories = listOf(Factory(TAU_CETI, Goods.ISO, 3, 0)), loan = Loan(500, 25, 1, LoanTerm.FOUR))

		val (collected, collection) = owing.collectLoan()

		assertThat(collection.collected).isEqualTo(40)
		assertThat(collection.writtenOff).isEqualTo(460)
		assertThat(collected.money).isZero()
		assertThat(collected.loan).isNull()
		assertThat(collected.ships).hasSize(2)
		assertThat(collected.factories).hasSize(1)
		assertThat(collection.logText("Orion Freight"))
			.isEqualTo("Orion Freight's loan fell due and couldn't be paid in full; the rest is written off.")
	}

	@Test
	fun shouldOweTheLoanAndUnpaidInterestOnlyInTheTurnItFallsDue() {
		// R94, D39: taken in turn 1 for 4 turns, it falls due in turn 5, with that turn's interest unless paid
		val borrowed = player.takeLoan(200, LoanTerm.FOUR, 1)

		assertThat(borrowed.loanOwedIn(4, false)).isNull()
		assertThat(borrowed.loanOwedIn(5, true)).isEqualTo(200)
		assertThat(borrowed.loanOwedIn(5, false)).isEqualTo(200 + borrowed.loan!!.interest)
	}

	@Test
	fun shouldRefuseDoneWhileShortOfALoanDueUnlessNothingIsLeftToSell() {
		val owing = player.copy(money = 40)

		assertThatThrownBy { owing.checkLoanCovered(100) }
			.hasMessage("Your loan of 100 HT falls due this Investment and you have 40 HT. ${Player.SELL_FIRST}")
		owing.copy(ships = emptyList()).checkLoanCovered(100)
		owing.checkLoanCovered(null)
		player.checkLoanCovered(100)
	}

	@Test
	fun shouldRefuseSpendingBelowALoanDueButNotEarning() {
		val after = player.copy(money = 90)

		assertThatThrownBy { after.checkSpendingAllowed(300, 100) }
			.hasMessage("Your loan of 100 HT falls due this Investment: you can't spend below it. You'd have 90 HT.")
		after.checkSpendingAllowed(300, 50)
		after.checkSpendingAllowed(80, 100)
		after.checkSpendingAllowed(300, null)
	}

	@Test
	fun shouldPayAFineFromCashOnceShortOnlyWhenNothingIsLeftToSell() {
		// R129, D39
		assertThatThrownBy { player.copy(money = 40).payFine(100) }.hasMessage("Your fine is 100 HT and you have 40 HT. ${Player.SELL_FIRST}")

		val (paid, settled) = player.copy(money = 40, ships = emptyList()).payFine(100)

		assertThat(paid.money).isZero()
		assertThat(settled.writtenOff).isEqualTo(60)
		assertThat(settled.fineLogText("Orion Freight")).isEqualTo("Orion Freight couldn't pay its fine in full; the rest is written off.")
	}

	@Test
	fun shouldSubtractAnOpenLoanFromFinalMoney() {
		// R95: it can be negative
		assertThat(player.copy(loan = Loan(250, 12, 1, LoanTerm.FOUR)).finalMoney()).isEqualTo(50)
		assertThat(player.copy(money = 10, loan = Loan(250, 12, 1, LoanTerm.FOUR)).finalMoney()).isEqualTo(-240)
		assertThat(player.finalMoney()).isEqualTo(300)
	}

	@Test
	fun shouldSellFactoryUnitsForFiveTimesTheLocalPriceAndRemoveAnEmptiedFactory() {
		// R96: a unit sells for 5 × Tau Ceti's ISO price
		val owner = player.copy(factories = listOf(Factory(TAU_CETI, Goods.ISO, 3, 1)))

		val sold = owner.sellFactoryUnits(TAU_CETI, Goods.ISO, 2, prices)

		assertThat(sold.money).isEqualTo(300 + 2 * isoUnit)
		assertThat(sold.factories).containsExactly(Factory(TAU_CETI, Goods.ISO, 1, 1))
		assertThat(sold.sellFactoryUnits(TAU_CETI, Goods.ISO, 1, prices).factories).isEmpty()
		assertThatThrownBy { owner.sellFactoryUnits(TAU_CETI, Goods.ISO, 4, prices) }.hasMessage("Enter a whole number of units from 1 to 3.")
		assertThatThrownBy { owner.sellFactoryUnits(MU_HERCULIS, Goods.CHIPS, 1, prices) }.hasMessage("You have no CHIPS factory at Mu Herculis.")
	}
}
