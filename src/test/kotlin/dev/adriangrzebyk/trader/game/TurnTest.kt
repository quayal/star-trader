package dev.adriangrzebyk.trader.game

import dev.adriangrzebyk.trader.board.Goods
import dev.adriangrzebyk.trader.board.OfferType
import dev.adriangrzebyk.trader.board.StarSystem
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class TurnTest {

	/** Enough 2d6 rolls for every good on the board to resolve (R36), all 7. */
	private fun dice() = FakeDice.twoD6(*IntArray(MarketGood.everyOnBoard().size) { 7 })

	private val shipJumps = Turn.bidding(1).copy(phase = TurnPhase.INITIATIVE, initiative = listOf("a", "b", "c"))

	private val opportunity = Turn.bidding(1).copy(phase = TurnPhase.TRADING).endTrading()

	private val investment = opportunity.toInvestment()

	@Test
	fun shouldListThePhasesInTurnOrder() {
		// E06-S01-5: the enum's order is the one place the phase list lives
		assertThat(TurnPhase.entries)
			.containsExactly(
				TurnPhase.BIDDING,
				TurnPhase.INITIATIVE,
				TurnPhase.NEWS,
				TurnPhase.JUMPS,
				TurnPhase.TRADING,
				TurnPhase.OPPORTUNITY,
				TurnPhase.INVESTMENT,
				TurnPhase.CONTROL
			)
		assertThat(TurnPhase.TRADING.next()).isEqualTo(TurnPhase.OPPORTUNITY)
		assertThat(TurnPhase.OPPORTUNITY.next()).isEqualTo(TurnPhase.INVESTMENT)
		assertThat(TurnPhase.INVESTMENT.next()).isEqualTo(TurnPhase.CONTROL)
		assertThat(TurnPhase.CONTROL.next()).isNull()
	}

	@Test
	fun shouldKeepOffersSecretUntilTradingStarts() {
		// R17: every offer of the turn becomes public once Trading starts, and stays public through Investment
		val offer = Offer("a", StarSystem.TAU_CETI, Goods.POLY, OfferType.BUY, 8)
		val bidding = Turn.bidding(1).copy(offers = listOf(offer))

		assertThat(bidding.publicOffers()).isEmpty()
		assertThat(bidding.copy(phase = TurnPhase.JUMPS).publicOffers()).isEmpty()
		assertThat(bidding.copy(phase = TurnPhase.TRADING).publicOffers()).containsExactly(offer)
		assertThat(bidding.copy(phase = TurnPhase.INVESTMENT).publicOffers()).containsExactly(offer)
	}

	@Test
	fun shouldMoveFromTradingToOpportunityThenToInvestmentWithNobodyDone() {
		assertThat(opportunity.phase).isEqualTo(TurnPhase.OPPORTUNITY)
		assertThat(investment.phase).isEqualTo(TurnPhase.INVESTMENT)
		assertThat(investment.doneInvesting).isEmpty()
	}

	@Test
	fun shouldRecordAPlayerDoneInvestingOnlyOnce() {
		val once = investment.signalDoneInvesting("a")

		assertThat(once.doneInvesting).containsExactly("a")
		assertThat(once.signalDoneInvesting("a")).isEqualTo(once)
		assertThat(once.signalDoneInvesting("b").doneInvesting).containsExactly("a", "b")
	}

	@Test
	fun shouldStartOpportunityWithNobodyCollected() {
		assertThat(opportunity.collected).isEmpty()
		assertThat(opportunity.isCollecting("a")).isTrue()
	}

	@Test
	fun shouldRecordACollectOnlyOnce() {
		// E06-S03-5, A04
		val once = opportunity.collectedBy("a")

		assertThat(once.collected).containsExactly("a")
		assertThat(once.hasCollected("a")).isTrue()
		assertThat(once.isCollecting("a")).isFalse()
		assertThat(once.isCollecting("b")).isTrue()
		assertThatThrownBy { once.collectedBy("a") }
			.isInstanceOf(InvalidGameOperationException::class.java)
			.hasMessage("You have already collected your output.")
	}

	@Test
	fun shouldBeCollectingOnlyInOpportunity() {
		// R102: Collect moved from Investment into Opportunity
		assertThat(Turn.bidding(1).isCollecting("a")).isFalse()
		assertThat(investment.isCollecting("a")).isFalse()
		assertThatThrownBy { Turn.bidding(1).collectedBy("a") }
			.isInstanceOf(InvalidGameOperationException::class.java)
			.hasMessage("Opportunity isn't open.")
	}

	@Test
	fun shouldKnowWhenEveryoneIsDoneInvesting() {
		val one = investment.signalDoneInvesting("a")

		assertThat(one.everyoneDoneInvesting(listOf("a", "b"))).isFalse()
		assertThat(one.signalDoneInvesting("b").everyoneDoneInvesting(listOf("a", "b"))).isTrue()
	}

	@Test
	fun shouldRefuseDoneInvestingOutsideInvestment() {
		listOf(Turn.bidding(1), shipJumps, shipJumps.toTrading()).forEach { turn ->
			assertThatThrownBy { turn.signalDoneInvesting("a") }
				.isInstanceOf(InvalidGameOperationException::class.java)
				.hasMessage("Investment isn't open.")
		}
	}

	@Test
	fun shouldRefuseJumpsOnceInvestmentHasStartedAndBeforeNewsHasEnded() {
		assertThatThrownBy { investment.requireJumps() }.isInstanceOf(PhaseClosedException::class.java)
		assertThatThrownBy { shipJumps.requireJumps() }.hasMessage("Jumps hasn't started.")
	}

	@Test
	fun shouldOpenNewsOnceTheTurnOrderIsSetAndJumpsOnceEveryoneIsDoneWithIt() {
		// R109: Initiative → News → Jumps
		val news = shipJumps.pickPlace("a", 1).pickPlace("b", 2).toNews()

		assertThat(news.phase).isEqualTo(TurnPhase.NEWS)
		assertThat(news.signalDoneNews("a").signalDoneNews("a").everyoneDoneWithNews(listOf("a", "b"))).isFalse()
		assertThat(news.signalDoneNews("a").signalDoneNews("b").everyoneDoneWithNews(listOf("a", "b"))).isTrue()
		assertThatThrownBy { shipJumps.signalDoneNews("a") }.hasMessage("News hasn't started.")
	}

	@Test
	fun shouldRefuseASecondOfferOnTheSameGoodAndSystem() {
		// R33
		val turn = Turn.bidding(1).placeOffer(Offer("ada@example.com", StarSystem.TAU_CETI, Goods.POLY, OfferType.BUY, 8))

		assertThatThrownBy { turn.placeOffer(Offer("ada@example.com", StarSystem.TAU_CETI, Goods.POLY, OfferType.SELL, 9)) }
			.isInstanceOf(InvalidOfferException::class.java)
			.hasMessage("You already have an offer on POLY at Tau Ceti this turn.")
	}

	@Test
	fun shouldRefuseABidOnceBiddingHasClosed() {
		assertThatThrownBy { shipJumps.placeBid(InitiativeBid("ada@example.com", 10)) }.isInstanceOf(PhaseClosedException::class.java)
	}

	@Test
	fun shouldReplaceAnEarlierBid() {
		val turn = Turn.bidding(1).placeBid(InitiativeBid("ada@example.com", 10)).placeBid(InitiativeBid("ada@example.com", 25))

		assertThat(turn.bids).containsExactly(InitiativeBid("ada@example.com", 25))
	}

	@Test
	fun shouldGiveTheLastPlaceToTheLastPlayerWithoutAsking() {
		// S01-6
		val turn = shipJumps.pickPlace("a", 2).pickPlace("b", 3)

		assertThat(turn.turnOrder()).containsExactly("c", "a", "b")
		assertThat(turn.picker()).isNull()
	}

	@Test
	fun shouldRefuseAPlaceThatIsTaken() {
		assertThatThrownBy { shipJumps.pickPlace("a", 2).pickPlace("b", 2) }.isInstanceOf(InvalidPlaceException::class.java)
	}

	@Test
	fun shouldMoveToTradingWhenTheLastJumpSlotEnds() {
		// S02-8
		val ordered = shipJumps.pickPlace("a", 1).pickPlace("b", 2).toNews().toJumps()

		val turn = ordered.endJumpSlot("a").endJumpSlot("b").endJumpSlot("c")

		assertThat(turn.phase).isEqualTo(TurnPhase.TRADING)
	}

	@Test
	fun shouldWaitForTheJumpedShipToLand() {
		val ship = emptyShip("Wayfarer", StarSystem.TAU_CETI, ShipLocation.PORT)
		val turn = shipJumps.recordJump(ship)

		assertThat(turn.hasJumped(ship)).isTrue()
		assertThatThrownBy { turn.refuseWhileAShipWaitsToLand() }.hasMessage("Choose where Wayfarer ends up first.")
		assertThatThrownBy { turn.landed().shipWaitingToLand() }.hasMessage("No ship is waiting to land.")
	}

	@Test
	fun shouldQueueEveryGoodAtEverySystemWhenTradingStarts() {
		// R36, S01-2: by system in map order, then good
		val turn = shipJumps.toTrading()

		assertThat(turn.tradingQueue).hasSize(18)
		assertThat(turn.tradingQueue.take(4)).containsExactly(
			MarketGood(StarSystem.GAMMA_LEPORIS, Goods.POLY),
			MarketGood(StarSystem.TAU_CETI, Goods.ISO),
			MarketGood(StarSystem.TAU_CETI, Goods.POLY),
			MarketGood(StarSystem.EPSILON_ERIDANI, Goods.CHIPS)
		)
		assertThat(turn.tradingQueue.last()).isEqualTo(MarketGood(StarSystem.SIGMA_DRACONIS, Goods.POLY))
		assertThat(turn.resolvedGoods).isEmpty()
		assertThat(Turn.bidding(1).tradingQueue).isEmpty()
	}

	@Test
	fun shouldResolveTheGoodsInQueueOrder() {
		// R25
		val trading = shipJumps.toTrading()

		val turn = resolving(resolving(trading, null, dice()), null, dice())

		assertThat(turn.resolvedGoods).containsExactlyElementsOf(trading.tradingQueue.take(2))
		assertThat(turn.tradingQueue).containsExactlyElementsOf(trading.tradingQueue.drop(2))
		assertThat(turn.nextGood()).isEqualTo(trading.tradingQueue[2])
	}

	@Test
	fun shouldRefuseToResolveOnceEveryGoodHasResolved() {
		val trading = shipJumps.toTrading()
		val done = trading.tradingQueue.fold(trading) { turn, _ -> resolving(turn, null, dice()) }

		assertThatThrownBy { resolving(done, null, dice()) }.isInstanceOf(InvalidGameOperationException::class.java)
			.hasMessage("Every good has been resolved.")
	}

	@Test
	fun shouldResolveTheGoodsInTheNewOrderAfterAReorder() {
		// R25, S01-3
		val trading = shipJumps.toTrading()
		val reversed = trading.tradingQueue.reversed()

		val turn = resolving(trading.reorderQueue(reversed), null, dice())

		assertThat(turn.resolvedGoods).containsExactly(reversed.first())
		assertThat(turn.tradingQueue).containsExactlyElementsOf(reversed.drop(1))
	}

	@Test
	fun shouldRefuseAnOrderThatDoesNotHoldExactlyTheRemainingGoods() {
		// A04: an order sent before a good resolved is stale
		val trading = shipJumps.toTrading()
		val resolved = resolving(trading, null, dice())
		val duplicated = resolved.tradingQueue.drop(1) + resolved.tradingQueue[1]

		listOf(trading.tradingQueue, resolved.tradingQueue.drop(1), duplicated).forEach { order ->
			assertThatThrownBy { resolved.reorderQueue(order) }.isInstanceOf(InvalidGameOperationException::class.java)
				.hasMessage("The remaining goods have changed. Try again.")
		}
	}

	@Test
	fun shouldRefuseTradingActionsBeforeTrading() {
		assertThatThrownBy { resolving(shipJumps, null, dice()) }.hasMessage("Trading hasn't started.")
		assertThatThrownBy { shipJumps.reorderQueue(emptyList()) }.hasMessage("Trading hasn't started.")
	}

	@Test
	fun shouldLetTheFirstInInitiativeResolve() {
		assertThat(shipJumps.toTrading().firstInInitiative()).isEqualTo("a")
		assertThatThrownBy { Turn.bidding(1).toTrading().firstInInitiative() }.hasMessage("Nobody is first in initiative this turn.")
	}

	@Test
	fun shouldDiscloseTheOffersForTheGoodResolvingOnly() {
		// E05-S02-1: offers for that good at that system, in the order they were placed
		val vega = Offer("vega@example.com", StarSystem.GAMMA_LEPORIS, Goods.POLY, OfferType.BUY, 11)
		val orion = Offer("orion@example.com", StarSystem.GAMMA_LEPORIS, Goods.POLY, OfferType.SELL, 10)
		val elsewhere = Offer("vega@example.com", StarSystem.TAU_CETI, Goods.POLY, OfferType.SELL, 9)
		val trading = shipJumps.copy(offers = listOf(vega, elsewhere, orion)).toTrading()

		val turn = resolving(trading, null, dice())

		assertThat(turn.resolution!!.good).isEqualTo(MarketGood(StarSystem.GAMMA_LEPORIS, Goods.POLY))
		assertThat(turn.resolution!!.offers).containsExactly(vega, orion)
		assertThat(turn.resolution!!.initiative).isEqualTo(trading.initiative)
	}

	@Test
	fun shouldWaitForTheDictatorBeforeTheGoodCountsAsResolved() {
		// S02-2, S01-4: the next good can't start while the Dictator decides; the queue can still be reordered
		val trading = shipJumps.toTrading()

		val turn = resolving(trading, "c", dice())

		assertThat(turn.dictatorToDecide()).isEqualTo("c")
		assertThat(turn.resolvedGoods).isEmpty()
		assertThat(turn.tradingQueue).containsExactlyElementsOf(trading.tradingQueue.drop(1))
		assertThatThrownBy { resolving(turn, null, dice()) }.isInstanceOf(InvalidGameOperationException::class.java)
			.hasMessage("Gamma Leporis POLY hasn't finished resolving.")
		assertThat(turn.reorderQueue(turn.tradingQueue.reversed()).tradingQueue).containsExactlyElementsOf(turn.tradingQueue.reversed())
	}

	@Test
	fun shouldFinishTheResolutionOnceTheDictatorHasDecidedAndAnsweredTheWholesaleStep() {
		// S02-2, S02-3
		val waiting = resolving(shipJumps.toTrading(), "c", dice())
		val offer = Offer("c", StarSystem.GAMMA_LEPORIS, Goods.POLY, OfferType.SELL, 10)

		val offered = waiting.placeDictatorOffer(offer, dice())
		val passed = waiting.dictatorPassed(dice())

		assertThat(offered.resolution!!.offers).containsExactly(offer)
		assertThat(offered.resolution!!.dictatorOffer()).isEqualTo(offer)
		assertThat(passed.resolution!!.offers).isEmpty()
		assertThat(passed.resolution!!.dictatorOffer()).isNull()
		// R37: then, with nobody able to trade, the Dictator is asked to trade wholesale; the good resolves once they answer.
		listOf(offered, passed).forEach { turn ->
			assertThat(turn.resolvedGoods).isEmpty()
			assertThat(turn.wholesalerToDecide()).isEqualTo("c")
			assertThat(turn.recordWholesale(null, 0).resolvedGoods).containsExactly(MarketGood(StarSystem.GAMMA_LEPORIS, Goods.POLY))
		}
		assertThat(resolving(passed.recordWholesale(null, 0), null, dice()).resolvedGoods).hasSize(2)
	}

	@Test
	fun shouldRefuseADictatorDecisionWhenNobodyIsAsked() {
		// S02-4: no Dictator, no step; and a Dictator decides once
		val noDictator = resolving(shipJumps.toTrading(), null, dice())
		val decided = resolving(shipJumps.toTrading(), "c", dice()).dictatorPassed(dice())

		listOf(shipJumps.toTrading(), noDictator, decided).forEach { turn ->
			assertThatThrownBy { turn.dictatorToDecide() }.hasMessage("No Dictator decision is pending.")
			assertThatThrownBy { turn.dictatorPassed(dice()) }.hasMessage("No Dictator decision is pending.")
		}
		assertThatThrownBy { shipJumps.dictatorToDecide() }.hasMessage("Trading hasn't started.")
	}

	@Test
	fun shouldStartTradingWithNoResolution() {
		val resolved = resolving(shipJumps.toTrading(), null, dice())

		assertThat(resolved.copy(phase = TurnPhase.JUMPS).toTrading().resolution).isNull()
	}

	@Test
	fun shouldStartTheCounterOnlyOnceTheDictatorHasDecided() {
		// R38, S03-1: the roll doesn't exist while the Dictator is asked. Gamma Leporis POLY: S/D +1.
		val waiting = resolving(shipJumps.toTrading(), "c", FakeDice.twoD6())

		assertThat(waiting.resolution!!.startingCounter).isNull()
		assertThat(waiting.dictatorPassed(FakeDice.twoD6(4)).resolution!!.startingCounter).isEqualTo(5)
		assertThat(resolving(shipJumps.toTrading(), null, FakeDice.twoD6(2)).resolution!!.startingCounter).isEqualTo(3)
	}

	@Test
	fun shouldBreakTiesByTurnInitiativeOrder() {
		// R34, R24: two buys at the same price; "b" is ahead of "c" in initiative, though "c" placed first. Counter 1 + 6 = 7:
		// b may buy 8 first.
		val c = Offer("c", StarSystem.GAMMA_LEPORIS, Goods.POLY, OfferType.BUY, 2)
		val b = Offer("b", StarSystem.GAMMA_LEPORIS, Goods.POLY, OfferType.BUY, 2)

		val turn = resolving(shipJumps.copy(offers = listOf(c, b)).toTrading(), null, FakeDice.twoD6(6))

		assertThat(turn.tradeAwaited()).isEqualTo(AwaitedTrade(b, 8))
	}

	@Test
	fun shouldWaitForEachTraderBeforeTheGoodCountsAsResolved() {
		// E05-S04, S01-4: b buys 3 of 8 (counter 4); c may then buy 4 - (-1) = 5, and once c has, the good is resolved.
		val c = Offer("c", StarSystem.GAMMA_LEPORIS, Goods.POLY, OfferType.BUY, 2)
		val b = Offer("b", StarSystem.GAMMA_LEPORIS, Goods.POLY, OfferType.BUY, 2)
		val started = resolving(shipJumps.copy(offers = listOf(c, b)).toTrading(), null, FakeDice.twoD6(6))

		val bBought = started.recordTrade(3, null)

		assertThat(bBought.resolvedGoods).isEmpty()
		assertThatThrownBy { resolving(bBought, null, dice()) }.hasMessage("Gamma Leporis POLY hasn't finished resolving.")
		assertThat(bBought.tradeAwaited()).isEqualTo(AwaitedTrade(c, 5))
		val cBought = bBought.recordTrade(5, null)
		assertThat(cBought.resolvedGoods).containsExactly(MarketGood(StarSystem.GAMMA_LEPORIS, Goods.POLY))
		assertThatThrownBy { cBought.tradeAwaited() }.hasMessage("No trade is waiting for a decision.")
	}

	/** [turn] after its next good started resolving at the board's price, with [dictator] and no Wholesalers. */
	private fun resolving(turn: Turn, dictator: String?, dice: Dice): Turn =
		turn.resolveNext(dictator, emptyList(), turn.tradingQueue.firstOrNull()?.boardPrice() ?: 0, dice)

	@Test
	fun shouldListTheOffersOfAPlayerWhoseGoodResolvedWithoutTheirTrade() {
		// Playtest 2026-11-20: an offer that couldn't trade gets a card to acknowledge; one still to resolve or traded doesn't.
		val tauPoly = Offer("ada@example.com", StarSystem.TAU_CETI, Goods.POLY, OfferType.BUY, 8)
		val tauIso = Offer("ada@example.com", StarSystem.TAU_CETI, Goods.ISO, OfferType.SELL, 9)
		val muChips = Offer("ada@example.com", StarSystem.MU_HERCULIS, Goods.CHIPS, OfferType.BUY, 5)
		val turn = Turn.bidding(1).placeOffer(tauPoly).placeOffer(tauIso).placeOffer(muChips)
			.copy(resolvedGoods = listOf(MarketGood(StarSystem.TAU_CETI, Goods.POLY), MarketGood(StarSystem.TAU_CETI, Goods.ISO)))
		val traded = listOf(TradeRecord("ada@example.com", StarSystem.TAU_CETI, Goods.ISO, OfferType.SELL, 3, 9))

		assertThat(turn.untradedOffersOf("ada@example.com", traded)).containsExactly(tauPoly)
		assertThat(turn.untradedOffersOf("grace@example.com", traded)).isEmpty()
		// Playtest 2026-11-21: one the counter reached was already put to its player, who answered (trading nothing): no card.
		assertThat(turn.copy(reachedOffers = listOf(tauPoly)).untradedOffersOf("ada@example.com", traded)).isEmpty()
	}

	@Test
	fun shouldRememberAnOfferTheCounterReachedEvenWhenItsPlayerTradedNothing() {
		val b = Offer("b", StarSystem.GAMMA_LEPORIS, Goods.POLY, OfferType.BUY, 2)
		val started = resolving(shipJumps.copy(offers = listOf(b)).toTrading(), null, FakeDice.twoD6(6))

		assertThat(started.reachedOffers).isEmpty()
		assertThat(started.recordTrade(0, null).reachedOffers).containsExactly(b)
	}

	@Test
	fun shouldLetLimpyBeOfferedOnlyOnceATurnAndNotForAGoodWithTheirOwnOffer() {
		// R108: one good a turn; not one the player placed an offer for (creator, 2026-11-28)
		val good = MarketGood(StarSystem.TAU_CETI, Goods.ISO)
		val turn = Turn.bidding(1).copy(offers = listOf(Offer("a", StarSystem.TAU_CETI, Goods.ISO, OfferType.BUY, 6)))

		assertThat(turn.mayAskLimpy("a", good)).isFalse()
		assertThat(turn.mayAskLimpy("a", MarketGood(StarSystem.TAU_CETI, Goods.POLY))).isTrue()
		assertThat(turn.mayAskLimpy("b", good)).isTrue()
		assertThat(turn.copy(limpyUsedBy = listOf("b")).mayAskLimpy("b", good)).isFalse()
	}
}
