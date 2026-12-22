package dev.adriangrzebyk.trader.game

import dev.adriangrzebyk.trader.board.Goods
import dev.adriangrzebyk.trader.board.StarSystem.GAMMA_LEPORIS
import dev.adriangrzebyk.trader.board.StarSystem.TAU_CETI
import dev.adriangrzebyk.trader.game.OpportunityGame.Companion.ADA
import dev.adriangrzebyk.trader.game.OpportunityGame.Companion.GRACE
import dev.adriangrzebyk.trader.game.OpportunityGame.Companion.KIM
import dev.adriangrzebyk.trader.game.agent.Agent
import dev.adriangrzebyk.trader.game.agent.AgentPosition
import dev.adriangrzebyk.trader.game.agent.RecruitedAgent
import dev.adriangrzebyk.trader.game.sale.AssetOffer
import dev.adriangrzebyk.trader.game.sale.OfferedAsset
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

// D39: a player sells a warehouse, a factory or a ship, whole, to another player, at the price they name.
class GameSaleTest {

	private val fixture = OpportunityGame()
	private val investing = fixture.opportunity.advancePhase(FakeDice())

	private val wayfarer = OfferedAsset.ShipNamed("Wayfarer")

	@Test
	fun shouldSellAShipWithItsCargoAndPassengersToAnotherPlayerAndLogItWithoutThePrice() {
		val loaded = fixture.with(investing, ADA) { player ->
			player.copy(
				ships = player.ships.map { if (it.name == "Wayfarer") it.load(Goods.ISO, 2) else it },
				passengerGroups = listOf(PassengerGroup("Wayfarer", GAMMA_LEPORIS, TAU_CETI, 1))
			)
		}
		val offered = loaded.offerAsset(ADA, wayfarer, GRACE, 120)

		assertThat(offered.viewFor(GRACE)!!.assetOffers).containsExactly(AssetOffer(1, ADA, GRACE, wayfarer, 120))
		assertThat(offered.viewFor(KIM)!!.assetOffers).isEmpty()
		assertThat(offered.log).isEqualTo(loaded.log)

		val bought = offered.answerAssetOffer(GRACE, 1, true)

		val ada = fixture.playerOf(bought, ADA)
		val grace = fixture.playerOf(bought, GRACE)
		assertThat(ada.ship("Wayfarer")).isNull()
		assertThat(ada.passengerGroups).isEmpty()
		assertThat(ada.money).isEqualTo(420)
		assertThat(grace.ship("Wayfarer")!!.holding(Goods.ISO)).isEqualTo(2)
		assertThat(grace.passengerGroups).containsExactly(PassengerGroup("Wayfarer", GAMMA_LEPORIS, TAU_CETI, 1))
		assertThat(grace.money).isEqualTo(180)
		assertThat(bought.log.last().text).isEqualTo("Orion Freight sold Wayfarer to Vega Lines")
		assertThat(bought.turn!!.assetOffers).isEmpty()
	}

	@Test
	fun shouldMergeABoughtWarehouseIntoTheBuyersOneThere() {
		val both = fixture.with(
			fixture.with(investing, ADA) { it.copy(warehouses = listOf(Warehouse(TAU_CETI, 2, mapOf(Goods.ISO to 5)))) },
			GRACE
		) { it.copy(warehouses = listOf(Warehouse(TAU_CETI, 1, mapOf(Goods.ISO to 1, Goods.FOOD to 3)))) }

		val bought = both.offerAsset(ADA, OfferedAsset.WarehouseAt(TAU_CETI), GRACE, 50).answerAssetOffer(GRACE, 1, true)

		assertThat(fixture.playerOf(bought, ADA).warehouses).isEmpty()
		assertThat(fixture.playerOf(bought, GRACE).warehouses).containsExactly(Warehouse(TAU_CETI, 3, mapOf(Goods.ISO to 6, Goods.FOOD to 3)))
		assertThat(bought.log.last().text).isEqualTo("Orion Freight sold the warehouse at Tau Ceti to Vega Lines")
	}

	@Test
	fun shouldMergeABoughtFactoryKeepingTheLongerDisabledTimeAndRefuseOneOverTheCap() {
		// R84: Grace's cap is 6 (political 3 + business 3)
		val both = fixture.with(
			fixture.with(investing, ADA) { it.copy(factories = listOf(Factory(TAU_CETI, Goods.ISO, 2, 1))) },
			GRACE
		) { it.copy(factories = listOf(Factory(TAU_CETI, Goods.ISO, 3, 0))) }
		val factory = OfferedAsset.FactoryOf(TAU_CETI, Goods.ISO)

		val bought = both.offerAsset(ADA, factory, GRACE, 40).answerAssetOffer(GRACE, 1, true)

		assertThat(fixture.playerOf(bought, GRACE).factories).containsExactly(Factory(TAU_CETI, Goods.ISO, 5, 1))
		val full = fixture.with(both, GRACE) { it.copy(factories = listOf(Factory(TAU_CETI, Goods.ISO, 5, 0))) }
		assertThatThrownBy { full.offerAsset(ADA, factory, GRACE, 40).answerAssetOffer(GRACE, 1, true) }
			.hasMessage("You can only own 6 units of factory (POL: 3, BUSS: 3).")
	}

	@Test
	fun shouldRefuseAnOfferOfSomethingNotTheirsToThemselvesOrForNothing() {
		assertThatThrownBy { investing.offerAsset(ADA, OfferedAsset.ShipNamed("Meridian"), GRACE, 10) }
			.hasMessage("Choose one of your warehouses, factories or ships.")
		assertThatThrownBy { investing.offerAsset(ADA, wayfarer, ADA, 10) }.hasMessage("Choose another player to sell to.")
		assertThatThrownBy { investing.offerAsset(ADA, wayfarer, GRACE, 0) }.hasMessage("Enter a whole number of HT, 1 or more.")
		assertThatThrownBy { fixture.opportunity.offerAsset(ADA, wayfarer, GRACE, 10) }
			.hasMessage("Investment isn't open.")
	}

	@Test
	fun shouldRefuseABuyerWhoCannotPayAndAnswersFromAnyoneButTheBuyer() {
		val offered = investing.offerAsset(ADA, wayfarer, GRACE, 400)

		assertThatThrownBy { offered.answerAssetOffer(KIM, 1, true) }.hasMessage("This offer isn't for you.")
		assertThatThrownBy { offered.answerAssetOffer(GRACE, 1, true) }.hasMessage("This costs 400 HT; you have 300 HT.")
	}

	@Test
	fun shouldLetTheSellerWithdrawAndTheBuyerDecline() {
		val offered = investing.offerAsset(ADA, wayfarer, GRACE, 50)

		assertThatThrownBy { offered.withdrawAssetOffer(GRACE, 1) }.hasMessage("Only the seller can withdraw this offer.")
		assertThat(offered.withdrawAssetOffer(ADA, 1).turn!!.assetOffers).isEmpty()
		assertThat(offered.answerAssetOffer(GRACE, 1, false).turn!!.assetOffers).isEmpty()
		assertThat(fixture.playerOf(offered.answerAssetOffer(GRACE, 1, false), ADA).ship("Wayfarer")).isNotNull()
	}

	@Test
	fun shouldReplaceAnEarlierOfferOfTheSameAssetAndRefuseOneNoLongerTheSellers() {
		val twice = investing.offerAsset(ADA, wayfarer, GRACE, 50).offerAsset(ADA, wayfarer, KIM, 60)

		assertThat(twice.turn!!.assetOffers).containsExactly(AssetOffer(2, ADA, KIM, wayfarer, 60))
		val soldToBank = twice.sellShip(ADA, "Wayfarer")
		assertThatThrownBy { soldToBank.answerAssetOffer(KIM, 2, true) }.hasMessage("This is no longer for sale.")
	}

	@Test
	fun shouldLetOffersLapseWhenInvestmentCloses() {
		val offered = investing.offerAsset(ADA, wayfarer, GRACE, 50)

		val closed = offered.advancePhase(FakeDice())

		assertThat(closed.turn!!.assetOffers).isEmpty()
	}

	@Test
	fun shouldSellAnAgentInInvestmentToo() {
		// D39: R106's offer is open in Investment as well as on the seller's Opportunity turn
		val withAgent = fixture.with(investing, KIM) {
			it.copy(agents = listOf(RecruitedAgent(Agent.NOVAK, AgentPosition.Aboard("Bright Reach"))))
		}

		val bought = withAgent.offerAgent(KIM, Agent.NOVAK, ADA, 25).answerAgentOffer(ADA, 1, true)

		assertThat(fixture.playerOf(bought, ADA).agents).hasSize(1)
		assertThat(fixture.playerOf(bought, KIM).agents).isEmpty()
	}
}
