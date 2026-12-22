import assert from 'node:assert/strict';
import { describe, it } from 'node:test';

import {
	assetChoices,
	assetOfferRows,
	buyAssetQuestion,
	buyerChoices,
	canSell,
	fineText,
	fineWaitText,
	loanDueText,
	payFineQuestion,
} from '../../main/resources/static/js/sale.js';

const players = [
	{ id: 'p1', corporationName: 'Ann Freight' },
	{ id: 'p2', corporationName: 'Gus Haulers' },
	{ id: 'p3', corporationName: 'Old Lines', eliminated: true },
];

function game({ phase = 'INVESTMENT', you = {}, turn = {} } = {}) {
	return {
		status: 'RUNNING',
		players,
		board: [{ id: 'TAU_CETI', name: 'Tau Ceti' }],
		turn: { phase, ...turn },
		you: { id: 'p1', money: 40, ships: [], warehouses: [], factorySales: [], assetOffers: [], ...you },
	};
}

describe('choosing what to sell (D39)', () => {
	it('sells in Investment, and in Control only while a fine waits', () => {
		assert.equal(canSell(game()), true);
		assert.equal(canSell(game({ phase: 'CONTROL' })), false);
		assert.equal(canSell(game({ phase: 'CONTROL', you: { fineOwed: 200 } })), true);
		assert.equal(canSell(game({ phase: 'TRADING' })), false);
	});

	it('warns of a loan falling due, and says done waits while short', () => {
		assert.equal(loanDueText(game()), null);
		assert.match(loanDueText(game({ you: { loanDue: 100, money: 140 } })), /^Your loan of 100 HT falls due when this Investment closes\. It's paid from your cash \(140 HT\)/);
		assert.match(loanDueText(game({ you: { loanDue: 100 } })), /you have 40 HT\. You can't be done until you have it, or have nothing left to sell/);
	});

	it('tells the fined player and the top bar that Control waits', () => {
		assert.equal(fineText(game()), null);
		assert.match(fineText(game({ phase: 'CONTROL', you: { fineOwed: 200 } })), /^Your fine is 200 HT and you have 40 HT\. Control waits for you\./);
		assert.equal(fineWaitText(game({ phase: 'CONTROL', turn: { fineOwedBy: 'p2' } })), 'Gus Haulers selling to pay a fine');
		assert.equal(fineWaitText(game({ phase: 'CONTROL' })), null);
	});

	it('lists every ship, warehouse and factory, whole, and the players still in the game', () => {
		const choices = assetChoices(game({ you: {
			ships: [{ name: 'Wayfarer' }],
			warehouses: [{ system: 'TAU_CETI', systemName: 'Tau Ceti', blocks: 2 }],
			factorySales: [{ system: 'TAU_CETI', goods: 'ISO', units: 3 }],
		} }));

		assert.deepEqual(choices.map(choice => choice.label), [
			'Ship Wayfarer',
			'Warehouse at Tau Ceti (2 blocks, with what it stores)',
			'ISO factory at Tau Ceti (3 u)',
		]);
		assert.deepEqual(choices[2].body, { kind: 'FACTORY', system: 'TAU_CETI', goods: 'ISO' });
		assert.deepEqual(buyerChoices(game(), 'p1'), [{ value: 'p2', label: 'Gus Haulers' }]);
	});

	it('words the offers made and received, and asks before buying', () => {
		const offers = [
			{ id: 1, sellerId: 'p1', buyerId: 'p2', kind: 'SHIP', name: 'Wayfarer', price: 120 },
			{ id: 2, sellerId: 'p2', buyerId: 'p1', kind: 'WAREHOUSE', name: 'the warehouse at Tau Ceti', price: 50 },
		];
		const g = game({ you: { assetOffers: offers } });

		assert.deepEqual(assetOfferRows(g, 'p1'), [
			{ id: 1, mine: true, text: 'You offer Wayfarer to Gus Haulers for 120 HT.' },
			{ id: 2, mine: false, text: 'Gus Haulers offers you the warehouse at Tau Ceti for 50 HT.' },
		]);
		assert.equal(buyAssetQuestion(g, offers[1]).title, 'Do you want to buy the warehouse at Tau Ceti?');
		assert.match(buyAssetQuestion(g, offers[1]).text, /^50 HT to Gus Haulers, with everything stored in it\./);
		assert.equal(payFineQuestion(game({ you: { fineOwed: 30 } })).text, '30 HT from your cash.');
	});
});
