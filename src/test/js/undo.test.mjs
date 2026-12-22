import assert from 'node:assert/strict';
import { describe, it } from 'node:test';

import { undoNote, undoRows } from '../../main/resources/static/js/undo.js';

const game = (undoable, phase = 'INVESTMENT') => ({ turn: { phase }, you: { undoable } });

describe('undoing an action (D41)', () => {
	it('says what each action was and what undoing it does to the money', () => {
		assert.deepEqual(undoRows(game([
			{ id: 3, label: 'Loan of 100 HT', money: -100, blocked: null },
			{ id: 2, label: 'New ship Comet', money: 210, blocked: 'Undo or repay your loan first: it was given against this.' },
			{ id: 1, label: 'Cargo module stored from Wayfarer', money: 0, blocked: null },
		])), [
			{ id: 3, label: 'Loan of 100 HT', detail: 'you pay 100 HT back', blocked: null },
			{ id: 2, label: 'New ship Comet', detail: 'you get 210 HT back', blocked: 'Undo or repay your loan first: it was given against this.' },
			{ id: 1, label: 'Cargo module stored from Wayfarer', detail: null, blocked: null },
		]);
	});

	it('lists nothing for a spectator or without anything to undo', () => {
		assert.deepEqual(undoRows({ turn: { phase: 'INVESTMENT' } }), []);
		assert.deepEqual(undoRows(game([])), []);
	});

	it('says until when, by phase', () => {
		assert.match(undoNote(game([], 'OPPORTUNITY')), /done with opportunities/);
		assert.match(undoNote(game([])), /Until Investment closes/);
		assert.equal(undoNote(game([], 'TRADING')), '');
	});
});
