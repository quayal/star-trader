/*
 * Pure helpers for the Deck's "Your account" panel (playtest, 2026-11-20): the viewer's own money movements, private like
 * their money (R29). The server sends them newest first as `you.ledger` ({ turn, reason, amount, credit }); credits show
 * green and debits red, with the sign beside the colour.
 */

/** How many movements show before "Show all". */
export const ACCOUNT_SHOWN = 10;

export const NO_MOVEMENTS_TEXT = 'No money has moved yet.';

/**
 * The movements to show, `{ shown: [{ turn: 'T4', reason, amount: '+72', tone: 'rise' | 'fall' }], more }`: the newest
 * [ACCOUNT_SHOWN] unless [expanded], and how many more there are.
 */
export function accountLines(game, expanded) {
	const ledger = game.you?.ledger ?? [];
	const lines = ledger.map(movement => ({
		turn: `T${movement.turn}`,
		reason: movement.reason,
		amount: `${movement.credit ? '+' : '−'}${Math.abs(movement.amount)}`,
		tone: movement.credit ? 'rise' : 'fall',
	}));
	const shown = expanded ? lines : lines.slice(0, ACCOUNT_SHOWN);
	return { shown, more: lines.length - shown.length };
}

/**
 * The question before sending [text] HT to the player [playerId] (D44, `askFirst`'s argument), or `{ error }` when the amount
 * can't be sent. The server also keeps back a bid, a loan falling due or a fine.
 */
export function sendMoneyQuestion(game, playerId, text) {
	const amount = /^\d+$/.test(text.trim()) ? Number(text) : 0;
	const to = game.players.find(player => player.id === playerId)?.corporationName;
	if (!to) {
		return { error: 'Choose another player to send money to.' };
	}
	if (amount < 1) {
		return { error: 'Enter a whole number of HT, 1 or more.' };
	}
	if (amount > game.you.money) {
		return { error: `You have ${game.you.money} HT.` };
	}
	return {
		amount,
		to,
		title: `Do you want to send ${amount} HT to ${to}?`,
		text: `You'd have ${game.you.money - amount} HT left. It can't be undone, and the game won't make them pay it back.`,
		yes: `Yes, send ${amount} HT`,
	};
}

const RECEIVED = 'Received from ';

/**
 * What to tell the viewer about money sent to them (D44) since [before], the ledger they last saw, newest first like [now]:
 * "Vega Lines sent you 50 HT. Only the two of you can see this.", oldest first.
 */
export function moneyReceivedTexts(before, now) {
	const same = (a, b) => a.turn === b.turn && a.reason === b.reason && a.amount === b.amount;
	// The old ledger continues the new one after its new lines; its own oldest lines may have dropped off the end.
	let added = 0;
	while (added < now.length && !now.slice(added).every((movement, index) => index < before.length && same(movement, before[index]))) {
		added += 1;
	}
	return now.slice(0, added).filter(movement => movement.credit && movement.reason.startsWith(RECEIVED)).reverse()
		.map(movement => `${movement.reason.slice(RECEIVED.length)} sent you ${movement.amount} HT. Only the two of you can see this.`);
}
