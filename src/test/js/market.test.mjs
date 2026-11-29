import assert from 'node:assert/strict';
import { describe, it } from 'node:test';

import {
	cellMatches,
	changeText,
	changeTone,
	holdings,
	marketColumns,
	marketDetail,
	marketMatrix,
	offersCheck,
	outlets,
	outletsText,
	saturationHint,
	warningsFor,
} from '../../main/resources/static/js/market.js';

const ME = 'me';

function market(goods, price, indicator, extra = {}) {
	return { goods, price, indicator, lastChange: 0, buyCeiling: price + 7 < 20 ? price + 7 : null, sellFloor: price - 6 > 1 ? price - 6 : null, ...extra };
}

const BOARD = [
	{ id: 'TAU_CETI', name: 'Tau Ceti', market: [market('FOOD', 7, 3, { lastChange: 2 }), market('ISO', 4, -9)] },
	{ id: 'BETA_HYDRI', name: 'Beta Hydri', market: [market('FOOD', 14, -2, { lastChange: -1 }), market('ISO', 9, 0)] },
	{ id: 'MU_HERCULIS', name: 'Mu Herculis', market: [market('FOOD', 9, 0), market('ISO', 11, 2)] },
];

function game({ offers = [], cargo = { FOOD: 6, ISO: 2 }, cargoUsed = 8, warehouses = [], phase = 'BIDDING', shipLocation = 'PORT', positions = [], passengers = [] } = {}) {
	return {
		status: 'RUNNING',
		board: BOARD,
		turn: { number: 3, phase, jumpedShips: [] },
		log: [
			{ turn: 2, text: 'trade', trade: { playerId: ME, system: 'TAU_CETI', goods: 'FOOD', type: 'BUY', units: 4, price: 5 } },
			{ turn: 3, text: 'News: Food +3 at Beta Hydri' },
		],
		players: [
			{
				id: ME,
				corporationName: 'Orion Freight',
				marketPositions: positions,
				ships: [{ name: 'Wayfarer', system: 'TAU_CETI', systemName: 'Tau Ceti', location: shipLocation }],
			},
			{ id: 'vega', corporationName: 'Vega Lines', marketPositions: [{ system: 'BETA_HYDRI', goods: 'FOOD', tier: 'WHOLESALER' }], ships: [] },
		],
		you: {
			id: ME,
			money: 40,
			ships: [{
				name: 'Wayfarer',
				cargo,
				cargoUsed,
				cargoSpaces: 8,
				jumpChances: { BETA_HYDRI: { target: 7, percent: 58 }, MU_HERCULIS: { target: 10, percent: 92 } },
			}],
			warehouses,
			offers,
			passengerGroups: passengers,
			expeditions: [],
			tipOffs: [],
		},
	};
}

const offer = (system, systemName, goods, type, price) => ({ system, systemName, goods, type, price });

describe('Market: holdings and columns (criteria 5, 11)', () => {
	it('lists each ship and warehouse with what it holds and its free space', () => {
		const chips = holdings(game({ warehouses: [{ system: 'BETA_HYDRI', systemName: 'Beta Hydri', cargo: { POLY: 10 }, cargoUsed: 10, cargoSpaces: 20 }] }), ME);
		assert.deepEqual(chips.map(chip => chip.text), [
			'Wayfarer · Tau Ceti Port · FOOD 6, ISO 2 · free 0/8',
			'Warehouse · Beta Hydri · POLY 10 · free 10/20',
		]);
		assert.equal(chips[0].canJump, true);
		assert.deepEqual(chips.map(chip => chip.id), ['ship:Wayfarer', 'warehouse:BETA_HYDRI']);
	});

	it('says what is where now and the best reach elsewhere', () => {
		const columns = marketColumns(game(), ME);
		assert.deepEqual(columns.map(c => [c.name, c.presence, c.reach]), [
			['Tau Ceti', 'Wayfarer (Port)', 'here'],
			['Beta Hydri', '', 'reach 58% (Wayfarer)'],
			['Mu Herculis', '', 'reach 92% (Wayfarer)'],
		]);
	});

	it('has no reach once the ships can no longer jump this turn', () => {
		assert.equal(marketColumns(game({ phase: 'TRADING' }), ME)[1].reach, '—');
	});
});

describe('Market: the matrix (criteria 3, 4, 6)', () => {
	it('gives each cell its price, move, lean, stock, tier and offer', () => {
		const rows = marketMatrix(game({ offers: [offer('TAU_CETI', 'Tau Ceti', 'FOOD', 'BUY', 7)], positions: [{ system: 'TAU_CETI', goods: 'FOOD', tier: 'RETAILER' }] }), ME);
		const food = rows.find(row => row.goods === 'FOOD');
		const tau = food.cells[0];
		assert.deepEqual([tau.price, tau.change, tau.held, tau.tier, tau.offer, tau.level.key], [7, '▲2', 6, 'R', 'Buy 7', 'high-supply']);
		assert.equal(food.cells[1].change, '▼1');
		assert.equal(rows.find(row => row.goods === 'CHIPS').cells.every(cell => !cell.traded), true);
	});

	it('marks the row\'s cheapest and dearest market and gives the spread for its column', () => {
		const rows = marketMatrix(game(), ME);
		const food = rows.find(row => row.goods === 'FOOD');
		assert.deepEqual(food.cells.map(cell => [cell.cheapest, cell.dearest]), [[true, false], [false, true], [false, false]]);
		assert.deepEqual(food.spread, { from: 'Tau Ceti', low: 7, to: 'Beta Hydri', high: 14, gap: 7 });
		assert.equal(rows.find(row => row.goods === 'CHIPS').spread, null);
	});

	it('steps each price 0–4 by its place between the row\'s lowest and highest', () => {
		const rows = marketMatrix(game(), ME);
		assert.deepEqual(rows.find(row => row.goods === 'FOOD').cells.map(cell => cell.priceStep), [0, 4, 1]);
		assert.deepEqual(rows.find(row => row.goods === 'ISO').cells.map(cell => cell.priceStep), [0, 3, 4]);
	});

	it('gives no step or spread when a good costs the same everywhere', () => {
		const flat = { ...game(), board: BOARD.map(system => ({ ...system, market: [market('FOOD', 8, 0)] })) };
		const food = marketMatrix(flat, ME).find(row => row.goods === 'FOOD');
		assert.deepEqual(food.cells.map(cell => cell.priceStep), [null, null, null]);
		assert.equal(food.spread, null);
	});

	it('says a Dictator offers in Trading', () => {
		const food = marketMatrix(game({ positions: [{ system: 'TAU_CETI', goods: 'FOOD', tier: 'DICTATOR' }] }), ME).find(row => row.goods === 'FOOD');
		assert.equal(food.cells[0].dictator, true);
	});

	it('dims, never removes, the cells where the viewer holds none of the good', () => {
		const g = game();
		const columns = marketColumns(g, ME);
		const iso = marketMatrix(g, ME).find(row => row.goods === 'ISO').cells;
		assert.deepEqual(iso.map((cell, i) => cellMatches('goods', cell, columns[i])), [true, false, false]);
		assert.deepEqual(iso.map((cell, i) => cellMatches('all', cell, columns[i])), [true, true, true]);
		assert.equal(iso.length, 3);
	});

	it('writes a move as a triangle and a number', () => {
		assert.deepEqual([changeText(2), changeText(-1), changeText(0)], ['▲2', '▼1', '—']);
	});

	it('colours a rise green and a fall red (playtest, 2026-11-27)', () => {
		assert.deepEqual([changeTone(2), changeTone(-1), changeTone(0)], ['rise', 'fall', '']);
	});
});

describe('Market: the inspector (criteria 8–10)', () => {
	it('gives the market, last trades, public tiers, news and the viewer\'s side', () => {
		const detail = marketDetail(game(), ME, 'BETA_HYDRI', 'FOOD');
		assert.equal(detail.indicator, 'S/D −2');
		assert.deepEqual(detail.wholesalers, ['Vega Lines']);
		assert.deepEqual(detail.news, ['News: Food +3 at Beta Hydri']);
		assert.deepEqual(detail.elsewhere, ['FOOD: 6 on Wayfarer at Tau Ceti (reach 58%)']);
		assert.equal(detail.cash, 40);
		assert.equal(detail.free, null);
		assert.deepEqual(marketDetail(game(), ME, 'TAU_CETI', 'FOOD').lastTrades, ['Orion Freight bought 4 at 5']);
	});

	it('says where an offer stops counting, from the server\'s R15 limits', () => {
		assert.equal(saturationHint({ buyCeiling: 11, sellFloor: 4 }), 'Buy above 11 or sell below 4 moves no further');
		assert.equal(saturationHint({ buyCeiling: 11, sellFloor: null }), 'Buy above 11 moves no further');
		assert.equal(saturationHint({ buyCeiling: null, sellFloor: null }), '');
	});
});

describe('Market: the offers check (criterion 12)', () => {
	it('warns when an offer relies on a jump, or nothing can be there', () => {
		const g = game({ offers: [offer('BETA_HYDRI', 'Beta Hydri', 'FOOD', 'SELL', 14)] });
		assert.deepEqual(offersCheck(g, ME).map(w => w.text), ['Relies on Wayfarer reaching Beta Hydri (58%).']);
		const stuck = game({ phase: 'BIDDING', shipLocation: 'SHIPYARD', offers: [offer('BETA_HYDRI', 'Beta Hydri', 'FOOD', 'BUY', 14)] });
		assert.deepEqual(offersCheck(stuck, ME).map(w => w.text), ['Nothing of yours can be there. A won buy is lost (R23).']);
	});

	it('names the ship that carries the goods a sell relies on, not the likeliest jumper (playtest, 2026-11-29)', () => {
		// Spark jumps to Beta Hydri more often but is empty; the FOOD is on Wayfarer
		const g = game({ offers: [offer('BETA_HYDRI', 'Beta Hydri', 'FOOD', 'SELL', 14)] });
		g.players[0].ships.push({ name: 'Spark', system: 'MU_HERCULIS', systemName: 'Mu Herculis', location: 'PORT' });
		g.you.ships.push({ name: 'Spark', cargo: {}, cargoUsed: 0, cargoSpaces: 8, jumpChances: { BETA_HYDRI: { target: 11, percent: 97 } } });
		assert.deepEqual(offersCheck(g, ME).map(w => w.text), ['Relies on Wayfarer reaching Beta Hydri (58%).']);
		// a buy of ISO needs space, which only Spark has
		g.you.offers = [offer('BETA_HYDRI', 'Beta Hydri', 'ISO', 'BUY', 4)];
		g.you.ships[1].jumpChances.BETA_HYDRI.percent = 40;
		assert.deepEqual(offersCheck(g, ME).map(w => w.text), ['Relies on Spark reaching Beta Hydri (40%).']);
	});

	it('warns about a sell with nothing to sell and a buy with no space', () => {
		const g = game({ offers: [offer('TAU_CETI', 'Tau Ceti', 'ISO', 'BUY', 4), offer('TAU_CETI', 'Tau Ceti', 'FOOD', 'SELL', 9)], cargo: {}, cargoUsed: 8 });
		assert.deepEqual(offersCheck(g, ME).map(w => w.text), [
			'No free space can reach Tau Ceti; overflow is lost (R16).',
			'Nothing to sell: no FOOD at Tau Ceti, and no ship with FOOD can reach it.',
		]);
	});

	it('warns when the offers span more systems than the viewer can cover', () => {
		const g = game({ offers: [offer('BETA_HYDRI', 'Beta Hydri', 'FOOD', 'SELL', 14), offer('MU_HERCULIS', 'Mu Herculis', 'FOOD', 'SELL', 9)] });
		assert.equal(offersCheck(g, ME).at(-1).text, 'Offers in 2 systems, but you can cover at most 1 this turn.');
	});

	it('says nothing about offers that can be carried out', () => {
		assert.deepEqual(offersCheck(game({ offers: [offer('TAU_CETI', 'Tau Ceti', 'FOOD', 'SELL', 9)] }), ME), []);
	});
});

describe('Market: warnings on the market they are about (2026-11-28 criterion 5)', () => {
	it('keys each offer\'s warnings to its system and good, and the set\'s to none', () => {
		const g = game({ offers: [offer('BETA_HYDRI', 'Beta Hydri', 'FOOD', 'SELL', 14), offer('MU_HERCULIS', 'Mu Herculis', 'FOOD', 'SELL', 9)] });
		const check = offersCheck(g, ME);
		assert.deepEqual(warningsFor(check, 'BETA_HYDRI', 'FOOD'), ['Relies on Wayfarer reaching Beta Hydri (58%).']);
		assert.deepEqual(warningsFor(check, 'TAU_CETI', 'FOOD'), []);
		assert.deepEqual([check.at(-1).system, check.at(-1).goods], [null, null]);
	});
});

describe('Market: where a holding sells (2026-11-28 criterion 6)', () => {
	it('lists a ship\'s goods at its system and every system it can reach, dearest first', () => {
		const found = outlets(game(), ME, 'ship:Wayfarer');
		assert.deepEqual(found.filter(o => o.goods === 'FOOD').map(o => [o.system, o.price, o.percent, o.best]), [
			['BETA_HYDRI', 14, 58, true],
			['MU_HERCULIS', 9, 92, false],
			['TAU_CETI', 7, null, false],
		]);
		assert.deepEqual(found.filter(o => o.best).map(o => [o.goods, o.system]), [['FOOD', 'BETA_HYDRI'], ['ISO', 'MU_HERCULIS']]);
	});

	it('keeps a ship that can no longer jump, and a warehouse, to their own system', () => {
		assert.deepEqual(outlets(game({ phase: 'TRADING' }), ME, 'ship:Wayfarer').map(o => o.system), ['TAU_CETI', 'TAU_CETI']);
		const stored = game({ warehouses: [{ system: 'BETA_HYDRI', systemName: 'Beta Hydri', cargo: { ISO: 3 }, cargoUsed: 3, cargoSpaces: 20 }] });
		assert.deepEqual(outlets(stored, ME, 'warehouse:BETA_HYDRI').map(o => [o.system, o.goods, o.percent]), [['BETA_HYDRI', 'ISO', null]]);
	});

	it('says it in a sentence, or that there is nothing to sell', () => {
		assert.equal(outletsText(game(), ME, 'ship:Wayfarer'),
			'Wayfarer: FOOD 6 sells best at Beta Hydri 14 (58%), then Mu Herculis 9 (92%), Tau Ceti 7 (here); '
			+ 'ISO 2 sells best at Mu Herculis 11 (92%), then Beta Hydri 9 (58%), Tau Ceti 4 (here).');
		assert.equal(outletsText(game({ cargo: {}, cargoUsed: 0 }), ME, 'ship:Wayfarer'), 'Wayfarer holds nothing to sell.');
		assert.equal(outletsText(game(), ME, null), '');
	});
});

describe('Market: passengers (creator, 2026-11-28)', () => {
	const toMu = { ship: 'Wayfarer', to: 'MU_HERCULIS', toName: 'Mu Herculis', groups: 2, penalty: 20 };

	it('says on the ship\'s chip where its passengers are due and what missing them costs', () => {
		const [chip] = holdings(game({ passengers: [toMu] }), ME);
		assert.equal(chip.passengers, '2 passenger groups due in Mu Herculis Port (20 HT if missed)');
		assert.equal(holdings(game(), ME)[0].passengers, '');
	});

	it('names in a system\'s column whose passengers are due there', () => {
		const columns = marketColumns(game({ passengers: [toMu, { ...toMu, groups: 1, penalty: 10 }] }), ME);
		assert.deepEqual(columns.map(c => c.passengers), ['', '', 'Passengers due: Wayfarer 3']);
	});

	it('warns when an offer is covered only by a ship whose passengers are due elsewhere', () => {
		const sell = offer('BETA_HYDRI', 'Beta Hydri', 'FOOD', 'SELL', 14);
		const check = offersCheck(game({ offers: [sell], passengers: [toMu] }), ME);
		assert.deepEqual(warningsFor(check, 'BETA_HYDRI', 'FOOD'), [
			'Relies on Wayfarer reaching Beta Hydri (58%).',
			'Wayfarer\'s 2 passenger groups are due in Mu Herculis Port: 20 HT if it goes to Beta Hydri instead.',
		]);
		const here = offersCheck(game({ offers: [offer('TAU_CETI', 'Tau Ceti', 'FOOD', 'SELL', 9)], passengers: [toMu] }), ME);
		assert.deepEqual(here.map(w => w.text), ['Wayfarer\'s 2 passenger groups are due in Mu Herculis Port: 20 HT if it stays at Tau Ceti instead.']);
	});

	it('says nothing when the passengers are due where the offer is, or a warehouse covers it', () => {
		assert.deepEqual(offersCheck(game({ offers: [offer('MU_HERCULIS', 'Mu Herculis', 'FOOD', 'SELL', 9)], passengers: [toMu] }), ME)
			.filter(w => w.text.includes('passenger')), []);
		const stored = game({ offers: [offer('TAU_CETI', 'Tau Ceti', 'FOOD', 'SELL', 9)], passengers: [toMu],
			warehouses: [{ system: 'TAU_CETI', systemName: 'Tau Ceti', cargo: { FOOD: 3 }, cargoUsed: 0, cargoSpaces: 20 }] });
		assert.deepEqual(offersCheck(stored, ME), []);
	});
});
