import assert from 'node:assert/strict';
import { describe, it } from 'node:test';

import { NODE_POSITIONS } from '../../main/resources/static/js/board.js';
import { jumpPercentLevel, mapFocusText, miniMapNodes, shipRoutes } from '../../main/resources/static/js/map-focus.js';

const ME = 'p1';

// Playtest 2026-11-30: the map on the Market and Jumps screens, following what the player is looking at.
function game() {
	return {
		board: [
			{ id: 'GAMMA_LEPORIS', name: 'Gamma Leporis' },
			{ id: 'BETA_HYDRI', name: 'Beta Hydri' },
			{ id: 'TAU_CETI', name: 'Tau Ceti' },
		],
		players: [
			{ id: ME, ships: [{ name: 'Falcon', system: 'TAU_CETI', location: 'PORT' }, { name: 'Solace', system: 'TAU_CETI', location: 'SPACE' }] },
			{ id: 'p2', ships: [{ name: 'Spark', system: 'BETA_HYDRI', location: 'PORT' }] },
		],
		you: {
			id: ME,
			ships: [
				{ name: 'Falcon', jumpChances: { GAMMA_LEPORIS: { target: 6, percent: 72 }, BETA_HYDRI: { target: 9, percent: 28 } } },
				{ name: 'Solace', jumpChances: {} },
			],
		},
	};
}

describe('shipRoutes', () => {
	it('runs from the ship\'s system to each destination, its own chance in % at the middle', () => {
		const routes = shipRoutes(game(), ME, 'Falcon');
		const [tx, ty] = NODE_POSITIONS.TAU_CETI;
		const [gx, gy] = NODE_POSITIONS.GAMMA_LEPORIS;

		assert.deepEqual(routes.map(r => [r.from, r.to, r.chance, r.level]), [
			['TAU_CETI', 'GAMMA_LEPORIS', 72, 'mid'],
			['TAU_CETI', 'BETA_HYDRI', 28, 'low'],
		]);
		assert.deepEqual([routes[0].x1, routes[0].y1, routes[0].x2, routes[0].y2], [tx, ty, gx, gy]);
		assert.deepEqual([routes[0].x, routes[0].y], [(tx + gx) / 2, (ty + gy) / 2]);
	});

	it('draws nothing without a ship, for another player\'s ship, or with no chances', () => {
		assert.deepEqual(shipRoutes(game(), ME, null), []);
		assert.deepEqual(shipRoutes(game(), ME, 'Spark'), []);
		assert.deepEqual(shipRoutes(game(), ME, 'Solace'), []);
	});
});

describe('jumpPercentLevel', () => {
	it('is high from 75%, low under 40%, mid between', () => {
		assert.deepEqual([90, 75, 74, 40, 39].map(jumpPercentLevel), ['high', 'high', 'mid', 'mid', 'low']);
	});
});

describe('mapFocusText', () => {
	it('says whose chances the arrows show and which systems are marked', () => {
		assert.equal(mapFocusText(game(), ME, { ship: 'Falcon', marked: 'BETA_HYDRI', hover: 'GAMMA_LEPORIS' }),
			'Lines: Falcon\'s jump chances from Tau Ceti, in %. Marked: Beta Hydri. Pointed at: Gamma Leporis.');
		assert.equal(mapFocusText(game(), ME, { ship: null, marked: 'TAU_CETI', hover: null }),
			'Arrows: base jump chances, before crew and Safe jump. Marked: Tau Ceti.');
		assert.equal(mapFocusText(game(), ME, {}), 'Arrows: base jump chances, before crew and Safe jump.');
	});
});

describe('miniMapNodes', () => {
	it('gives each system its place, initials, the viewer\'s ships there and its role in the focus', () => {
		const nodes = miniMapNodes(game(), ME, { ship: 'Falcon', marked: 'BETA_HYDRI', hover: 'GAMMA_LEPORIS' });

		assert.deepEqual(nodes.map(n => [n.id, n.code, n.yours, n.state]), [
			['GAMMA_LEPORIS', 'GL', 0, 'hover'],
			['BETA_HYDRI', 'BH', 0, 'marked'],
			['TAU_CETI', 'TC', 2, 'origin'],
		]);
		assert.deepEqual([nodes[2].x, nodes[2].y], NODE_POSITIONS.TAU_CETI);
		assert.equal(nodes[2].label, 'Tau Ceti: 2 of your ships, Falcon jumps from here');
		assert.equal(nodes[1].label, 'Beta Hydri, marked');
		assert.equal(miniMapNodes(game(), ME, { ship: 'Spark' })[2].label, 'Tau Ceti: 2 of your ships');
		const one = game();
		one.players[0].ships.pop();
		assert.equal(miniMapNodes(one, ME, {})[2].label, 'Tau Ceti: your ship');
	});
});
