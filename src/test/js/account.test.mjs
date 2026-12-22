import assert from 'node:assert/strict';
import { describe, it } from 'node:test';

import { ACCOUNT_SHOWN, accountLines, moneyReceivedTexts, sendMoneyQuestion } from '../../main/resources/static/js/account.js';

describe('accountLines (playtest, 2026-11-20)', () => {
	const ledger = [
		{ turn: 4, reason: 'Sold 6 ISO at Tau Ceti', amount: 72, credit: true },
		{ turn: 4, reason: 'Loan interest', amount: -3, credit: false },
	];

	it('shows credits green with a plus and debits red with a minus, newest first', () => {
		assert.deepEqual(accountLines({ you: { ledger } }, false), {
			shown: [
				{ turn: 'T4', reason: 'Sold 6 ISO at Tau Ceti', amount: '+72', tone: 'rise' },
				{ turn: 'T4', reason: 'Loan interest', amount: '−3', tone: 'fall' },
			],
			more: 0,
		});
	});

	it('shows the newest few until expanded', () => {
		const long = Array.from({ length: ACCOUNT_SHOWN + 3 }, (_, n) => ({ turn: 1, reason: `M${n}`, amount: n + 1, credit: true }));
		assert.equal(accountLines({ you: { ledger: long } }, false).more, 3);
		assert.equal(accountLines({ you: { ledger: long } }, true).shown.length, ACCOUNT_SHOWN + 3);
	});

	it('shows nothing for a response without a ledger', () => {
		assert.deepEqual(accountLines({ you: {} }, false), { shown: [], more: 0 });
	});
});

describe('sending money to another player (D44)', () => {
	const game = { players: [{ id: 'p1', corporationName: 'Orion Freight' }, { id: 'p2', corporationName: 'Vega Lines' }], you: { money: 300 } };

	it('asks first, naming who gets it and what is left', () => {
		assert.deepEqual(sendMoneyQuestion(game, 'p2', ' 120 '), {
			amount: 120,
			to: 'Vega Lines',
			title: 'Do you want to send 120 HT to Vega Lines?',
			text: "You'd have 180 HT left. It can't be undone, and the game won't make them pay it back.",
			yes: 'Yes, send 120 HT',
		});
	});

	it('refuses what is not an amount they have', () => {
		for (const text of ['', '0', '-5', '1.5', 'ten']) {
			assert.equal(sendMoneyQuestion(game, 'p2', text).error, 'Enter a whole number of HT, 1 or more.');
		}
		assert.equal(sendMoneyQuestion(game, 'p2', '301').error, 'You have 300 HT.');
		assert.equal(sendMoneyQuestion(game, '', '10').error, 'Choose another player to send money to.');
	});
});

describe('being sent money (D44)', () => {
	const received = (from, amount) => ({ turn: 2, reason: `Received from ${from}`, amount, credit: true });
	const sale = { turn: 1, reason: 'Sold 6 ISO at Tau Ceti', amount: 72, credit: true };

	it('tells of each new transfer to the viewer, oldest first, and of nothing else', () => {
		const spent = { turn: 2, reason: 'Sent to Vega Lines', amount: -5, credit: false };
		assert.deepEqual(moneyReceivedTexts([sale], [received('Kessler Cargo', 20), spent, received('Vega Lines', 50), sale]), [
			'Vega Lines sent you 50 HT. Only the two of you can see this.',
			'Kessler Cargo sent you 20 HT. Only the two of you can see this.',
		]);
		assert.deepEqual(moneyReceivedTexts([], [received('Vega Lines', 50)]).length, 1);
	});

	it('says nothing when nothing is new, and tells of the same amount sent again', () => {
		const once = [received('Vega Lines', 50), sale];
		assert.deepEqual(moneyReceivedTexts(once, once), []);
		assert.equal(moneyReceivedTexts(once, [received('Vega Lines', 50), ...once]).length, 1);
	});

	it('copes with the oldest lines dropping off a full ledger', () => {
		assert.equal(moneyReceivedTexts([received('Vega Lines', 50), sale], [received('Vega Lines', 7), received('Vega Lines', 50)]).length, 1);
	});
});
