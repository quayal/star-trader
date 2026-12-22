import assert from 'node:assert/strict';
import { describe, it } from 'node:test';

import { loanBox, loanShortWarning } from '../../main/resources/static/js/loan-box.js';

const loan = { amount: 100, interest: 4, term: 4, turnsLeft: 2, fallsDue: false, repayment: 104, dueTurn: 5 };
const sentence = line => line.map(part => part.text).join('');
const bolded = line => line.filter(part => part.strong).map(part => part.text);

describe('the Loan box (R90–R95)', () => {
	it('shows nothing without an open loan', () => {
		assert.equal(loanBox(null, { loan: null }, 3), null);
		assert.equal(loanBox(undefined, undefined, 3), null);
	});

	it('words the amount, the interest and the turn it is paid, with the figures in bold', () => {
		const box = loanBox(loan, { loan, interestDue: true, interestPaid: false }, 4);

		assert.deepEqual(box.lines.map(sentence), [
			'You owe 100 HT',
			'Interest 4 HT a turn, 2 turns left',
			'The loan is paid in full in turn 5, as Investment closes',
			'Turn 4’s interest is due in Investment',
		]);
		assert.deepEqual(box.lines.map(bolded), [['100 HT'], ['4 HT'], ['turn 5'], ['due in Investment']]);
		assert.match(box.note, /Repaying early costs 104 HT/);
	});

	it('says paid once this turn’s interest is, and leaves the line out when none is due', () => {
		assert.equal(sentence(loanBox(loan, { loan, interestDue: true, interestPaid: true }, 4).lines.at(-1)), 'Turn 4’s interest is paid');
		assert.equal(loanBox(loan, { loan, interestDue: false, interestPaid: false }, 4).lines.length, 3);
	});

	it('works the due turn out when the server does not send it, never printing undefined', () => {
		const old = { ...loan, dueTurn: undefined };

		assert.equal(sentence(loanBox(old, { loan: old, interestDue: true }, 4).lines[2]), 'The loan is paid in full in turn 5, as Investment closes');
	});

	it('words one turn left and none left', () => {
		assert.equal(sentence(loanBox({ ...loan, turnsLeft: 1 }, null, 5).lines[1]), 'Interest 4 HT a turn, 1 turn left');
		assert.equal(sentence(loanBox({ ...loan, turnsLeft: 0 }, null, 6).lines[1]), 'Interest 4 HT a turn, none left');
	});
});

describe('the warning that a loan is due and cash is short (D43)', () => {
	const game = ({ number = 4, phase = 'BIDDING', money = 50, turns = 8, interestPaid = false, ...change } = {}) => ({
		status: 'RUNNING', turns, turn: { number, phase }, you: { money, loan: { loan: { ...loan, ...change }, interestDue: true, interestPaid } },
	});

	it('starts the turn before the loan is due, counting the interest still to come', () => {
		assert.equal(loanShortWarning(game({ number: 3, turnsLeft: 3 })), '');
		assert.equal(loanShortWarning(game()), 'Your loan is due next turn (turn 5), as Investment closes: 108 HT with interest. You have 50 HT, 58 HT short.');
	});

	it('stays in the turn it is due', () => {
		assert.equal(loanShortWarning(game({ number: 5, turnsLeft: 1 })), 'Your loan is due this turn, as Investment closes: 104 HT with interest. You have 50 HT, 54 HT short.');
		assert.equal(loanShortWarning(game({ number: 5, turnsLeft: 1, interestPaid: true })), 'Your loan is due this turn, as Investment closes: 100 HT. You have 50 HT, 50 HT short.');
	});

	it('goes once cash covers it', () => {
		assert.notEqual(loanShortWarning(game({ money: 107 })), '');
		assert.equal(loanShortWarning(game({ money: 108 })), '');
	});

	it("doesn't count this turn's interest twice once it is paid, or was added as Investment closed", () => {
		assert.match(loanShortWarning(game({ interestPaid: true })), /: 104 HT with interest\./);
		assert.match(loanShortWarning(game({ phase: 'CONTROL', amount: 104 })), /: 108 HT with interest\./);
	});

	it('says nothing without a loan, when the game ends before it is due, or once the game is over', () => {
		assert.equal(loanShortWarning({ ...game(), you: { money: 0, loan: null } }), '');
		assert.equal(loanShortWarning(game({ turns: 4 })), '');
		assert.notEqual(loanShortWarning(game({ turns: 5 })), '');
		assert.equal(loanShortWarning({ ...game(), status: 'FINISHED' }), '');
	});
});
