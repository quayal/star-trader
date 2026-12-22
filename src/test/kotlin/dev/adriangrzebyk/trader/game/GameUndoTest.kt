package dev.adriangrzebyk.trader.game

import dev.adriangrzebyk.trader.board.Goods
import dev.adriangrzebyk.trader.board.StarSystem.BETA_HYDRI
import dev.adriangrzebyk.trader.board.StarSystem.TAU_CETI
import dev.adriangrzebyk.trader.game.OpportunityGame.Companion.ADA
import dev.adriangrzebyk.trader.game.OpportunityGame.Companion.GRACE
import dev.adriangrzebyk.trader.game.OpportunityGame.Companion.KIM
import dev.adriangrzebyk.trader.game.agent.Agent
import dev.adriangrzebyk.trader.game.agent.AgentPosition
import dev.adriangrzebyk.trader.game.agent.RecruitedAgent
import dev.adriangrzebyk.trader.game.loan.LoanTerm
import dev.adriangrzebyk.trader.game.news.ActiveTipOff
import dev.adriangrzebyk.trader.game.news.News
import dev.adriangrzebyk.trader.game.news.OpportunityTerms
import dev.adriangrzebyk.trader.game.news.TakeOrder
import dev.adriangrzebyk.trader.game.news.TipOff
import dev.adriangrzebyk.trader.game.sale.OfferedAsset
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

// D41: a player undoes what nobody else has acted on yet, in Investment until it closes and in Opportunity until they're done.
class GameUndoTest {

	private val fixture = OpportunityGame()
	private val investing = listOf(ADA, GRACE, KIM).fold(fixture.opportunity.advancePhase(FakeDice())) { game, email ->
		fixture.with(game, email) { it.copy(money = 1000, connections = Connections(5, 5, 5)) }
	}

	private fun player(game: Game, email: String) = fixture.playerOf(game, email)

	/** [email]'s player without the ledger, which keeps both an action and its undoing. */
	private fun holdings(game: Game, email: String) = player(game, email).copy(ledger = player(investing, email).ledger)

	private fun undoable(game: Game, email: String) = game.viewFor(email)!!.undoable

	private val bought =
		investing.buyShip(ADA, "Comet", TAU_CETI, Hull.CLARINET, listOf(Module.CARGO), CrewClass.B)

	private fun undoLatest(game: Game, email: String = ADA): Game = game.undo(email, undoable(game, email).first().action.id)

	@Test
	fun shouldUndoAShipAFactoryAWarehouseAndALoanInFull() {
		val done = listOf<(Game) -> Game>(
			{ it.buyShip(ADA, "Comet", TAU_CETI, Hull.CLARINET, listOf(Module.CARGO), CrewClass.B) },
			{ it.buyFactoryUnits(ADA, TAU_CETI, TAU_CETI.producibleGoods.first(), 2) },
			{ it.buyWarehouseBlocks(ADA, TAU_CETI, 2) },
			{ it.takeLoan(ADA, 100, LoanTerm.FOUR) }
		)

		done.forEach { action ->
			val acted = action(investing)
			assertThat(holdings(acted, ADA)).isNotEqualTo(holdings(investing, ADA))
			val undone = undoLatest(acted)
			assertThat(holdings(undone, ADA)).isEqualTo(holdings(investing, ADA))
			assertThat(undoable(undone, ADA)).isEmpty()
		}
	}

	@Test
	fun shouldLogAnUndoOnlyWhenTheActionWasPublic() {
		val borrowed = investing.takeLoan(ADA, 100, LoanTerm.FOUR)

		assertThat(undoLatest(bought).log.last().text).isEqualTo("Undone: ${bought.log.last().text}")
		assertThat(undoLatest(borrowed).log).isEqualTo(investing.log)
	}

	@Test
	fun shouldUndoOnlyTheUnitsOfThatPurchaseAndTheLatestAtOnePlaceFirst() {
		val goods = TAU_CETI.producibleGoods.first()
		val twice = investing.buyFactoryUnits(ADA, TAU_CETI, goods, 1).buyFactoryUnits(ADA, TAU_CETI, goods, 2)
		val (latest, first) = undoable(twice, ADA)

		assertThat(latest.refusal).isNull()
		assertThat(first.refusal).isEqualTo("Something it changed has changed again since: undo that first.")
		assertThatThrownBy { twice.undo(ADA, first.action.id) }.hasMessage(first.refusal)
		val once = twice.undo(ADA, latest.action.id)
		assertThat(player(once, ADA).factoryAt(TAU_CETI, goods)!!.size).isEqualTo(1)
		assertThat(holdings(undoLatest(once), ADA)).isEqualTo(holdings(investing, ADA))
	}

	@Test
	fun shouldUndoAPurchaseAfterADiceRollOrADealWithAnotherPlayerWithoutUndoingThose() {
		val rolled = bought.buyReputation(ADA, FakeDice(emptyList(), listOf(4)))
		val dealt = rolled.offerAsset(ADA, OfferedAsset.ShipNamed("Lantern"), GRACE, 50).answerAssetOffer(GRACE, 1, true)

		val undone = undoLatest(dealt)

		assertThat(player(undone, ADA).ship("Comet")).isNull()
		assertThat(player(undone, ADA).ship("Lantern")).isNull()
		assertThat(player(undone, GRACE).ship("Lantern")).isNotNull()
		assertThat(player(undone, ADA).reputation).isEqualTo(player(rolled, ADA).reputation)
		assertThat(player(undone, ADA).money).isEqualTo(1000 - 20 + 50)
	}

	@Test
	fun shouldRefuseUndoingAShipSoldToAnotherPlayer() {
		val sold = bought.offerAsset(ADA, OfferedAsset.ShipNamed("Comet"), GRACE, 50).answerAssetOffer(GRACE, 1, true)

		assertThatThrownBy { undoLatest(sold) }.hasMessage("Something it changed has changed again since: undo that first.")
	}

	@Test
	fun shouldKeepWhatALoanWasGivenAgainstUntilTheLoanIsUndoneOrRepaid() {
		val borrowed = bought.takeLoan(ADA, 100, LoanTerm.FOUR)
		val ship = undoable(borrowed, ADA).last()

		assertThat(ship.refusal).isEqualTo("Undo or repay your loan first: it was given against this.")
		assertThat(player(undoLatest(undoLatest(borrowed)), ADA).ship("Comet")).isNull()
		assertThat(player(borrowed.repayLoan(ADA).undo(ADA, ship.action.id), ADA).ship("Comet")).isNull()
	}

	@Test
	fun shouldRefuseUndoingALoanAlreadySpent() {
		val spent = fixture.with(investing.takeLoan(ADA, 100, LoanTerm.FOUR), ADA) { it.copy(money = 40) }

		assertThatThrownBy { undoLatest(spent) }.hasMessage("Undoing this takes 100 HT; you have 40 HT.")
	}

	@Test
	fun shouldRefuseUndoingAnothersActionOrTheSameOneTwice() {
		assertThat(undoable(bought, GRACE)).isEmpty()
		assertThatThrownBy { bought.undo(GRACE, 1) }.hasMessage("This can't be undone any more.")
		assertThatThrownBy { undoLatest(bought).undo(ADA, 1) }.hasMessage("This can't be undone any more.")
	}

	@Test
	fun shouldUndoAfterSignallingDoneButNotOnceInvestmentClosed() {
		val oneDone = bought.signalDoneInvesting(ADA, FakeDice())
		assertThat(player(undoLatest(oneDone), ADA).ship("Comet")).isNull()

		val closed = listOf(GRACE, KIM).fold(oneDone) { game, email -> game.signalDoneInvesting(email, FakeDice()) }
		assertThat(undoable(closed, ADA)).isEmpty()
		assertThatThrownBy { closed.undo(ADA, 1) }.hasMessage("This can't be undone any more.")
	}

	// ── Opportunity: Kim is on turn, with Bright Reach at Tau Ceti ──

	private fun opportunity(location: ShipLocation, modules: List<Module>, vararg tipOffs: TipOff): Game {
		val inPlay = tipOffs.mapIndexed { index, it -> ActiveTipOff(index + 1, it, 1, listOf(KIM), null) }
		return fixture.with(fixture.opportunity.copy(news = News.NONE.copy(inPlay = inPlay)), KIM) { kim ->
			kim.copy(ships = kim.ships.map { if (it.name == "Bright Reach") it.copy(location = location, modules = modules) else it })
		}
	}

	@Test
	fun shouldUndoPassengersUntilDoneWithOpportunities() {
		val ready = opportunity(ShipLocation.PORT, listOf(Module.PASSENGER, Module.PASSENGER))
		val route = PassengerRoute(TAU_CETI, BETA_HYDRI)
		val boarded = ready.takePassengers(KIM, "Bright Reach", BETA_HYDRI, 1).takePassengers(KIM, "Bright Reach", BETA_HYDRI, 2)

		val undone = undoLatest(boarded, KIM)
		assertThat(player(undone, KIM).passengerGroupsOn(route)).isEqualTo(1)
		assertThat(undone.passengerGroupsLeft(route)).isEqualTo(ready.passengerGroupsLeft(route) - 1)
		assertThat(player(undone, KIM).money).isEqualTo(player(ready, KIM).money + PassengerGroup.FARE_PER_GROUP)

		val done = boarded.finishOpportunities(KIM)
		assertThat(undoable(done, KIM)).isEmpty()
		assertThatThrownBy { done.undo(KIM, 1) }.hasMessage("This can't be undone any more.")
	}

	@Test
	fun shouldFreeAnOpportunityWhenTakingItIsUndoneAndKeepAnIllegalOneSecret() {
		val ready = opportunity(ShipLocation.PLANET, listOf(Module.CARGO, Module.CARGO), TipOff.O3)
		val taken = ready.takeOpportunity(KIM, 1, TakeOrder(ship = "Bright Reach", units = 4), FakeDice(emptyList()))

		val undone = undoLatest(taken, KIM)

		assertThat(undone.news).isEqualTo(ready.news)
		assertThat(undone.log).isEqualTo(ready.log)
		assertThat(player(undone, KIM).ships).isEqualTo(player(ready, KIM).ships)
		assertThat(player(undone, KIM).money).isEqualTo(player(ready, KIM).money)
	}

	@Test
	fun shouldNotUndoAMilitaryShipWithAnAgentAboard() {
		val ready = fixture.with(opportunity(ShipLocation.PLANET, listOf(Module.CARGO), TipOff.O16), KIM) {
			it.copy(money = 2000, agents = listOf(RecruitedAgent(Agent.NOVAK, AgentPosition.Aboard("Bright Reach"))))
		}
		val order = TakeOrder(name = "Stiletto", hull = Hull.DAGGER, modules = emptyList(), crewClass = CrewClass.B)
		val bought = ready.takeOpportunity(KIM, 1, order, FakeDice(emptyList()))
		val ridden = bought.moveAgent(KIM, Agent.NOVAK, AgentPosition.Aboard("Stiletto"))

		assertThatThrownBy { undoLatest(ridden, KIM) }.hasMessage("Move your agents off Stiletto first.")
		assertThat(player(undoLatest(bought, KIM), KIM).ship("Stiletto")).isNull()
	}

	@Test
	fun shouldNotMakeADiceRollUndoable() {
		val ready = opportunity(
			ShipLocation.PORT,
			listOf(Module.CARGO),
			TipOff.entries.first {
				it.opportunity ==
					OpportunityTerms.Expedition
			}
		)

		val sent = ready.takeOpportunity(KIM, 1, TakeOrder(ship = "Bright Reach"), FakeDice(emptyList(), listOf(3)))

		assertThat(undoable(sent, KIM)).isEmpty()
	}

	@Test
	fun shouldBlockUndoingAWarehouseThatHoldsGoodsNow() {
		val stocked = fixture.with(investing.buyWarehouseBlocks(ADA, TAU_CETI, 1), ADA) { ada ->
			ada.copy(warehouses = ada.warehouses.map { it.load(Goods.ISO, 1) })
		}

		assertThat(undoable(stocked, ADA).single().refusal).isEqualTo("Something it changed has changed again since: undo that first.")
	}
}
