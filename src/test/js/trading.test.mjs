import assert from 'node:assert/strict';
import { describe, it } from 'node:test';

import {
	YOUR_QUEUE_NOTE,
	awaitingDictator,
	awaitingTrade,
	awaitingWholesaler,
	wholesaleForm,
	wholesalePrice,
	defaultSplit,
	lossWarning,
	lostUnits,
	placeMax,
	rebalanceSplit,
	shipLabel,
	warehouseLabel,
	tradeForm,
	validateTrade,
	decisionText,
	dictatorFacts,
	dictatorFormKey,
	dictatorLine,
	dictatorQuestion,
	disclosedOffers,
	goodLabel,
	moveGood,
	movedText,
	orderedBy,
	queueBody,
	queueNote,
	resolution,
	resolutionTitle,
	counterLines,
	lineText,
	resolvedText,
	resolver,
	resolvingPrice,
	resolutionPriceText,
	marketPrice,
	sameOrder,
	queueOffersNote,
	isDictatorOf,
	limpyBriefing,
	queueOffers,
	OFFERS_NOTE,
	NO_OFFERS_LEFT_NOTE,
	NO_OFFERS_PLACED_NOTE,
	tradingStatus,
	waitingText,
} from '../../main/resources/static/js/trading.js';

/** counterLines as plain text, one string per line. */
const counterTexts = g => counterLines(g).map(lineText);

const ME = 'me';
const VEGA = 'vega';

const ISO = { system: 'MU_HERCULIS', systemName: 'Mu Herculis', goods: 'ISO' };
const POLY = { system: 'TAU_CETI', systemName: 'Tau Ceti', goods: 'POLY' };
const CHIPS = { system: 'BETA_HYDRI', systemName: 'Beta Hydri', goods: 'CHIPS' };
const ALTAIR = 'altair';

function game({
	id = 'g1', phase = 'TRADING', status = 'RUNNING', number = 1, initiative = [VEGA, ME], queue = [ISO, POLY], done = [], resolution = null,
} = {}) {
	return {
		id,
		status,
		turn: { number, phase, initiative, tradingQueue: queue, resolvedGoods: done, resolution },
		players: [
			{ id: VEGA, corporationName: 'Vega Lines' },
			{ id: ME, corporationName: 'Orion Freight' },
			{ id: ALTAIR, corporationName: 'Altair Trade Co.' },
		],
	};
}

// E05-S02's worked example: Mu Herculis ISO, Vega buys at 11, Orion sells at 10, Altair is Dictator.
const VEGA_BUYS = { playerId: VEGA, type: 'BUY', price: 11 };
const ORION_SELLS = { playerId: ME, type: 'SELL', price: 10 };
const ALTAIR_SELLS = { playerId: ALTAIR, type: 'SELL', price: 9 };

function resolving({ offers = [VEGA_BUYS, ORION_SELLS], dictator = ALTAIR, awaiting = ALTAIR, startingCounter = null, trades = [] } = {}) {
	return { good: ISO, offers, dictator, awaitingDictator: awaiting, finished: awaiting === null, startingCounter, trades };
}

describe('who orders and resolves (R25)', () => {
	it('is the first in initiative, during Trading only', () => {
		assert.equal(orderedBy(game()), VEGA);
		assert.equal(resolver(game()), VEGA);
		assert.equal(orderedBy(game({ phase: 'JUMPS' })), null);
		assert.equal(orderedBy(game({ status: 'FINISHED' })), null);
	});

	it('leaves nobody to resolve once the queue is empty', () => {
		assert.equal(resolver(game({ queue: [], done: [ISO, POLY] })), null);
		assert.equal(orderedBy(game({ queue: [], done: [ISO, POLY] })), VEGA);
	});
});

describe('s03 status line', () => {
	it('names whom the game waits for during Trading (S01-8)', () => {
		assert.equal(tradingStatus(game(), ME), 'Waiting for Vega Lines to resolve the next good.');
	});

	it('says when Trading starts, before the first one (S01-7)', () => {
		assert.equal(tradingStatus(game({ phase: 'BIDDING' }), ME), 'Trading starts after Jumps. Results will appear here.');
		assert.equal(tradingStatus(game({ phase: 'JUMPS', number: 3 }), ME), 'Trading starts after Jumps. Results will appear here.');
	});

	it('says every good resolved while players invest (E06-S01)', () => {
		assert.equal(
			tradingStatus(game({ phase: 'INVESTMENT', queue: [] }), ME),
			'All goods resolved. The next turn starts with Bidding once Opportunity and Investment are over.',
		);
	});

	it('says the game is over once it is (E05-S08)', () => {
		assert.equal(tradingStatus(game({ status: 'FINISHED', number: 20, queue: [] }), ME), 'All goods resolved. The game is over.');
	});

	it("says every good resolved once the next turn's Bidding has started (E05-S07-1)", () => {
		assert.equal(tradingStatus(game({ phase: 'BIDDING', number: 2, queue: [] }), ME), 'All goods resolved. The next turn starts with Bidding.');
	});
});

describe('the Trading texts', () => {
	it('counts the resolved goods for the top bar (S01-6)', () => {
		assert.equal(resolvedText(game({ queue: [POLY], done: [ISO] })), '1 of 2 resolved');
		assert.equal(resolvedText(game({ phase: 'JUMPS' })), '');
	});

	it('names whom the game waits for (S01-8, D09)', () => {
		assert.equal(waitingText(game(), ME), 'Waiting for Vega Lines to resolve the next good.');
		assert.equal(waitingText(game(), VEGA), 'You are first in initiative: resolve the next good.');
		assert.equal(waitingText(game({ queue: [], done: [ISO, POLY] }), ME), 'All 2 goods resolved.');
		assert.equal(waitingText(game({ phase: 'BIDDING' }), ME), '');
	});

	it('tells everyone else who decides the order (S01-3)', () => {
		assert.equal(queueNote(game(), ME), 'Order decided by Vega Lines (first in initiative); it can change until each one resolves.');
		assert.equal(queueNote(game(), VEGA), YOUR_QUEUE_NOTE);
	});

	it('labels a good', () => {
		assert.equal(goodLabel(ISO), 'Mu Herculis · ISO');
	});
});

describe('a good resolving (E05-S02)', () => {
	const asking = game({ queue: [POLY], resolution: resolving() });

	it('discloses every offer to everyone, the Dictator marked (S02-1, S02-3)', () => {
		const offered = game({ queue: [POLY], done: [ISO], resolution: resolving({ offers: [VEGA_BUYS, ORION_SELLS, ALTAIR_SELLS], awaiting: null }) });

		assert.deepEqual(disclosedOffers(asking), [
			{ corporation: 'Vega Lines', dictator: false, type: 'BUY', typeName: 'Buy', price: 11 },
			{ corporation: 'Orion Freight', dictator: false, type: 'SELL', typeName: 'Sell', price: 10 },
		]);
		assert.deepEqual(disclosedOffers(offered).at(-1), { corporation: 'Altair Trade Co.', dictator: true, type: 'SELL', typeName: 'Sell', price: 9 });
		assert.deepEqual(disclosedOffers(game()), []);
	});

	it('heads the panel with the good, resolving or resolved', () => {
		assert.equal(resolutionTitle(asking), 'Now resolving: Mu Herculis · ISO');
		assert.equal(resolutionTitle(game({ queue: [POLY], done: [ISO], resolution: resolving({ awaiting: null }) })), 'Resolved: Mu Herculis · ISO');
		assert.equal(resolutionTitle(game()), '');
		assert.equal(resolution(game({ phase: 'BIDDING', resolution: resolving() })), null);
	});

	it("says what the Dictator is doing or did (S02-2)", () => {
		assert.equal(dictatorLine(asking), 'Dictator: Altair Trade Co. \u2014 deciding before the roll');
		assert.equal(dictatorLine(game({ resolution: resolving({ offers: [ALTAIR_SELLS], awaiting: null }) })), 'Dictator: Altair Trade Co. \u2014 offered Sell at 9 HT');
		assert.equal(dictatorLine(game({ resolution: resolving({ awaiting: null }) })), 'Dictator: Altair Trade Co. \u2014 passed');
		assert.equal(dictatorLine(game({ resolution: resolving({ dictator: null, awaiting: null }) })), '');
	});

	it('waits for the Dictator before the next good, and names them (S01-4, S01-8)', () => {
		assert.equal(awaitingDictator(asking), ALTAIR);
		assert.equal(resolver(asking), null);
		assert.equal(waitingText(asking, VEGA), 'Waiting for Altair Trade Co. (Dictator) to decide.');
		assert.equal(waitingText(asking, ALTAIR), "You're Dictator of ISO here: place an offer before the roll, or pass.");
		assert.equal(waitingText(game({ queue: [], resolution: resolving() }), ME), 'Waiting for Altair Trade Co. (Dictator) to decide.');
		assert.equal(resolver(game({ queue: [POLY], done: [ISO], resolution: resolving({ awaiting: null }) })), VEGA);
	});

	it('counts the good resolving in the total, not as resolved (S01-6)', () => {
		assert.equal(resolvedText(asking), '0 of 2 resolved');
		assert.equal(resolvedText(game({ queue: [POLY], done: [ISO], resolution: resolving({ awaiting: null }) })), '1 of 2 resolved');
	});

	it('asks only the Dictator the form question', () => {
		assert.equal(dictatorQuestion(asking, ALTAIR), "You're Dictator of ISO here. Place an offer before the roll?");
		assert.equal(dictatorQuestion(asking, VEGA), '');
	});

	it('tells the Dictator the price, their units in port and warehouse there, and the S/D with its direction (creator, 2026-11-26)', () => {
		const board = [{ id: 'MU_HERCULIS', market: [{ goods: 'ISO', price: 9, indicator: 3 }] }];
		const asked = {
			...asking,
			board,
			players: [...asking.players.filter(p => p.id !== ALTAIR), { id: ALTAIR, corporationName: 'Altair Trade Co.', ships: [
				{ name: 'Kestrel', system: 'MU_HERCULIS', location: 'PORT' },
				{ name: 'Heron', system: 'MU_HERCULIS', location: 'PLANET' },
			] }],
			you: {
				ships: [{ name: 'Kestrel', cargo: { ISO: 4 }, cargoSpaces: 8, cargoUsed: 4 }, { name: 'Heron', cargo: { ISO: 5 }, cargoSpaces: 8, cargoUsed: 5 }],
				warehouses: [{ system: 'MU_HERCULIS', cargo: { ISO: 2 }, cargoSpaces: 10, cargoUsed: 2 }],
			},
		};

		const facts = dictatorFacts(asked, ALTAIR);

		assert.deepEqual({ ...facts, level: facts.level.key }, {
			goods: 'ISO', price: 9, units: 6, holding: 'in port and warehouse', indicator: 'S/D +3', level: 'high-supply',
		});
		assert.equal(facts.level.hint, 'price likely to fall');
		assert.equal(dictatorQuestion(asked, ALTAIR), "You're Dictator of ISO here. Place an offer before the roll?");
		assert.equal(dictatorFacts(asked, VEGA), null);
	});

	it('gives the market price of the good with the question, when the board lists it (creator, 2026-11-20)', () => {
		const priced = { ...asking, board: [{ id: 'MU_HERCULIS', market: [{ goods: 'POLY', price: 5 }, { goods: 'ISO', price: 12 }] }] };

		assert.equal(resolvingPrice(priced), 12);
		assert.equal(waitingText(priced, ALTAIR), "You're Dictator of ISO here (market price 12 HT): place an offer before the roll, or pass.");
		assert.equal(decisionText(priced, ALTAIR), "Your decision is needed: you're Dictator of ISO at Mu Herculis (market price 12 HT). Place an offer or pass.");
		assert.equal(resolvingPrice(asking), null);
	});

	it('shows the current market price under the heading and for any queued good (playtest, 2026-11-27)', () => {
		const priced = { ...asking, board: [{ id: 'MU_HERCULIS', market: [{ goods: 'ISO', price: 12 }] }, { id: 'TAU_CETI', market: [{ goods: 'POLY', price: 13 }] }] };

		assert.equal(resolutionPriceText(priced), 'Market price: 12 HT');
		assert.equal(marketPrice(priced, POLY), 13);
		assert.equal(marketPrice(priced, CHIPS), null);
		assert.equal(resolutionPriceText(asking), '');
	});

	it('keys the form by game, turn and good', () => {
		assert.equal(dictatorFormKey(asking), 'g1/1/MU_HERCULIS/ISO');
		assert.equal(dictatorFormKey(game()), null);
	});
});

describe('reordering (S01-3)', () => {
	it('moves a good up or down, and nowhere past the ends', () => {
		assert.deepEqual(moveGood([ISO, POLY, CHIPS], 2, 0), [CHIPS, ISO, POLY]);
		assert.deepEqual(moveGood([ISO, POLY, CHIPS], 0, 1), [POLY, ISO, CHIPS]);
		assert.deepEqual(moveGood([ISO, POLY], 0, -1), [ISO, POLY]);
		assert.deepEqual(moveGood([ISO, POLY], 1, 2), [ISO, POLY]);
	});

	it('announces where the good went', () => {
		assert.equal(movedText([POLY, ISO, CHIPS], 1), 'Mu Herculis · ISO moved to position 2 of 3.');
	});

	it('sends only the system and good of each', () => {
		assert.deepEqual(queueBody([ISO, POLY]), { queue: [{ system: 'MU_HERCULIS', goods: 'ISO' }, { system: 'TAU_CETI', goods: 'POLY' }] });
	});

	it('compares two orders', () => {
		assert.equal(sameOrder([ISO, POLY], [{ ...ISO }, { ...POLY }]), true);
		assert.equal(sameOrder([ISO, POLY], [POLY, ISO]), false);
		assert.equal(sameOrder([ISO], [ISO, POLY]), false);
	});
});

describe('the decision alert (S01-9)', () => {
	it('asks the first in initiative to resolve the next good, and nobody else', () => {
		assert.equal(decisionText(game(), VEGA), 'Your decision is needed: resolve the next good.');
		assert.equal(decisionText(game(), ME), '');
		assert.equal(decisionText(game({ queue: [] }), VEGA), '');
	});

	it('asks the Dictator for their offer instead, while they decide (E05-S02)', () => {
		const asking = game({ queue: [POLY], resolution: resolving() });

		assert.equal(decisionText(asking, ALTAIR), "Your decision is needed: you're Dictator of ISO at Mu Herculis. Place an offer or pass.");
		assert.equal(decisionText(asking, VEGA), '');
	});
});

describe('the offers on the goods still to resolve, public once Trading starts (E08-S01, R17)', () => {
	const offer = (playerId, good, type, price) => ({ playerId, system: good.system, goods: good.goods, type, price });
	const withOffers = (offers, options) => {
		const seen = game(options);
		return { ...seen, turn: { ...seen.turn, publicOffers: offers } };
	};

	it("lists every offer on a good, the viewer's first as You, then the others in the order placed", () => {
		const seen = withOffers([offer(ALTAIR, ISO, 'BUY', 12), offer(ME, ISO, 'BUY', 13), offer(VEGA, ISO, 'SELL', 9), offer(VEGA, POLY, 'SELL', 4)]);

		assert.deepEqual(queueOffers(seen, ISO, ME), [
			{ who: 'You', type: 'BUY', typeName: 'Buy', price: 13 },
			{ who: 'Altair Trade Co.', type: 'BUY', typeName: 'Buy', price: 12 },
			{ who: 'Vega Lines', type: 'SELL', typeName: 'Sell', price: 9 },
		]);
		assert.deepEqual(queueOffers(seen, POLY, ME), [{ who: 'Vega Lines', type: 'SELL', typeName: 'Sell', price: 4 }]);
	});

	it('lists nothing on a good without offers, matching both the system and the good', () => {
		const seen = withOffers([offer(ME, ISO, 'BUY', 11)]);
		assert.deepEqual(queueOffers(seen, { ...ISO, system: 'TAU_CETI', systemName: 'Tau Ceti' }, ME), []);
		assert.deepEqual(queueOffers(seen, { ...ISO, goods: 'POLY' }, ME), []);
		assert.deepEqual(queueOffers(game(), ISO, ME), []);
	});

	it('says what the lines under the goods are while one has an offer (S01-4)', () => {
		assert.equal(queueOffersNote(withOffers([offer(VEGA, ISO, 'BUY', 11)])), OFFERS_NOTE);
	});

	it('says so when no good left has an offer, or nobody placed one', () => {
		assert.equal(queueOffersNote(withOffers([offer(VEGA, ISO, 'BUY', 11)], { queue: [POLY] })), NO_OFFERS_LEFT_NOTE);
		assert.equal(queueOffersNote(withOffers([])), NO_OFFERS_PLACED_NOTE);
		assert.equal(queueOffersNote(game()), NO_OFFERS_PLACED_NOTE);
	});

	it('knows the goods the viewer is Dictator of, who has no offer there until they resolve (R38)', () => {
		const seen = game();
		seen.players[1].marketPositions = [
			{ system: 'MU_HERCULIS', goods: 'ISO', tier: 'DICTATOR' },
			{ system: 'TAU_CETI', goods: 'POLY', tier: 'WHOLESALER' },
		];
		assert.equal(isDictatorOf(seen, ISO, ME), true);
		assert.equal(isDictatorOf(seen, POLY, ME), false); // a Wholesaler isn't asked before the roll
		assert.equal(isDictatorOf(seen, CHIPS, ME), false);
		assert.equal(isDictatorOf(seen, ISO, VEGA), false);
		assert.equal(isDictatorOf(seen, ISO, null), false);
	});

	it('says nothing outside Trading', () => {
		assert.equal(queueOffersNote(withOffers([offer(VEGA, ISO, 'BUY', 11)], { phase: 'BIDDING' })), '');
	});
});

describe('the counter (E05-S03)', () => {
	// The spec's worked example: counter 3; Vega buys 4, then Orion sells 5.
	const traded = game({
		resolution: resolving({
			dictator: null,
			awaiting: null,
			startingCounter: 3,
			trades: [{ playerId: VEGA, type: 'BUY', price: 11, marketMax: 4, units: 4 }, { playerId: ME, type: 'SELL', price: 10, marketMax: 5, units: 5 }],
		}),
	});

	it('shows the market, each trade and the end in plain terms (S03-6)', () => {
		assert.deepEqual(counterTexts(traded), [
			'Market +3 \u2192 buyers first',
			'Vega Lines buys 4 u for 44 HT',
			'Orion Freight sells 5 u for 50 HT',
			'No one else can trade at this market.',
		]);
	});

	it("shows each trade's position roll right after it, with the turn a change counts from (E05-S06-4, S06-5)", () => {
		const rolled = game({
			number: 4,
			resolution: resolving({
				dictator: null,
				awaiting: null,
				startingCounter: 3,
				trades: [
					{ playerId: VEGA, type: 'BUY', price: 11, marketMax: 9, units: 7, positionRoll: { roll: 5, promotedTo: 'WHOLESALER', demoted: [] } },
					{ playerId: ME, type: 'SELL', price: 10, marketMax: 9, units: 6, positionRoll: { roll: 9, promotedTo: null, demoted: [] } },
					{ playerId: ALTAIR, type: 'SELL', price: 9, marketMax: 8, units: 8, positionRoll: { roll: 4, promotedTo: 'DICTATOR', demoted: [VEGA], businessConnections: 5 } },
					{ playerId: VEGA, type: 'BUY', price: 12, marketMax: 2, units: 2, positionRoll: null },
				],
			}),
		});

		assert.deepEqual(counterTexts(rolled).filter(line => line.includes('rolls')), [
			'Vega Lines trades 7 u \u2014 rolls 5: now Wholesaler of ISO at Mu Herculis',
			'Orion Freight trades 6 u \u2014 rolls 9: no change',
			'Altair Trade Co. trades 8 u \u2014 rolls 4: now Dictator of ISO at Mu Herculis; business connections rise to 5; Vega Lines is demoted to Wholesaler',
		]);
		assert.equal(counterTexts(rolled)[2], 'Vega Lines trades 7 u \u2014 rolls 5: now Wholesaler of ISO at Mu Herculis');
	});

	it('favours sellers below 0 and buyers at 0, and says when nobody could trade (S03-7)', () => {
		assert.deepEqual(counterTexts(game({ resolution: resolving({ awaiting: null, startingCounter: -2 }) })), [
			'Market \u22122 \u2192 sellers first',
			'No one can trade at this market.',
		]);
		assert.equal(counterTexts(game({ resolution: resolving({ awaiting: null, startingCounter: 0 }) }))[0], 'Market 0 \u2192 buyers first');
	});

	it('shows nothing before the counter starts, so not while the Dictator decides (R38)', () => {
		assert.deepEqual(counterTexts(game({ resolution: resolving() })), []);
		assert.deepEqual(counterTexts(game()), []);
		assert.deepEqual(counterTexts(game({ resolution: { good: ISO, offers: [], dictator: null, awaitingDictator: null, finished: true } })), []);
	});
});

// E05-S04: the counter reached Orion's (my) sell at 10, or my buy; Vega waits.
function awaitingMe({ type = 'SELL', price = 10, maxUnits = 5, trades = [] } = {}) {
	return {
		...resolving({ dictator: null, awaiting: null, startingCounter: 3, trades }),
		finished: false,
		awaitingTrade: { playerId: ME, type, price, maxUnits },
	};
}

/** [game] seen by me, with my ships Wayfarer and Lantern at Mu Herculis and Meridian elsewhere. */
function mine(base, { tradeMax = 5, wayfarer = { ISO: 3, CHIPS: 12 }, lantern = { ISO: 8 } } = {}) {
	const used = cargo => (cargo.ISO ?? 0) + (cargo.POLY ?? 0);
	return {
		...base,
		players: base.players.map(p => p.id !== ME ? p : {
			...p,
			ships: [
				{ name: 'Wayfarer', system: 'MU_HERCULIS', location: 'PORT' },
				{ name: 'Meridian', system: 'TAU_CETI', location: 'PORT' },
				{ name: 'Lantern', system: 'MU_HERCULIS', location: 'PORT' },
				{ name: 'Halcyon', system: 'MU_HERCULIS', location: 'PLANET' },
			],
		}),
		you: {
			money: 200,
			tradeMax,
			ships: [
				{ name: 'Wayfarer', cargo: wayfarer, cargoUsed: used(wayfarer), cargoSpaces: 10 },
				{ name: 'Meridian', cargo: { ISO: 9 }, cargoUsed: 9, cargoSpaces: 10 },
				{ name: 'Lantern', cargo: lantern, cargoUsed: used(lantern), cargoSpaces: 10 },
			],
		},
	};
}

describe('a trader choosing an amount (E05-S04)', () => {
	it('says how many the trader can trade now, from their own max (creator, 2026-11-18)', () => {
		const mine = { ...game({ resolution: awaitingMe() }), you: { tradeMax: 4 } };

		assert.equal(waitingText(mine, ME), 'The market has reached your sell at 10 HT (you can sell 4 u): your decision.');
		assert.match(decisionText(mine, ME), /\(you can sell 4 u\)\.$/);
	});

	it('names whom the game waits for, with the counter\'s max, and holds Resolve next (S01-8, S01-4)', () => {
		const waiting = game({ resolution: { ...awaitingMe(), awaitingTrade: { playerId: VEGA, type: 'BUY', price: 11, maxUnits: 4 } } });

		assert.equal(waitingText(waiting, ME), 'Vega Lines can buy up to 4 u \u2014 waiting for their decision.');
		assert.equal(waitingText(game({ resolution: awaitingMe() }), ME), "The market has reached your sell at 10 HT (you can't sell any): your decision.");
		assert.equal(resolver(waiting), null);
		assert.equal(awaitingTrade(waiting).playerId, VEGA);
		assert.equal(decisionText(waiting, VEGA), "Your decision is needed: the market has reached your buy of ISO at Mu Herculis (you can't buy any).");
		assert.equal(decisionText(waiting, ME), '');
	});

	it('lists my ships at that system with what they carry (S04-3)', () => {
		const form = tradeForm(mine(game({ resolution: awaitingMe() })), ME);

		assert.deepEqual(form.ships.map(ship => ship.label), [
			'Wayfarer \u2014 ISO 3, CHIPS 12 \u00b7 cargo 3 / 10 used',
			'Lantern \u2014 ISO 8 \u00b7 cargo 8 / 10 used',
		]);
		assert.equal(form.max, 5);
		assert.equal(form.heading, 'Your sell at 10 HT can trade now');
		assert.equal(form.amountLabel, 'Amount to sell (u)');
		assert.equal(form.help, 'You get your offer price, 10 HT each. Trading more leaves less for others.');
		assert.equal(shipLabel({ name: 'Wayfarer', cargo: {}, cargoUsed: 0, cargoSpaces: 10 }), 'Wayfarer \u2014 empty \u00b7 cargo 0 / 10 used');
	});

	it('is only for the trader the game waits for', () => {
		assert.equal(tradeForm(mine(game({ resolution: awaitingMe() })), VEGA), null);
		assert.equal(tradeForm(mine(game({ resolution: resolving() })), ME), null);
	});

	it('splits a sell from what each ship holds, and a buy into free space with the rest on the first ship (S04-3)', () => {
		const sell = tradeForm(mine(game({ resolution: awaitingMe() })), ME);
		const buy = tradeForm(mine(game({ resolution: awaitingMe({ type: 'BUY', price: 11 }) }), { tradeMax: 12 }), ME);

		assert.deepEqual(defaultSplit(sell, 5), [3, 2]);
		assert.equal(buy.help, 'You pay your offer price, 11 HT each. Trading more leaves less for others.');
		assert.deepEqual(defaultSplit(buy, 4), [4, 0]);
		assert.deepEqual(defaultSplit(buy, 12), [10, 2]);
	});

	it('keeps the split adding up to the amount when one place’s slider moves (playtest, 2026-11-21)', () => {
		const sell = tradeForm(mine(game({ resolution: awaitingMe() })), ME); // Wayfarer holds 3 ISO, Lantern 8
		const buy = tradeForm(mine(game({ resolution: awaitingMe({ type: 'BUY', price: 11 }) }), { tradeMax: 12 }), ME); // free 7 and 2

		assert.deepEqual(rebalanceSplit(buy, 6, [6, 0], 1, 2), [4, 2]);
		assert.deepEqual(rebalanceSplit(buy, 6, [4, 2], 0, 6), [6, 0]);
		// The other place takes what's left, even beyond its free space: the loss warning says so.
		assert.deepEqual(rebalanceSplit(buy, 6, [6, 0], 0, 1), [1, 5]);
		// A sell can't draw more from a place than it holds, so the slider stops where the others can make up the rest.
		assert.deepEqual(rebalanceSplit(sell, 10, [3, 7], 0, 1), [2, 8]);
		assert.deepEqual(rebalanceSplit(sell, 5, [3, 2], 0, 1), [1, 4]);
		assert.deepEqual(rebalanceSplit(sell, 4, [3, 1], 1, 2), [2, 2]);
		assert.equal(placeMax(sell, 4, 0), 3);
		assert.equal(placeMax(buy, 6, 1), 6);
	});

	it('takes from the last places first and gives to the first when there are three', () => {
		const form = { type: 'BUY', ships: [{ free: 5 }, { free: 5 }, { free: 5 }] };
		assert.deepEqual(rebalanceSplit(form, 9, [5, 4, 0], 2, 3), [5, 1, 3]);
		assert.deepEqual(rebalanceSplit(form, 9, [5, 1, 3], 2, 0), [5, 4, 0]);
	});

	it('warns before confirming when some of a buy will be lost (S04-4)', () => {
		const buy = tradeForm(mine(game({ resolution: awaitingMe({ type: 'BUY', price: 11 }) }), { tradeMax: 12 }), ME);

		// Wayfarer has 7 free spaces and Lantern 2: 12 u, 10 on Wayfarer, lose 3.
		assert.equal(lostUnits(buy, 12, [10, 2]), 3);
		assert.equal(lossWarning(buy, 12, [10, 2]), 'Only 9 u fit in the ships you chose; the rest will be lost.');
		assert.equal(lossWarning(buy, 9, [7, 2]), '');
		const nowhere = { ...buy, ships: [] };
		assert.equal(lossWarning(nowhere, 3, []), 'You have no ship in port at Mu Herculis, so everything you buy will be lost.');
		assert.equal(lossWarning(tradeForm(mine(game({ resolution: awaitingMe() })), ME), 5, [3, 2]), '');
	});

	it('loses nothing of CHIPS or FOOD, which take no space (R42)', () => {
		const chips = { ...game({ resolution: { ...awaitingMe({ type: 'BUY', price: 3 }), good: CHIPS } }) };
		const seen = mine(chips, { tradeMax: 30 });
		seen.players = seen.players.map(p => p.id !== ME ? p : { ...p, ships: [{ name: 'Wayfarer', system: 'BETA_HYDRI', location: 'PORT' }] });
		const form = tradeForm(seen, ME);

		assert.deepEqual(defaultSplit(form, 30), [30]);
		assert.equal(lostUnits(form, 30, [30]), 0);
	});

	it('checks the amount and the split as the server does (S04-1, S04-3)', () => {
		const sell = tradeForm(mine(game({ resolution: awaitingMe() })), ME);

		for (const amount of ['', '0', '6', '2.5', 'abc']) {
			assert.deepEqual(validateTrade(sell, amount, ['3', '2']), { error: 'Enter a whole number from 1 to 5.', field: 'amount' });
		}
		assert.deepEqual(validateTrade(sell, '5', ['3', '-1']), { error: 'Enter a whole number of units, 0 or more, for each ship.', field: 1 });
		assert.deepEqual(validateTrade(sell, '5', ['4', '1']), { error: 'Wayfarer has only 3 ISO.', field: 0 });
		assert.deepEqual(validateTrade(sell, '5', ['3', '1']), { error: "Your ships' units must add up to 5.", field: 0 });
		assert.deepEqual(validateTrade(sell, ' 5 ', ['3', '2']), {
			body: { amount: 5, ships: [{ name: 'Wayfarer', units: 3 }, { name: 'Lantern', units: 2 }] },
		});
		assert.deepEqual(validateTrade({ ...sell, type: 'BUY', ships: [] }, '2', []), { body: { amount: 2, ships: [] } });
	});

	it('says what took place, never why (S04-5, S04-6, R29)', () => {
		const nothing = game({
			resolution: {
				...resolving({ dictator: null, awaiting: null, startingCounter: 3 }),
				trades: [
					{ playerId: ME, type: 'SELL', price: 10, marketMax: 2, units: 0 },
					{ playerId: VEGA, type: 'BUY', price: 11, marketMax: 3, units: 0 },
				],
			},
		});

		assert.deepEqual(counterTexts(nothing), [
			'Market +3 \u2192 buyers first',
			'Orion Freight sells nothing',
			'Vega Lines buys nothing',
			'No one can trade at this market.',
		]);
	});

	it('lists only ships in port, where trading happens (R23, R42)', () => {
		const form = tradeForm(mine(game({ resolution: awaitingMe() })), ME);

		assert.deepEqual(form.ships.map(ship => ship.name), ['Wayfarer', 'Lantern']);
		assert.equal(form.shipsLegend, 'Your ships in port at Mu Herculis');
	});

	it('lets a trader with nothing to trade only acknowledge it, saying why to them alone (S04-5)', () => {
		const broke = tradeForm(mine(game({ resolution: awaitingMe({ type: 'BUY', price: 20 }) }), { tradeMax: 0 }), ME);
		const empty = tradeForm(mine(game({ resolution: awaitingMe() }), { tradeMax: 0 }), ME);

		assert.equal(broke.max, 0);
		assert.equal(broke.cannot, "You can't afford any units at 20 HT.");
		assert.equal(broke.heading, 'The market has reached your buy at 20 HT');
		assert.equal(empty.cannot, "You have no ISO in your ships in port at Mu Herculis, so you can't sell any.");
		assert.equal(tradeForm(mine(game({ resolution: awaitingMe() })), ME).cannot, '');
	});
});

// E05-S05: the worked example after its trades: counter 4, price 11 → 10. Altair (Dictator) and I (Wholesaler) are asked.
function priceChanged({ wholesales = [], awaitingWholesaler = ME } = {}) {
	return {
		...resolving({
			dictator: ALTAIR,
			awaiting: null,
			startingCounter: 3,
			trades: [{ playerId: VEGA, type: 'BUY', price: 11, marketMax: 4, units: 4 }],
		}),
		finished: awaitingWholesaler === null,
		awaitingTrade: null,
		startPrice: 11,
		newPrice: 10,
		wholesalers: [ME, ALTAIR],
		awaitingWholesaler,
		wholesales,
	};
}

describe('the price change and the wholesale step (E05-S05)', () => {
	it('ends the last trade with the price change, then shows each wholesale answer (S05-2, S05-5)', () => {
		const answered = game({
			resolution: priceChanged({
				awaitingWholesaler: null,
				wholesales: [
					{ playerId: ME, role: 'Wholesaler', type: 'BUY', units: 3, price: 10 },
					{ playerId: ALTAIR, role: 'Dictator', type: null, units: 0, price: 10 },
				],
			}),
		});

		assert.deepEqual(counterTexts(answered).slice(1), [
			'Vega Lines buys 4 u for 44 HT; the price falls to 10',
			'No one else can trade at this market.',
			'Orion Freight (Wholesaler) buys 3 u for 30 HT',
			'Altair Trade Co. (Dictator) passes on wholesale',
		]);
	});

	it('puts the price change on the last trade that moved units (S05-2)', () => {
		const mixed = game({
			resolution: {
				...resolving({ dictator: null, awaiting: null, startingCounter: 3 }),
				trades: [
					{ playerId: VEGA, type: 'BUY', price: 11, marketMax: 4, units: 4 },
					{ playerId: ME, type: 'SELL', price: 10, marketMax: 2, units: 0 },
				],
				startPrice: 11,
				newPrice: 12,
				wholesales: [],
			},
		});

		assert.deepEqual(counterTexts(mixed).slice(1), [
			'Vega Lines buys 4 u for 44 HT; the price rises to 12',
			'Orion Freight sells nothing',
			'No one else can trade at this market.',
		]);
	});

	it('shows the price change even when nobody traded (S05-2)', () => {
		const none = game({ resolution: { ...resolving({ awaiting: null, startingCounter: 13 }), startPrice: 11, newPrice: 7, wholesales: [] } });

		assert.deepEqual(counterTexts(none), ['Market +13 \u2192 buyers first', 'No one can trade at this market; the price falls to 7.']);
	});

	it('colours the side the market favours and the way the price moves (creator, 2026-11-18)', () => {
		const at = (startingCounter, newPrice) => counterLines(game({
			resolution: { ...resolving({ awaiting: null, startingCounter }), startPrice: 11, newPrice, wholesales: [] },
		}));

		assert.deepEqual(at(3, 12)[0], ['Market +3 \u2192 ', { text: 'buyers', tone: 'buy' }, ' first']);
		assert.deepEqual(at(-3, 12)[0], ['Market \u22123 \u2192 ', { text: 'sellers', tone: 'sell' }, ' first']);
		assert.deepEqual(at(3, 12).at(-1), ['No one can trade at this market', '; the price ', { text: 'rises', tone: 'rise' }, ' to 12', '.']);
		assert.deepEqual(at(3, 7).at(-1), ['No one can trade at this market', '; the price ', { text: 'falls', tone: 'fall' }, ' to 7', '.']);
		assert.deepEqual(at(3, 11).at(-1), ['No one can trade at this market', '; the price stays at 11', '.']);
	});

	it('names whom the wholesale step waits for, holds Resolve next, and alerts only them (S01-8, S01-9, S05-4)', () => {
		const waiting = game({ resolution: priceChanged() });

		assert.equal(awaitingWholesaler(waiting), ME);
		assert.equal(resolver(waiting), null);
		assert.equal(waitingText(waiting, VEGA), 'Waiting for Orion Freight (Wholesaler) to trade up to 5 u at 10 HT, or pass.');
		assert.equal(waitingText(waiting, ME), 'As Wholesaler, you may buy or sell up to 5 u at the new price, 10 HT, or pass: your decision.');
		assert.equal(decisionText(waiting, ME), 'Your decision is needed: as Wholesaler, buy or sell up to 5 u of ISO at Mu Herculis at 10 HT, or pass.');
		assert.equal(decisionText(waiting, VEGA), '');
		const dictatorAsked = game({ resolution: priceChanged({ awaitingWholesaler: ALTAIR }) });
		assert.equal(waitingText(dictatorAsked, VEGA), 'Waiting for Altair Trade Co. (Dictator) to trade up to 5 u at 10 HT, or pass.');
	});

	it('gives the one asked a form like the amount form, Buy first, with their own max for each (S05-4, R37)', () => {
		const seen = { ...mine(game({ resolution: priceChanged() })), you: { ...mine(game()).you, wholesaleMax: { buy: 5, sell: 4 } } };

		const buy = wholesaleForm(seen, ME, null);
		const sell = wholesaleForm(seen, ME, 'SELL');

		assert.equal(buy.type, 'BUY');
		assert.equal(buy.max, 5);
		assert.equal(buy.heading, 'As Wholesaler, buy or sell up to 5 u of ISO at the new price, 10 HT?');
		assert.equal(buy.help, "You pay 10 HT each, from 1 to 5. This doesn't move the price.");
		assert.equal(sell.max, 4);
		assert.equal(sell.amountLabel, 'Amount to sell (u)');
		assert.notEqual(sell.key, buy.key);
		assert.deepEqual(sell.ships.map(ship => ship.name), ['Wayfarer', 'Lantern']);
		assert.deepEqual(validateTrade(sell, '4', ['3', '1']).body, { amount: 4, ships: [{ name: 'Wayfarer', units: 3 }, { name: 'Lantern', units: 1 }] });
		assert.equal(wholesaleForm(seen, VEGA, null), null);
		assert.equal(wholesaleForm(mine(game({ resolution: priceChanged() })), ME, null), null);
	});

	it('says why, to them alone, when they can trade nothing that way, and starts on a way they can (S05-4)', () => {
		const seen = (wholesaleMax) => ({ ...mine(game({ resolution: priceChanged() })), you: { ...mine(game()).you, wholesaleMax } });

		assert.equal(wholesaleForm(seen({ buy: 0, sell: 3 }), ME, null).type, 'SELL');
		assert.equal(wholesaleForm(seen({ buy: 0, sell: 3 }), ME, 'BUY').cannot, "You can't afford any units at 10 HT.");
		assert.equal(wholesaleForm(seen({ buy: 2, sell: 0 }), ME, 'SELL').cannot, "You have no ISO in your ships in port at Mu Herculis, so you can't sell any.");
		assert.equal(wholesaleForm(seen({ buy: 0, sell: 0 }), ME, null).type, 'BUY');
	});
});

// Creator, 2026-12-20: the wholesale form starts on the way the price favours, judged against the good's price at the
// other systems, and says so.
describe('the wholesale price compared with the other systems', () => {
	const board = (prices) => Object.entries(prices).map(([id, price]) => ({ id, market: price === null ? [] : [{ goods: 'ISO', price }] }));
	const seen = (wholesaleMax, prices) => ({
		...mine(game({ resolution: priceChanged() })),
		board: board(prices),
		you: { ...mine(game()).you, wholesaleMax },
	});

	it("is high above the others' average, low below it, even at it; the good's own system and untraded ones are left out", () => {
		const high = wholesalePrice(seen({ buy: 5, sell: 4 }, { MU_HERCULIS: 3, TAU_CETI: 6, BETA_HYDRI: 9, SIGMA_DRACONIS: null }));
		assert.deepEqual({ level: high.level, low: high.low, high: high.high }, { level: 'high', low: 6, high: 9 });
		assert.equal(high.note, 'ISO is 6–9 HT at the other systems: 10 HT is a good price to sell.');
		assert.equal(wholesalePrice(seen({ buy: 5, sell: 4 }, { TAU_CETI: 12, BETA_HYDRI: 14 })).note, 'ISO is 12–14 HT at the other systems: 10 HT is a good price to buy.');
		assert.equal(wholesalePrice(seen({ buy: 5, sell: 4 }, { TAU_CETI: 8, BETA_HYDRI: 12 })).note, 'ISO is 8–12 HT at the other systems.');
		assert.equal(wholesalePrice(seen({ buy: 5, sell: 4 }, { TAU_CETI: 10 })).note, 'ISO is 10 HT at the other systems.');
		assert.equal(wholesalePrice(seen({ buy: 5, sell: 4 }, { MU_HERCULIS: 10 })), null);
		assert.equal(wholesalePrice(mine(game({ resolution: priceChanged() }))), null);
	});

	it('starts the form on Sell at a high price with goods to sell, on Buy at a low one, else as before', () => {
		const highPrice = { TAU_CETI: 6, BETA_HYDRI: 8 };
		const lowPrice = { TAU_CETI: 12, BETA_HYDRI: 14 };
		assert.equal(wholesaleForm(seen({ buy: 5, sell: 4 }, highPrice), ME, null).type, 'SELL');
		assert.equal(wholesaleForm(seen({ buy: 5, sell: 0 }, highPrice), ME, null).type, 'BUY');
		assert.equal(wholesaleForm(seen({ buy: 5, sell: 4 }, lowPrice), ME, null).type, 'BUY');
		assert.equal(wholesaleForm(seen({ buy: 0, sell: 4 }, lowPrice), ME, null).type, 'SELL');
		assert.equal(wholesaleForm(seen({ buy: 5, sell: 4 }, { TAU_CETI: 10 }), ME, null).type, 'BUY');
		assert.equal(wholesaleForm(seen({ buy: 5, sell: 4 }, highPrice), ME, 'BUY').type, 'BUY');
		assert.equal(wholesaleForm(seen({ buy: 5, sell: 4 }, highPrice), ME, null).priceNote, 'ISO is 6–8 HT at the other systems: 10 HT is a good price to sell.');
		assert.equal(wholesaleForm(seen({ buy: 5, sell: 4 }, {}), ME, null).priceNote, '');
	});
});

// E06-S06 (R49): my warehouse at the good's system is another place to load and unload, beside my ships in port there.
describe('a trader with a warehouse there (E06-S06)', () => {
	const warehouse = (cargo = { ISO: 4 }, cargoUsed = 4) => ({ system: 'MU_HERCULIS', cargo, cargoUsed, cargoSpaces: 10 });
	/** [base] seen by me with a warehouse at Mu Herculis, and with no ships in port there if [noShips]. */
	function withWarehouse(base, { noShips = false, ...options } = {}, held = warehouse()) {
		const seen = mine(base, options);
		const players = noShips
			? seen.players.map(p => p.id !== ME ? p : { ...p, ships: p.ships.map(ship => ({ ...ship, location: 'SPACE' })) })
			: seen.players;
		return { ...seen, players, you: { ...seen.you, warehouses: [held] } };
	}

	it('labels the warehouse like a ship', () => {
		assert.equal(warehouseLabel(warehouse()), 'Warehouse \u2014 ISO 4 \u00b7 cargo 4 / 10 used');
		assert.equal(warehouseLabel({ cargo: {}, cargoUsed: 0, cargoSpaces: 20 }), 'Warehouse \u2014 empty \u00b7 cargo 0 / 20 used');
	});

	it('lists it after the ships in port, with what it holds and its free space', () => {
		const form = tradeForm(withWarehouse(game({ resolution: awaitingMe() })), ME);

		assert.deepEqual(form.ships.map(place => place.name), ['Wayfarer', 'Lantern', 'Warehouse']);
		assert.equal(form.ships[2].label, 'Warehouse \u2014 ISO 4 \u00b7 cargo 4 / 10 used');
		assert.equal(form.ships[2].holding, 4);
		assert.equal(form.ships[2].free, 6);
		assert.equal(form.ships[2].warehouse, true);
		assert.equal(form.shipsLegend, 'Your ships in port and warehouse at Mu Herculis');
	});

	it('is the only place when my ships are away, and then needs no "no ship" note (R49)', () => {
		const form = tradeForm(withWarehouse(game({ resolution: awaitingMe() }), { noShips: true }), ME);

		assert.deepEqual(form.ships.map(place => place.name), ['Warehouse']);
		assert.equal(form.noShip, '');
	});

	it('ignores a warehouse at another system', () => {
		const seen = withWarehouse(game({ resolution: awaitingMe() }), {}, { ...warehouse(), system: 'TAU_CETI' });

		assert.deepEqual(tradeForm(seen, ME).ships.map(place => place.name), ['Wayfarer', 'Lantern']);
	});

	it('keeps CHIPS and FOOD unlimited in a warehouse (R42)', () => {
		const chips = { ...game({ resolution: { ...awaitingMe({ type: 'BUY', price: 3 }), good: { ...CHIPS, system: 'MU_HERCULIS' } } }) };
		const form = tradeForm(withWarehouse(chips, { tradeMax: 30 }, warehouse({}, 10)), ME);

		assert.equal(form.ships[2].free, Infinity);
		assert.equal(lostUnits(form, 30, [0, 0, 30]), 0);
	});

	it('splits a sell across ships and warehouse by what each holds, and a buy into free space, ships first', () => {
		const sell = tradeForm(withWarehouse(game({ resolution: awaitingMe() }), { tradeMax: 15 }), ME);
		const buy = tradeForm(withWarehouse(game({ resolution: awaitingMe({ type: 'BUY', price: 11 }) }), { tradeMax: 20 }), ME);

		assert.deepEqual(defaultSplit(sell, 15), [3, 8, 4]);
		// Wayfarer has 7 free spaces, Lantern 2 and the warehouse 6
		assert.deepEqual(defaultSplit(buy, 15), [7, 2, 6]);
		// 20 u: the 15 that fit, and the 5 beyond go on the first place, where they're lost, as for ships alone
		assert.deepEqual(defaultSplit(buy, 20), [12, 2, 6]);
	});

	it('warns when a buy will not fit, naming the warehouse too', () => {
		const buy = tradeForm(withWarehouse(game({ resolution: awaitingMe({ type: 'BUY', price: 11 }) }), { tradeMax: 20 }), ME);

		assert.equal(lossWarning(buy, 20, [7, 2, 11]), 'Only 15 u fit in the ships and warehouse you chose; the rest will be lost.');
		assert.equal(lossWarning(buy, 15, [7, 2, 6]), '');
	});

	it('warns that everything is lost only with neither a ship nor a warehouse there (R23)', () => {
		const buy = tradeForm(withWarehouse(game({ resolution: awaitingMe({ type: 'BUY', price: 11 }) }), { noShips: true, tradeMax: 6 }), ME);

		assert.equal(lossWarning(buy, 6, [6]), '');
		assert.equal(lossWarning({ ...buy, ships: [] }, 6, []), 'You have no ship in port at Mu Herculis, so everything you buy will be lost.');
	});

	it('checks the split like the server and sends the warehouse apart from the ships', () => {
		const sell = tradeForm(withWarehouse(game({ resolution: awaitingMe() }), { tradeMax: 15 }), ME);

		assert.deepEqual(validateTrade(sell, '15', ['3', '8', '4']), {
			body: { amount: 15, ships: [{ name: 'Wayfarer', units: 3 }, { name: 'Lantern', units: 8 }], warehouse: 4 },
		});
		assert.deepEqual(validateTrade(sell, '15', ['3', '8', '5']), { error: 'Your warehouse has only 4 ISO.', field: 2 });
		assert.deepEqual(validateTrade(sell, '15', ['3', '8', '3']), { error: "Your ships' and warehouse's units must add up to 15.", field: 0 });
		assert.deepEqual(validateTrade(sell, '15', ['3', '8', 'x']), {
			error: 'Enter a whole number of units, 0 or more, for each ship and your warehouse.',
			field: 2,
		});
	});

	it('sends no warehouse field when the player has none there', () => {
		const sell = tradeForm(mine(game({ resolution: awaitingMe() })), ME);

		assert.equal('warehouse' in validateTrade(sell, '5', ['3', '2']).body, false);
	});

	it('says where they have nothing to sell once a warehouse is there too', () => {
		const empty = tradeForm(withWarehouse(game({ resolution: awaitingMe() }), { tradeMax: 0 }), ME);

		assert.equal(empty.cannot, "You have no ISO in your ships in port or warehouse at Mu Herculis, so you can't sell any.");
	});

	it('serves the wholesale step the same way', () => {
		const seen = { ...withWarehouse(game({ resolution: priceChanged() })), you: { ...withWarehouse(game()).you, wholesaleMax: { buy: 5, sell: 4 } } };
		const sell = wholesaleForm(seen, ME, 'SELL');

		assert.deepEqual(sell.ships.map(place => place.name), ['Wayfarer', 'Lantern', 'Warehouse']);
		assert.equal(sell.shipsLegend, 'Your ships in port and warehouse at Mu Herculis');
		assert.deepEqual(validateTrade(sell, '4', ['0', '0', '4']).body, { amount: 4, ships: [{ name: 'Wayfarer', units: 0 }, { name: 'Lantern', units: 0 }], warehouse: 4 });
	});
});

describe('the Limpy ask (R108; creator, 2026-11-26: decide with everything in view)', () => {
	const FOOD = { system: 'MU_HERCULIS', systemName: 'Mu Herculis', goods: 'FOOD' };
	const MU_POLY = { system: 'MU_HERCULIS', systemName: 'Mu Herculis', goods: 'POLY' };
	const asked = {
		...game({ queue: [ISO, POLY, FOOD, MU_POLY] }),
		board: [{ id: 'MU_HERCULIS', market: [{ goods: 'ISO', price: 9, indicator: -9 }, { goods: 'FOOD', price: 4, indicator: 0 }, { goods: 'POLY', price: 6, indicator: 2 }] }],
		you: {
			limpyAsk: { system: 'MU_HERCULIS', systemName: 'Mu Herculis', goods: 'ISO' },
			ships: [{ name: 'Kestrel', cargo: { ISO: 3, FOOD: 7 }, cargoSpaces: 8, cargoUsed: 3 }],
			warehouses: [],
		},
	};
	asked.turn.publicOffers = [
		{ playerId: VEGA, system: 'MU_HERCULIS', goods: 'ISO', type: 'BUY', price: 11 },
		{ playerId: VEGA, system: 'MU_HERCULIS', goods: 'FOOD', type: 'SELL', price: 3 },
		{ playerId: VEGA, system: 'TAU_CETI', goods: 'POLY', type: 'SELL', price: 5 },
		{ playerId: ME, system: 'MU_HERCULIS', goods: 'POLY', type: 'BUY', price: 5 },
	];
	asked.players = asked.players.map(p => (p.id === ME ? { ...p, ships: [{ name: 'Kestrel', system: 'MU_HERCULIS', location: 'PORT' }] }
		: p.id === ALTAIR ? { ...p, marketPositions: [{ system: 'MU_HERCULIS', goods: 'POLY', tier: 'DICTATOR' }] } : p));

	it('lists the good asked about, then the other goods still to resolve at his system, each with price, S/D, units and offers', () => {
		const briefing = limpyBriefing(asked, ME);

		assert.equal(briefing.systemName, 'Mu Herculis');
		assert.deepEqual(briefing.goods.map(g => [g.goods, g.now, g.price, g.indicator, g.units, g.limpyCan, g.limpyNot]), [
			['ISO', true, 9, 'S/D −9', 3, true, null],
			['FOOD', false, 4, 'S/D 0', 7, true, null],
			['POLY', false, 6, 'S/D +2', 0, false, 'another player is Dictator'],
		]);
		assert.deepEqual(briefing.goods[0].offers, [{ who: 'Vega Lines', type: 'BUY', typeName: 'Buy', price: 11 }]);
		assert.deepEqual(briefing.goods[2].offers, [{ who: 'You', type: 'BUY', typeName: 'Buy', price: 5 }]);
	});

	it('says Limpy can\'t take a later good the viewer placed an offer for (creator, 2026-11-28)', () => {
		const free = { ...asked, players: asked.players.map(p => ({ ...p, marketPositions: [] })) };
		const poly = limpyBriefing(free, ME).goods.find(g => g.goods === 'POLY');
		assert.deepEqual([poly.limpyCan, poly.limpyNot], [false, 'you placed an offer for it']);
	});

	it('is nothing when the viewer isn\'t asked', () => {
		assert.equal(limpyBriefing({ ...asked, you: { ...asked.you, limpyAsk: null } }, ME), null);
	});
});
