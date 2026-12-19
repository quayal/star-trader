import assert from 'node:assert/strict';
import { describe, it } from 'node:test';

import { newsAnnouncements, newsDoneState, tipOffGroups, tipOffRows, turnHeading, unlearnedTipOffsWarning, waitingForNews } from '../../main/resources/static/js/news.js';

const ME = 'me';

function game({ phase = 'NEWS', tipOffs = [], doneNews = [], log = [] } = {}) {
	return {
		status: 'RUNNING',
		turn: { number: 3, phase, doneNews },
		players: [{ id: ME, corporationName: 'Orion Freight' }, { id: 'vega', corporationName: 'Vega Lines' }],
		you: { id: ME, tipOffs },
		log,
	};
}

describe('the News screen (R109–R110)', () => {
	const hidden = { slot: 3, need: 'CRIM 5', effectiveTurn: 5, learned: false, kind: null, details: null, taken: false, needRefusal: null };

	it('shows a tip-off’s need and turn to everyone and offers to learn it in News', () => {
		const [row] = tipOffRows(game({ tipOffs: [hidden] }));
		assert.equal(row.title, 'Tip-off #3');
		assert.equal(row.need, 'CRIM 5');
		assert.equal(row.effectiveTurn, 5);
		assert.equal(row.details, null);
		assert.deepEqual(row.learn, { enabled: true, reason: '', label: 'Learn (5 HT)' });
	});

	it('links a learned illegal-goods tip-off to the Guide\'s black-market table (creator, 2026-11-26)', () => {
		const goods = { ...hidden, learned: true, kind: 'OPPORTUNITY', details: 'Opportunity: buy drugs …', terms: { kind: 'ILLEGAL_GOODS', facts: [] } };
		assert.equal(tipOffRows(game({ tipOffs: [goods] }))[0].blackMarketGuide, true);
		assert.equal(tipOffRows(game({ tipOffs: [hidden] }))[0].blackMarketGuide, false);
	});

	it('says why it can’t be learned: the connection, or outside News', () => {
		const short = { ...hidden, needRefusal: 'You need CRIM 5 to learn this (yours: 3).' };
		assert.deepEqual(tipOffRows(game({ tipOffs: [short] }))[0].learn.reason, 'You need CRIM 5 to learn this (yours: 3).');
		assert.equal(tipOffRows(game({ phase: 'JUMPS', tipOffs: [hidden] }))[0].learn.reason, 'Tip-offs are learned in News.');
	});

	it('shows the details of a learned tip-off and no button', () => {
		const learned = { ...hidden, learned: true, kind: 'OPPORTUNITY', details: 'Opportunity: buy drugs …', taken: true };
		const [row] = tipOffRows(game({ tipOffs: [learned] }));
		assert.equal(row.details, 'Opportunity: buy drugs …');
		assert.equal(row.taken, 'Already taken');
		assert.equal(row.blackMarketGuide, false);
		assert.equal(row.learn, null);
	});

	it('lists every term of a learned opportunity, and none of one not learned (creator, 2026-11-25)', () => {
		const facts = ['Pick up exotic animals in Mu Herculis\'s Port and carry them to Epsilon Eridani\'s Port.', 'Legal: everyone is told you took it.'];
		const learned = { ...hidden, learned: true, kind: 'OPPORTUNITY', details: 'Opportunity: transport exotic animals …', terms: { facts } };

		assert.deepEqual(tipOffRows(game({ tipOffs: [learned] }))[0].facts, facts);
		assert.deepEqual(tipOffRows(game({ tipOffs: [hidden] }))[0].facts, []);
	});

	it('waits for the players not yet done, and lists this turn’s announcements', () => {
		assert.deepEqual(waitingForNews(game({ doneNews: ['vega'] }), ME), ['you']);
		assert.deepEqual(waitingForNews(game({ phase: 'JUMPS' }), ME), []);
		const log = [{ turn: 2, text: 'News: old' }, { turn: 3, text: 'Vega Lines chose 1st' }, { turn: 3, text: 'News: Epidemics' }];
		assert.deepEqual(newsAnnouncements(game({ log })), ['News: Epidemics']);
	});

	it('groups the tip-offs by the turn they take place or expire, soonest first (playtest, 2026-11-21)', () => {
		const at = (slot, effectiveTurn) => ({ ...hidden, slot, effectiveTurn });
		const groups = tipOffGroups(game({ tipOffs: [at(1, 6), at(2, 4), at(3, 3), at(4, 4)] }));
		assert.deepEqual(groups.map(group => group.heading), ['This turn (turn 3)', 'Next turn (turn 4)', 'Turn 6']);
		assert.deepEqual(groups.map(group => group.rows.map(row => row.slot)), [[3], [2, 4], [1]]);
		assert.deepEqual(tipOffGroups(game()), []);
	});

	it('names a turn relative to the current one', () => {
		assert.equal(turnHeading(3, 3), 'This turn (turn 3)');
		assert.equal(turnHeading(4, 3), 'Next turn (turn 4)');
		assert.equal(turnHeading(7, 3), 'Turn 7');
	});
});

describe('newsDoneState', () => {
	it('is pending until the player is done, then done, and null outside News (creator, 2026-12-19)', () => {
		assert.equal(newsDoneState(game(), ME), 'pending');
		assert.equal(newsDoneState(game({ doneNews: [ME] }), ME), 'done');
		assert.equal(newsDoneState(game({ phase: 'JUMPS' }), ME), null);
	});
});

describe('unlearnedTipOffsWarning', () => {
	const tipOff = (slot, extra = {}) => ({ slot, need: 'CRIM 5', effectiveTurn: 4, learned: false, ...extra });
	const withMoney = (g, money) => ({ ...g, you: { ...g.you, money } });

	it('names the tip-offs the player could still learn (creator, 2026-12-19)', () => {
		assert.equal(unlearnedTipOffsWarning(withMoney(game({ tipOffs: [tipOff(2)] }), 50)), 'You can still learn tip-off #2, 5 HT each.');
		assert.equal(unlearnedTipOffsWarning(withMoney(game({ tipOffs: [tipOff(2), tipOff(5)] }), 50)),
			'You can still learn 2 tip-offs (#2, #5), 5 HT each.');
	});

	it('says nothing when none can be learned: learned, taken, out of reach, no money, or not News', () => {
		const out = [tipOff(1, { learned: true }), tipOff(2, { taken: true }), tipOff(3, { needRefusal: 'Needs CRIM 5' })];
		assert.equal(unlearnedTipOffsWarning(withMoney(game({ tipOffs: out }), 50)), '');
		assert.equal(unlearnedTipOffsWarning(withMoney(game({ tipOffs: [tipOff(2)] }), 4)), '');
		assert.equal(unlearnedTipOffsWarning(withMoney(game({ phase: 'JUMPS', tipOffs: [tipOff(2)] }), 50)), '');
	});
});

