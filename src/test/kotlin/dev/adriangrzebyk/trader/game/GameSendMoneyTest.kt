package dev.adriangrzebyk.trader.game

import dev.adriangrzebyk.trader.game.OpportunityGame.Companion.ADA
import dev.adriangrzebyk.trader.game.OpportunityGame.Companion.GRACE
import dev.adriangrzebyk.trader.game.OpportunityGame.Companion.KIM
import dev.adriangrzebyk.trader.game.control.FineOwed
import dev.adriangrzebyk.trader.game.ledger.MoneyMovement
import dev.adriangrzebyk.trader.game.loan.Loan
import dev.adriangrzebyk.trader.game.loan.LoanTerm
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

// D44: a player sends money to another, for reasons of their own; only the two of them see it.
class GameSendMoneyTest {

	private val fixture = OpportunityGame()
	private val bidding = fixture.started

	@Test
	fun shouldMoveTheMoneyAndTellOnlyTheTwoOfThem() {
		val sent = bidding.sendMoney(ADA, GRACE, 120)

		assertThat(fixture.playerOf(sent, ADA).money).isEqualTo(180)
		assertThat(fixture.playerOf(sent, GRACE).money).isEqualTo(420)
		assertThat(fixture.playerOf(sent, ADA).ledger.newestFirst().first()).isEqualTo(MoneyMovement(1, "Sent to Vega Lines", -120))
		assertThat(fixture.playerOf(sent, GRACE).ledger.newestFirst().first()).isEqualTo(MoneyMovement(1, "Received from Orion Freight", 120))
		assertThat(fixture.playerOf(sent, KIM)).isEqualTo(fixture.playerOf(bidding, KIM))
		assertThat(sent.log).isEqualTo(bidding.log)
	}

	@Test
	fun shouldBePossibleInAnyPhase() {
		assertThat(fixture.playerOf(fixture.trading.sendMoney(ADA, GRACE, 1), GRACE).money).isEqualTo(301)
		assertThat(fixture.playerOf(fixture.opportunity.sendMoney(ADA, GRACE, 1), GRACE).money).isEqualTo(301)
	}

	@Test
	fun shouldRefuseAnAmountThatIsNoneOrMoreThanTheyHave() {
		listOf(null, 0, -5).forEach { amount ->
			assertThatThrownBy { bidding.sendMoney(ADA, GRACE, amount) }.hasMessage("Enter a whole number of HT, 1 or more.")
		}
		assertThatThrownBy { bidding.sendMoney(ADA, GRACE, 301) }.hasMessage("You have 300 HT.")
	}

	@Test
	fun shouldRefuseAnyoneButAnotherPlayerStillInTheGame() {
		val graceOut = fixture.with(bidding, GRACE) { it.copy(eliminated = true) }

		listOf(ADA, null, "stranger@example.com").forEach { to ->
			assertThatThrownBy { bidding.sendMoney(ADA, to, 10) }.hasMessage("Choose another player to send money to.")
		}
		assertThatThrownBy { graceOut.sendMoney(ADA, GRACE, 10) }.hasMessage("Choose another player to send money to.")
	}

	@Test
	fun shouldKeepAnInitiativeBidCoveredUntilItIsPaid() {
		val bid = bidding.placeInitiativeBid(ADA, 100)

		assertThatThrownBy { bid.sendMoney(ADA, GRACE, 201) }
			.hasMessage("You have 300 HT and bid 100 HT for initiative: you can send 200 HT.")
		assertThat(fixture.playerOf(bid.sendMoney(ADA, GRACE, 200), ADA).money).isEqualTo(100)
		val paid = bid.advancePhase(FakeDice(2, 1, 3))
		assertThat(fixture.playerOf(paid.sendMoney(ADA, GRACE, 200), ADA).money).isEqualTo(0)
	}

	@Test
	fun shouldKeepALoanFallingDueThisInvestmentCovered() {
		val investing = fixture.opportunity.advancePhase(FakeDice())
		val due = fixture.with(investing, ADA) { it.copy(loan = Loan(100, 4, -3, LoanTerm.FOUR)) }

		assertThatThrownBy { due.sendMoney(ADA, GRACE, 250) }.isInstanceOf(InvalidInvestmentException::class.java)
			.hasMessageContaining("falls due this Investment: you can't spend below it. You'd have 50 HT.")
	}

	@Test
	fun shouldWaitForAFineToBePaidButLetOthersHelp() {
		val fined = bidding.copy(turn = bidding.turn!!.copy(phase = TurnPhase.CONTROL, fineOwed = FineOwed(ADA, 400)))

		assertThatThrownBy { fined.sendMoney(ADA, GRACE, 10) }.hasMessage("Pay your fine before you send money.")
		assertThat(fixture.playerOf(fined.sendMoney(GRACE, ADA, 100), ADA).money).isEqualTo(400)
	}
}
