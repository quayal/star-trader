/*
 * The Loan box on the Assets screen (R90–R95): what the viewer owes, the interest each turn, and when it is paid, as plain
 * sentences with the figures that matter in bold. It reads `you.loan` from GET /api/games/{id}: `loan` is the open loan or
 * null, `interestDue` and `interestPaid` say where this turn's interest stands (BACKWARD_COMPATIBILITY.md §6). The server
 * decides everything; this only words it.
 */

const plain = text => ({ text, strong: false });
const bold = text => ({ text, strong: true });

/**
 * The turn the loan is collected when its Investment closes (R94): the server's `dueTurn`, or, from a server that doesn't
 * send it, the last turn of interest: this one plus the turns left, less one when this turn's interest is still to come.
 */
function dueTurn(loan, turn) {
	return loan.dueTurn ?? turn + loan.turnsLeft - 1;
}

/**
 * The box's lines for [loan] (`you.loan.loan`) with [state] (`you.loan`) in turn [turn], each a list of `{ text, strong }`
 * parts, and a [note]; null without an open loan.
 */
export function loanBox(loan, state, turn) {
	if (!loan) {
		return null;
	}
	const left = loan.turnsLeft === 0 ? 'none left' : `${loan.turnsLeft} ${loan.turnsLeft === 1 ? 'turn' : 'turns'} left`;
	const lines = [
		[plain('You owe '), bold(`${loan.amount} HT`)],
		[plain('Interest '), bold(`${loan.interest} HT`), plain(` a turn, ${left}`)],
		[plain('The loan is paid in full in '), bold(`turn ${dueTurn(loan, turn)}`), plain(', as Investment closes')],
	];
	if (state?.interestDue) {
		lines.push([plain(`Turn ${turn}’s interest is `), bold(state.interestPaid ? 'paid' : 'due in Investment')]);
	}
	return { lines, note: `Repaying early costs ${loan.repayment} HT. An open loan is subtracted from your final money.` };
}

/**
 * The top bar's warning (D43), or '': from the turn before the loan is collected until it is, while the viewer's cash doesn't
 * cover it with the interest still to come. A loan due after the game's last turn is never collected (R95), so it gets none.
 */
export function loanShortWarning(game) {
	const state = game.you?.loan;
	const loan = state?.loan;
	const turn = game.turn?.number;
	if (game.status !== 'RUNNING' || !loan || turn === undefined) {
		return '';
	}
	const due = dueTurn(loan, turn);
	if (turn < due - 1 || due > game.turns) {
		return '';
	}
	// Once Investment has closed, this turn's interest is settled: paid, or already added to the amount (R92).
	const settled = state.interestPaid || game.turn.phase === 'CONTROL';
	const payments = Math.max(0, loan.turnsLeft - (settled ? 1 : 0));
	const interest = payments * loan.interest;
	const needed = loan.amount + interest;
	const money = game.you.money;
	if (money >= needed) {
		return '';
	}
	const when = turn < due ? `next turn (turn ${due})` : 'this turn';
	const what = interest > 0 ? `${needed} HT with interest` : `${needed} HT`;
	return `Your loan is due ${when}, as Investment closes: ${what}. You have ${money} HT, ${needed - money} HT short.`;
}
