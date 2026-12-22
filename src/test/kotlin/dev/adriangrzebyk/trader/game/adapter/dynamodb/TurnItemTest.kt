package dev.adriangrzebyk.trader.game.adapter.dynamodb

import dev.adriangrzebyk.trader.board.Goods
import dev.adriangrzebyk.trader.board.OfferType
import dev.adriangrzebyk.trader.board.StarSystem
import dev.adriangrzebyk.trader.game.HangarAsk
import dev.adriangrzebyk.trader.game.InitiativeBid
import dev.adriangrzebyk.trader.game.InitiativeRoll
import dev.adriangrzebyk.trader.game.MarketGood
import dev.adriangrzebyk.trader.game.MarketTier
import dev.adriangrzebyk.trader.game.Offer
import dev.adriangrzebyk.trader.game.PositionRoll
import dev.adriangrzebyk.trader.game.Resolution
import dev.adriangrzebyk.trader.game.Trade
import dev.adriangrzebyk.trader.game.Turn
import dev.adriangrzebyk.trader.game.TurnOrderPick
import dev.adriangrzebyk.trader.game.TurnPhase
import dev.adriangrzebyk.trader.game.Wholesale
import dev.adriangrzebyk.trader.game.agent.Agent
import dev.adriangrzebyk.trader.game.agent.AgentOffer
import dev.adriangrzebyk.trader.game.battle.Battle
import dev.adriangrzebyk.trader.game.battle.BattleAction
import dev.adriangrzebyk.trader.game.battle.BattleInterception
import dev.adriangrzebyk.trader.game.battle.BattleOrder
import dev.adriangrzebyk.trader.game.battle.BattleReport
import dev.adriangrzebyk.trader.game.battle.BattleShip
import dev.adriangrzebyk.trader.game.battle.BattleStage
import dev.adriangrzebyk.trader.game.battle.Interception
import dev.adriangrzebyk.trader.game.battle.InterceptionAnswer
import dev.adriangrzebyk.trader.game.battle.PendingHits
import dev.adriangrzebyk.trader.game.battle.SalvoOutcome
import dev.adriangrzebyk.trader.game.battle.SalvoResult
import dev.adriangrzebyk.trader.game.battle.SalvoRolls
import dev.adriangrzebyk.trader.game.control.ControlAudit
import dev.adriangrzebyk.trader.game.control.FineOwed
import dev.adriangrzebyk.trader.game.loan.Loan
import dev.adriangrzebyk.trader.game.loan.LoanTerm
import dev.adriangrzebyk.trader.game.sabotage.Sabotage
import dev.adriangrzebyk.trader.game.sabotage.SabotageTarget
import dev.adriangrzebyk.trader.game.sale.AssetOffer
import dev.adriangrzebyk.trader.game.sale.OfferedAsset
import dev.adriangrzebyk.trader.game.undo.PlayerChange
import dev.adriangrzebyk.trader.game.undo.UndoableAction
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import software.amazon.awssdk.services.dynamodb.model.AttributeValue

// A story that adds a field to Turn extends this round trip in the same PR (engineering standards §12).
class TurnItemTest {

	private val offer = Offer("grace@example.com", StarSystem.TAU_CETI, Goods.POLY, OfferType.SELL, 12)
	private val undoable = UndoableAction(
		1,
		"ada@example.com",
		"Loan of 100 HT",
		null,
		null,
		PlayerChange(100, 0, emptyList(), emptyList(), emptyList(), emptyList(), Loan(100, 4, 4, LoanTerm.FOUR))
	)
	private val turn = Turn(
		number = 4,
		phase = TurnPhase.BIDDING,
		doneBidding = listOf("grace@example.com", "ada@example.com"),
		offers = listOf(offer, Offer("ada@example.com", StarSystem.BETA_HYDRI, Goods.CHIPS, OfferType.BUY, 3)),
		bids = listOf(InitiativeBid("grace@example.com", 40), InitiativeBid("ada@example.com", 0)),
		initiative = listOf("ada@example.com", "grace@example.com"),
		turnOrderPicks = listOf(TurnOrderPick("ada@example.com", 2), TurnOrderPick("grace@example.com", 1)),
		jumpedShips = listOf("Wayfarer", "Meridian"),
		doneJumping = listOf("ada@example.com"),
		landingShip = "Meridian",
		tradingQueue = listOf(MarketGood(StarSystem.MU_HERCULIS, Goods.ISO), MarketGood(StarSystem.TAU_CETI, Goods.POLY)),
		resolvedGoods = listOf(MarketGood(StarSystem.GAMMA_LEPORIS, Goods.POLY)),
		doneInvesting = listOf("ada@example.com"),
		collected = listOf("grace@example.com"),
		interception = null,
		battle = null,
		battleReport = null,
		connectionsRaised = listOf("ada@example.com"),
		reputationBought = listOf("grace@example.com"),
		interceptionTries = listOf(BattleInterception("Meridian", "Wayfarer")),
		initiativeRolls = listOf(InitiativeRoll("ada@example.com", 0, 4, listOf(7, 9)), InitiativeRoll("grace@example.com", 40, 0, listOf(7, 3))),
		doneOpportunity = listOf("grace@example.com"),
		sabotages = listOf(
			Sabotage(
				"ada@example.com",
				SabotageTarget.Warehouse("grace@example.com", StarSystem.TAU_CETI),
				"grace@example.com",
				60,
				9,
				3,
				6,
				3,
				null,
				mapOf(Goods.ISO to 2),
				false
			),
			Sabotage.foiled(
				"grace@example.com",
				SabotageTarget.Ship("ada@example.com", StarSystem.TAU_CETI, "Wayfarer"),
				"ada@example.com",
				40,
				"Silent"
			),
			Sabotage(
				"grace@example.com",
				SabotageTarget.Factory("ada@example.com", StarSystem.MU_HERCULIS, Goods.CHIPS),
				"ada@example.com",
				80,
				11,
				-3,
				10,
				0,
				null,
				emptyMap(),
				true
			)
		),
		recruitedBy = listOf("ada@example.com"),
		challengedBy = listOf("grace@example.com"),
		agentOffers = listOf(AgentOffer(2, "ada@example.com", "grace@example.com", Agent.NOVAK, 35)),
		interestPaid = listOf("grace@example.com"),
		limpyAsk = "ada@example.com",
		limpyUsedBy = listOf("grace@example.com"),
		reachedOffers = listOf(offer),
		hangarAsk = HangarAsk(listOf("Wayfarer", "Meridian"), true),
		controlled = listOf("ada@example.com"),
		controlAudit = ControlAudit("grace@example.com", listOf("ada@example.com", "kim@example.com"), null),
		assetOffers = listOf(
			AssetOffer(1, "ada@example.com", "grace@example.com", OfferedAsset.WarehouseAt(StarSystem.TAU_CETI), 50),
			AssetOffer(2, "ada@example.com", "kim@example.com", OfferedAsset.FactoryOf(StarSystem.TAU_CETI, Goods.ISO), 60),
			AssetOffer(3, "grace@example.com", "kim@example.com", OfferedAsset.ShipNamed("Meridian"), 70)
		),
		fineOwed = FineOwed("ada@example.com", 200),
		undoable = listOf(undoable),
		resolution = Resolution(
			MarketGood(StarSystem.TAU_CETI, Goods.POLY),
			6,
			listOf(offer, Offer("kim@example.com", StarSystem.TAU_CETI, Goods.POLY, OfferType.BUY, 9)),
			"kim@example.com",
			true,
			-6,
			listOf(Trade(Offer("kim@example.com", StarSystem.TAU_CETI, Goods.POLY, OfferType.BUY, 9), 5, 3, null), Trade(offer, 2, 0, null)),
			listOf("grace@example.com", "ada@example.com"),
			listOf("ada@example.com", "kim@example.com"),
			listOf(Wholesale("ada@example.com", OfferType.SELL, 2, 8), Wholesale("kim@example.com", null, 0, 8))
		)
	)

	@Test
	fun shouldReadATurnStoredBeforeTheParkingHangarAsNotAskingAnything() {
		assertThat(TurnItem(TurnItem(turn).attributes - "hangarAsk").toTurn().hangarAsk).isNull()
	}

	@Test
	fun shouldReadATurnStoredBeforePlayersChoseWhatToSellAsHavingNoOffersOrFine() {
		val old = TurnItem(TurnItem(turn).attributes - "assetOffers" - "fineOwed").toTurn()

		assertThat(old.assetOffers).isEmpty()
		assertThat(old.fineOwed).isNull()
	}

	@Test
	fun shouldReadATurnStoredBeforeUndoAsHavingNothingToUndo() {
		assertThat(TurnItem(TurnItem(turn).attributes - "undoable").toTurn().undoable).isEmpty()
	}

	@Test
	fun shouldReadATurnStoredBeforeControlAsNotControllingAnyone() {
		val old = TurnItem(TurnItem(turn).attributes - "controlAudit" - "controlled").toTurn()

		assertThat(old.controlAudit).isNull()
		assertThat(old.controlled).isEmpty()
	}

	@Test
	fun shouldReadBackEveryFieldOfATurn() {
		assertThat(TurnItem(TurnItem(turn).attributes).toTurn()).isEqualTo(turn)
	}

	@Test
	fun shouldReadBackAnInterceptionAndABattle() {
		// E10: both live on the turn while the jumps wait.
		val fighting = turn.copy(
			interception = Interception(
				StarSystem.TAU_CETI,
				"Meridian",
				"grace@example.com",
				listOf("ada@example.com", "kim@example.com"),
				listOf(InterceptionAnswer("ada@example.com", "Wayfarer"), InterceptionAnswer("kim@example.com", null))
			),
			battle = Battle(
				StarSystem.TAU_CETI,
				2,
				BattleStage.HITS,
				listOf(BattleShip("Wayfarer", "ada@example.com"), BattleShip("Meridian", "grace@example.com")),
				listOf(BattleInterception("Meridian", "Wayfarer")),
				listOf(BattleShip("Lantern", "ada@example.com")),
				listOf(BattleOrder("Wayfarer", BattleAction.FIRE, "Meridian", true), BattleOrder("Lantern", BattleAction.BREAK_AWAY, null, false)),
				listOf(PendingHits("Meridian", "grace@example.com", 3)),
				listOf("ada@example.com"),
				listOf(BattleInterception("Meridian", "Wayfarer"), BattleInterception("Meridian", "Lantern")),
				listOf("ada@example.com")
			),
			battleReport = BattleReport(
				StarSystem.TAU_CETI,
				1,
				listOf(
					SalvoResult(
						"Wayfarer",
						"ada@example.com",
						"Meridian",
						"grace@example.com",
						true,
						3,
						SalvoOutcome.AWAITING_PLACEMENT,
						SalvoRolls(6, 5, 2, 4)
					),
					SalvoResult("Meridian", "grace@example.com", "Lantern", "ada@example.com", false, 0, SalvoOutcome.BROKE_AWAY, null)
				)
			)
		)

		assertThat(TurnItem(TurnItem(fighting).attributes).toTurn()).isEqualTo(fighting)
		assertThat(TurnItem(fighting).attributes.keys).contains("interception", "battle", "battleReport")
	}

	@Test
	fun shouldReadATurnSavedBeforeBattlesExistedWithNoInterceptionOrBattle() {
		val loaded = TurnItem(TurnItem(turn).attributes - "interception" - "battle" - "battleReport").toTurn()

		assertThat(loaded.interception).isNull()
		assertThat(loaded.battle).isNull()
		assertThat(loaded.battleReport).isNull()
	}

	@Test
	fun shouldReadBackAResolutionWithNoDictatorAndOneStillWaitingForTheirs() {
		val good = MarketGood(StarSystem.MU_HERCULIS, Goods.ISO)
		val noDictator = Resolution(good, 6, emptyList(), null, false, null, emptyList(), emptyList(), emptyList(), emptyList())
		val waiting = Resolution(good, 6, listOf(offer), "kim@example.com", false, null, emptyList(), emptyList(), emptyList(), emptyList())
		listOf(noDictator, waiting).forEach { resolution ->
			val withResolution = turn.copy(resolution = resolution)
			assertThat(TurnItem(TurnItem(withResolution).attributes).toTurn()).isEqualTo(withResolution)
		}
	}

	@Test
	fun shouldReadBackEveryPhase() {
		TurnPhase.entries.forEach { phase ->
			val inPhase =
				Turn(
					number = 4,
					phase = phase,
					doneBidding = emptyList(),
					offers = emptyList(),
					bids = emptyList(),
					initiative = emptyList(),
					turnOrderPicks = emptyList(),
					jumpedShips = emptyList(),
					doneJumping = emptyList(),
					landingShip = null,
					tradingQueue = emptyList(),
					resolvedGoods = emptyList(),
					resolution = null,
					doneInvesting = emptyList(),
					collected = emptyList(),
					interception = null,
					battle = null,
					battleReport = null,
					connectionsRaised = emptyList(),
					reputationBought = emptyList(),
					interceptionTries = emptyList(),
					initiativeRolls = emptyList(),
					doneOpportunity = emptyList(),
					sabotages = emptyList(),
					recruitedBy = emptyList(),
					challengedBy = emptyList(),
					agentOffers = emptyList(),
					interestPaid = emptyList(),
					limpyAsk = null,
					limpyUsedBy = emptyList()
				)
			assertThat(TurnItem(TurnItem(inPhase).attributes).toTurn()).isEqualTo(inPhase)
		}
	}

	@Test
	fun shouldStoreATurnUnderTheseAttributeNames() {
		val withOneOfEach = turn.copy(
			offers = listOf(offer),
			bids = listOf(InitiativeBid("grace@example.com", 40)),
			initiativeRolls = listOf(InitiativeRoll("grace@example.com", 40, 0, listOf(7))),
			turnOrderPicks = listOf(TurnOrderPick("ada@example.com", 2)),
			jumpedShips = listOf("Wayfarer"),
			tradingQueue = listOf(MarketGood(StarSystem.MU_HERCULIS, Goods.ISO)),
			resolvedGoods = emptyList(),
			resolution = Resolution(
				MarketGood(StarSystem.TAU_CETI, Goods.POLY),
				6,
				listOf(offer),
				"kim@example.com",
				false,
				null,
				emptyList(),
				emptyList(),
				emptyList(),
				emptyList()
			),
			doneOpportunity = listOf("ada@example.com"),
			sabotages = emptyList(),
			recruitedBy = listOf("grace@example.com"),
			challengedBy = listOf("ada@example.com"),
			agentOffers = listOf(AgentOffer(1, "ada@example.com", "grace@example.com", Agent.WOLF, 30)),
			interestPaid = listOf("ada@example.com"),
			limpyAsk = null,
			limpyUsedBy = emptyList(),
			hangarAsk = HangarAsk(listOf("Wayfarer"), false),
			assetOffers = listOf(AssetOffer(1, "ada@example.com", "grace@example.com", OfferedAsset.ShipNamed("Wayfarer"), 70)),
			fineOwed = FineOwed("ada@example.com", 200),
			controlled = listOf("grace@example.com"),
			controlAudit = ControlAudit("grace@example.com", emptyList(), "ada@example.com")
		)

		assertThat(TurnItem(withOneOfEach).attributes).isEqualTo(
			mapOf(
				"number" to AttributeValue.fromN("4"),
				"phase" to AttributeValue.fromS("BIDDING"),
				"doneBidding" to AttributeValue.fromL(listOf(AttributeValue.fromS("grace@example.com"), AttributeValue.fromS("ada@example.com"))),
				"offers" to AttributeValue.fromL(
					listOf(
						AttributeValue.fromM(
							mapOf(
								"playerEmail" to AttributeValue.fromS("grace@example.com"),
								"system" to AttributeValue.fromS("TAU_CETI"),
								"goods" to AttributeValue.fromS("POLY"),
								"type" to AttributeValue.fromS("SELL"),
								"price" to AttributeValue.fromN("12")
							)
						)
					)
				),
				"bids" to AttributeValue.fromL(
					listOf(
						AttributeValue.fromM(
							mapOf("playerEmail" to AttributeValue.fromS("grace@example.com"), "amount" to AttributeValue.fromN("40"))
						)
					)
				),
				"initiative" to AttributeValue.fromL(listOf(AttributeValue.fromS("ada@example.com"), AttributeValue.fromS("grace@example.com"))),
				"initiativeRolls" to AttributeValue.fromL(
					listOf(
						AttributeValue.fromM(
							mapOf(
								"playerEmail" to AttributeValue.fromS("grace@example.com"),
								"bid" to AttributeValue.fromN("40"),
								"bonus" to AttributeValue.fromN("0"),
								"rolls" to AttributeValue.fromL(listOf(AttributeValue.fromN("7")))
							)
						)
					)
				),
				"turnOrderPicks" to AttributeValue.fromL(
					listOf(AttributeValue.fromM(mapOf("playerEmail" to AttributeValue.fromS("ada@example.com"), "place" to AttributeValue.fromN("2"))))
				),
				"jumpedShips" to AttributeValue.fromL(listOf(AttributeValue.fromS("Wayfarer"))),
				"doneJumping" to AttributeValue.fromL(listOf(AttributeValue.fromS("ada@example.com"))),
				"landingShip" to AttributeValue.fromS("Meridian"),
				"tradingQueue" to AttributeValue.fromL(
					listOf(AttributeValue.fromM(mapOf("system" to AttributeValue.fromS("MU_HERCULIS"), "goods" to AttributeValue.fromS("ISO"))))
				),
				"resolvedGoods" to AttributeValue.fromL(emptyList()),
				"doneInvesting" to AttributeValue.fromL(listOf(AttributeValue.fromS("ada@example.com"))),
				"collected" to AttributeValue.fromL(listOf(AttributeValue.fromS("grace@example.com"))),
				"connectionsRaised" to AttributeValue.fromL(listOf(AttributeValue.fromS("ada@example.com"))),
				"reputationBought" to AttributeValue.fromL(listOf(AttributeValue.fromS("grace@example.com"))),
				"interceptionTries" to AttributeValue.fromL(
					listOf(AttributeValue.fromM(mapOf("ship" to AttributeValue.fromS("Meridian"), "interceptor" to AttributeValue.fromS("Wayfarer"))))
				),
				"doneOpportunity" to AttributeValue.fromL(listOf(AttributeValue.fromS("ada@example.com"))),
				"sabotages" to AttributeValue.fromL(emptyList()),
				"recruitedBy" to AttributeValue.fromL(listOf(AttributeValue.fromS("grace@example.com"))),
				"challengedBy" to AttributeValue.fromL(listOf(AttributeValue.fromS("ada@example.com"))),
				"assetOffers" to AttributeValue.fromL(
					listOf(
						AttributeValue.fromM(
							mapOf(
								"id" to AttributeValue.fromN("1"),
								"seller" to AttributeValue.fromS("ada@example.com"),
								"buyer" to AttributeValue.fromS("grace@example.com"),
								"price" to AttributeValue.fromN("70"),
								"kind" to AttributeValue.fromS("SHIP"),
								"ship" to AttributeValue.fromS("Wayfarer")
							)
						)
					)
				),
				"fineOwed" to AttributeValue.fromM(mapOf("email" to AttributeValue.fromS("ada@example.com"), "amount" to AttributeValue.fromN("200"))),
				"undoable" to AttributeValue.fromL(
					listOf(
						AttributeValue.fromM(
							mapOf(
								"id" to AttributeValue.fromN("1"),
								"player" to AttributeValue.fromS("ada@example.com"),
								"label" to AttributeValue.fromS("Loan of 100 HT"),
								"change" to AttributeValue.fromM(
									mapOf(
										"money" to AttributeValue.fromN("100"),
										"reputation" to AttributeValue.fromN("0"),
										"ships" to AttributeValue.fromL(emptyList()),
										"warehouses" to AttributeValue.fromL(emptyList()),
										"factories" to AttributeValue.fromL(emptyList()),
										"passengerGroups" to AttributeValue.fromL(emptyList()),
										"loanTaken" to AttributeValue.fromM(
											mapOf(
												"amount" to AttributeValue.fromN("100"),
												"interest" to AttributeValue.fromN("4"),
												"takenInTurn" to AttributeValue.fromN("4"),
												"term" to AttributeValue.fromS("FOUR")
											)
										)
									)
								)
							)
						)
					)
				),
				"agentOffers" to AttributeValue.fromL(
					listOf(
						AttributeValue.fromM(
							mapOf(
								"id" to AttributeValue.fromN("1"),
								"seller" to AttributeValue.fromS("ada@example.com"),
								"buyer" to AttributeValue.fromS("grace@example.com"),
								"agent" to AttributeValue.fromS("WOLF"),
								"price" to AttributeValue.fromN("30")
							)
						)
					)
				),
				"interestPaid" to AttributeValue.fromL(listOf(AttributeValue.fromS("ada@example.com"))),
				"limpyUsedBy" to AttributeValue.fromL(emptyList()),
				"doneNews" to AttributeValue.fromL(emptyList()),
				"controlled" to AttributeValue.fromL(listOf(AttributeValue.fromS("grace@example.com"))),
				"controlAudit" to AttributeValue.fromM(
					mapOf(
						"subject" to AttributeValue.fromS("grace@example.com"),
						"asked" to AttributeValue.fromL(emptyList()),
						"backer" to AttributeValue.fromS("ada@example.com")
					)
				),
				"hangarAsk" to AttributeValue.fromM(
					mapOf("ships" to AttributeValue.fromL(listOf(AttributeValue.fromS("Wayfarer"))), "endsSlot" to AttributeValue.fromBool(false))
				),
				"reachedOffers" to AttributeValue.fromL(
					listOf(
						AttributeValue.fromM(
							mapOf(
								"playerEmail" to AttributeValue.fromS("grace@example.com"),
								"system" to AttributeValue.fromS("TAU_CETI"),
								"goods" to AttributeValue.fromS("POLY"),
								"type" to AttributeValue.fromS("SELL"),
								"price" to AttributeValue.fromN("12")
							)
						)
					)
				),
				"resolution" to AttributeValue.fromM(
					mapOf(
						"good" to AttributeValue.fromM(mapOf("system" to AttributeValue.fromS("TAU_CETI"), "goods" to AttributeValue.fromS("POLY"))),
						"offers" to AttributeValue.fromL(
							listOf(
								AttributeValue.fromM(
									mapOf(
										"playerEmail" to AttributeValue.fromS("grace@example.com"),
										"system" to AttributeValue.fromS("TAU_CETI"),
										"goods" to AttributeValue.fromS("POLY"),
										"type" to AttributeValue.fromS("SELL"),
										"price" to AttributeValue.fromN("12")
									)
								)
							)
						),
						"dictator" to AttributeValue.fromS("kim@example.com"),
						"dictatorDecided" to AttributeValue.fromBool(false),
						"trades" to AttributeValue.fromL(emptyList()),
						"initiative" to AttributeValue.fromL(emptyList()),
						"startPrice" to AttributeValue.fromN("6"),
						"wholesalers" to AttributeValue.fromL(emptyList()),
						"wholesales" to AttributeValue.fromL(emptyList())
					)
				)
			)
		)
	}

	@Test
	fun shouldReadNoInitiativeRollsFromAnItemSavedBeforeThem() {
		assertThat(TurnItem(TurnItem(turn).attributes - "initiativeRolls").toTurn().initiativeRolls).isEmpty()
	}

	@Test
	fun shouldStoreNoResolutionBeforeTheFirstAndNoDictatorWhenTheGoodHasNone() {
		// An item saved before E05-S02 reads the same way: no resolution waits for anyone (BACKWARD_COMPATIBILITY.md §7).
		assertThat(TurnItem(turn.copy(resolution = null)).attributes).doesNotContainKey("resolution")
		assertThat(TurnItem(TurnItem(turn).attributes - "resolution").toTurn().resolution).isNull()
		val noDictator =
			Resolution(
				MarketGood(
					StarSystem.TAU_CETI,
					Goods.POLY
				),
				6, emptyList(), null, false, null, emptyList(), emptyList(), emptyList(), emptyList()
			)
		assertThat(TurnItem(turn.copy(resolution = noDictator)).attributes.getValue("resolution").m()).doesNotContainKey("dictator")
	}

	@Test
	fun shouldStoreTheCounterAndTradesUnderTheseAttributeNames() {
		val resolution = TurnItem(turn).attributes.getValue("resolution").m()

		assertThat(resolution.getValue("startingCounter")).isEqualTo(AttributeValue.fromN("-6"))
		assertThat(resolution.getValue("trades").l().first().m().keys).containsExactlyInAnyOrder("offer", "marketMax", "units")
		assertThat(resolution.getValue("trades").l().first().m().getValue("marketMax")).isEqualTo(AttributeValue.fromN("5"))
		assertThat(resolution.getValue("trades").l().first().m().getValue("units")).isEqualTo(AttributeValue.fromN("3"))
		assertThat(resolution.getValue("initiative").l().map { it.s() }).containsExactly("grace@example.com", "ada@example.com")
	}

	@Test
	fun shouldReadBackAndStoreEachTradesPositionRollWithNoTierForNoChange() {
		// E05-S06: a trade without a roll (fewer than 6 u, and every trade saved before) has no "positionRoll" at all
		val promoted = Trade(offer.copy(type = OfferType.BUY), 9, 8, PositionRoll(5, MarketTier.DICTATOR, listOf("kim@example.com"), 6))
		val noChange = Trade(offer, 7, 7, PositionRoll(9, null, emptyList(), null))
		val withRolls = turn.copy(resolution = turn.resolution!!.copy(trades = listOf(promoted, noChange)))

		assertThat(TurnItem(TurnItem(withRolls).attributes).toTurn()).isEqualTo(withRolls)
		val (promotedItem, noChangeItem) = TurnItem(withRolls).attributes.getValue("resolution").m().getValue("trades").l().map { it.m() }
		assertThat(promotedItem.getValue("positionRoll").m()).isEqualTo(
			mapOf(
				"roll" to AttributeValue.fromN("5"),
				"promotedTo" to AttributeValue.fromS("DICTATOR"),
				"demoted" to AttributeValue.fromL(listOf(AttributeValue.fromS("kim@example.com"))),
				"businessConnections" to AttributeValue.fromN("6")
			)
		)
		assertThat(noChangeItem.getValue("positionRoll").m()).doesNotContainKeys("promotedTo", "businessConnections")
	}

	@Test
	fun shouldReadAResolutionSavedBeforeTradersChoseAmountsWithNoInitiativeAndEachTradeAtTheMarketsMax() {
		// E05-S03 ran the counter to its end, every offer trading the most the market allowed, so nothing waits and no tie
		// is left to break (BACKWARD_COMPATIBILITY.md §7).
		val stored = TurnItem(turn).attributes.getValue("resolution").m()
		val olderTrades = stored.getValue("trades").l().map { AttributeValue.fromM(it.m() - "marketMax") }
		val older = TurnItem(
			TurnItem(turn).attributes +
				("resolution" to AttributeValue.fromM(stored - "initiative" + ("trades" to AttributeValue.fromL(olderTrades))))
		).toTurn()

		assertThat(older.resolution!!.initiative).isEmpty()
		assertThat(older.resolution!!.trades.map { it.marketMax }).containsExactly(3, 0)
	}

	@Test
	fun shouldStoreTheWholesaleStepUnderTheseAttributeNamesWithNoTypeForAPass() {
		// E05-S05: the start price, who is asked and their answers
		val resolution = TurnItem(turn).attributes.getValue("resolution").m()

		assertThat(resolution.getValue("startPrice")).isEqualTo(AttributeValue.fromN("6"))
		assertThat(resolution.getValue("wholesalers").l().map { it.s() }).containsExactly("ada@example.com", "kim@example.com")
		val (sold, passed) = resolution.getValue("wholesales").l().map { it.m() }
		assertThat(sold).isEqualTo(
			mapOf(
				"playerEmail" to AttributeValue.fromS("ada@example.com"),
				"type" to AttributeValue.fromS("SELL"),
				"units" to AttributeValue.fromN("2"),
				"price" to AttributeValue.fromN("8")
			)
		)
		assertThat(passed).doesNotContainKey("type")
	}

	@Test
	fun shouldReadAResolutionSavedBeforePricesMovedAtTheBoardsStartPriceWithNobodyAskedToTradeWholesale() {
		// BACKWARD_COMPATIBILITY.md §7: before E05-S05 every price was the board's and nobody was asked; Tau Ceti POLY is 6 HT.
		val stored = TurnItem(turn).attributes.getValue("resolution").m()
		val older = TurnItem(
			TurnItem(turn).attributes + ("resolution" to AttributeValue.fromM(stored - "startPrice" - "wholesalers" - "wholesales"))
		).toTurn()

		assertThat(older.resolution!!.startPrice).isEqualTo(6)
		assertThat(older.resolution!!.wholesalers).isEmpty()
		assertThat(older.resolution!!.wholesales).isEmpty()
	}

	@Test
	fun shouldStoreNoCounterBeforeItStartsAndReadAResolutionSavedBeforeTheCounterAsNothingTraded() {
		// A resolution saved before E05-S03 finished without a counter, so it reads with none and no trades
		// (BACKWARD_COMPATIBILITY.md §7).
		val waiting =
			Resolution(
				MarketGood(
					StarSystem.TAU_CETI,
					Goods.POLY
				),
				6, emptyList(), "kim@example.com", false, null, emptyList(), emptyList(), emptyList(), emptyList()
			)
		assertThat(TurnItem(turn.copy(resolution = waiting)).attributes.getValue("resolution").m()).doesNotContainKey("startingCounter")
		val stored = TurnItem(turn).attributes.getValue("resolution").m()
		val older = TurnItem(TurnItem(turn).attributes + ("resolution" to AttributeValue.fromM(stored - "startingCounter" - "trades"))).toTurn()
		assertThat(older.resolution!!.startingCounter).isNull()
		assertThat(older.resolution!!.trades).isEmpty()
		assertThat(older.resolution!!.isFinished()).isTrue()
	}

	@Test
	fun shouldStoreNoLandingShipWhenNoShipWaitsToLand() {
		val attributes = TurnItem(turn.copy(landingShip = null)).attributes

		assertThat(attributes).doesNotContainKey("landingShip")
		assertThat(TurnItem(attributes).toTurn().landingShip).isNull()
	}

	@Test
	fun shouldReadATurnSavedBeforeDoneBiddingOffersBidsPicksAndJumpsExistedAsNobodyDoneAndNothingPlaced() {
		val older = mapOf("number" to AttributeValue.fromN("1"), "phase" to AttributeValue.fromS("BIDDING"))

		val expected =
			Turn(
				number = 1,
				phase = TurnPhase.BIDDING,
				doneBidding = emptyList(),
				offers = emptyList(),
				bids = emptyList(),
				initiative = emptyList(),
				turnOrderPicks = emptyList(),
				jumpedShips = emptyList(),
				doneJumping = emptyList(),
				landingShip = null,
				tradingQueue = emptyList(),
				resolvedGoods = emptyList(),
				resolution = null,
				doneInvesting = emptyList(),
				collected = emptyList(),
				interception = null,
				battle = null,
				battleReport = null,
				connectionsRaised = emptyList(),
				reputationBought = emptyList(),
				interceptionTries = emptyList(),
				initiativeRolls = emptyList(),
				doneOpportunity = emptyList(),
				sabotages = emptyList(),
				recruitedBy = emptyList(),
				challengedBy = emptyList(),
				agentOffers = emptyList(),
				interestPaid = emptyList(),
				limpyAsk = null,
				limpyUsedBy = emptyList()
			)

		assertThat(TurnItem(older).toTurn()).isEqualTo(expected)
	}

	@Test
	fun shouldReadATurnSavedInTradingBeforeTheQueueExistedWithEveryGoodStillToResolve() {
		// Nothing could resolve before E05-S01, so every good is still queued (BACKWARD_COMPATIBILITY.md §7).
		val older = mapOf("number" to AttributeValue.fromN("3"), "phase" to AttributeValue.fromS("TRADING"))

		val read = TurnItem(older).toTurn()

		assertThat(read.tradingQueue).isEqualTo(MarketGood.everyOnBoard())
		assertThat(read.resolvedGoods).isEmpty()
	}

	@Test
	fun shouldNameTheMissingAttributeWhenAStoredTurnIsIncomplete() {
		assertThatThrownBy { TurnItem(TurnItem(turn).attributes - "phase").toTurn() }
			.isInstanceOf(IllegalStateException::class.java)
			.hasMessageContaining("phase")
	}

	@Test
	fun shouldNameTheMissingAttributeWhenAStoredOfferIsIncomplete() {
		val attributes = TurnItem(turn.copy(offers = listOf(offer))).attributes
		val brokenOffer = OfferItem(offer).attributes - "price"

		assertThatThrownBy { TurnItem(attributes + ("offers" to AttributeValue.fromL(listOf(AttributeValue.fromM(brokenOffer))))).toTurn() }
			.isInstanceOf(IllegalStateException::class.java)
			.hasMessageContaining("price")
	}

	@Test
	fun shouldNameTheMissingAttributeWhenAStoredBidIsIncomplete() {
		val brokenBid = InitiativeBidItem(InitiativeBid("grace@example.com", 40)).attributes - "amount"

		assertThatThrownBy {
			TurnItem(TurnItem(turn).attributes + ("bids" to AttributeValue.fromL(listOf(AttributeValue.fromM(brokenBid))))).toTurn()
		}
			.isInstanceOf(IllegalStateException::class.java)
			.hasMessageContaining("amount")
	}

	@Test
	fun shouldNameTheMissingAttributeWhenAStoredPickIsIncomplete() {
		val brokenPick = TurnOrderPickItem(TurnOrderPick("grace@example.com", 1)).attributes - "place"

		assertThatThrownBy {
			TurnItem(TurnItem(turn).attributes + ("turnOrderPicks" to AttributeValue.fromL(listOf(AttributeValue.fromM(brokenPick))))).toTurn()
		}
			.isInstanceOf(IllegalStateException::class.java)
			.hasMessageContaining("place")
	}
}
