/*
 * Pure helpers for undoing an action nobody else has acted on yet (D41). They read `you.undoable` and `turn.phase` from
 * GET /api/games/{id} (BACKWARD_COMPATIBILITY.md §6). The server decides what can be undone and why not; these only word it.
 */

/** Until when an action can be undone, for the question before it: said in place of "It can't be undone.". */
export const UNDO_UNTIL_DONE = "You can undo it until you're done with opportunities.";

const NOTES = {
	OPPORTUNITY: "Until you press I'm done with opportunities, you can undo these.",
	INVESTMENT: 'Until Investment closes, you can undo these. It closes as soon as everyone is done.',
};

/** What the money does when it's undone: "you get 200 HT back", "you pay 100 HT back", or null when no money moved. */
function moneyText(money) {
	if (money === 0) {
		return null;
	}
	return money > 0 ? `you get ${money} HT back` : `you pay ${-money} HT back`;
}

/** The viewer's undoable actions, newest first: `{ id, label, detail, blocked }`, [blocked] saying why one can't be undone now, or null. */
export function undoRows(game) {
	return (game.you?.undoable ?? []).map(action => ({
		id: action.id,
		label: action.label,
		detail: moneyText(action.money),
		blocked: action.blocked ?? null,
	}));
}

/** The line over the list: until when they can be undone in this phase. */
export function undoNote(game) {
	return NOTES[game.turn?.phase] ?? '';
}
