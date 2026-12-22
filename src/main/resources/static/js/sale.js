/*
 * Pure helpers for choosing what to sell (D39): a loan falling due or a fine the player's cash doesn't cover, and offers of a
 * warehouse, factory or ship to another player. They read `you.loanDue`, `you.fineOwed`, `you.assetOffers`, `you.warehouses`,
 * `you.factorySales`, `you.ships`, `turn.fineOwedBy` and `players` from GET /api/games/{id} (BACKWARD_COMPATIBILITY.md §6).
 * The server decides every sale; these only word and arrange what it sent.
 */

export const SELL_FIRST_TEXT = 'Sell what you choose first: ships (Fleet), warehouse blocks or factory units (here), or something to another player below.';

/** Whether the viewer may sell now: in Investment, or in Control while the game waits for them to pay a fine. */
export function canSell(game) {
	if (game.status !== 'RUNNING') {
		return false;
	}
	return game.turn?.phase === 'INVESTMENT' || (game.turn?.phase === 'CONTROL' && game.you?.fineOwed != null);
}

/**
 * The warning while a loan falls due this Investment, or null: what it takes and what the viewer has, and, when short,
 * that done waits until they've sold something (or have nothing left to sell).
 */
export function loanDueText(game) {
	const due = game.you?.loanDue;
	if (due == null) {
		return null;
	}
	const money = game.you.money;
	if (money >= due) {
		return `Your loan of ${due} HT falls due when this Investment closes. It's paid from your cash (${money} HT), so keep that much.`;
	}
	return `Your loan of ${due} HT falls due when this Investment closes and you have ${money} HT. You can't be done until you have it, or have nothing left to sell; whatever is still short then is written off. ${SELL_FIRST_TEXT}`;
}

/** What the fined viewer is told while Control waits for them, or null. */
export function fineText(game) {
	const fine = game.you?.fineOwed;
	if (fine == null) {
		return null;
	}
	return `Your fine is ${fine} HT and you have ${game.you.money} HT. Control waits for you. ${SELL_FIRST_TEXT} With nothing left to sell, paying gives what you have and the rest is written off.`;
}

/** The top bar's words while Control waits for a fine, "Vega Lines selling to pay a fine", or null. */
export function fineWaitText(game) {
	const id = game.status === 'RUNNING' && game.turn?.phase === 'CONTROL' ? game.turn.fineOwedBy : null;
	const player = id && game.players.find(p => p.id === id);
	return player ? `${player.corporationName} selling to pay a fine` : null;
}

/**
 * What the viewer may offer another player, `{ value, label, body }`: each warehouse, factory and ship, whole. [body] is the
 * asset's part of POST /api/games/{id}/asset-offers.
 */
export function assetChoices(game) {
	const you = game.you;
	if (!you) {
		return [];
	}
	const systemName = id => game.board.find(system => system.id === id)?.name ?? id;
	return [
		...(you.ships ?? []).map(ship => ({ value: `SHIP|${ship.name}`, label: `Ship ${ship.name}`, body: { kind: 'SHIP', ship: ship.name } })),
		...(you.warehouses ?? []).map(warehouse => ({
			value: `WAREHOUSE|${warehouse.system}`,
			label: `Warehouse at ${warehouse.systemName} (${warehouse.blocks} ${warehouse.blocks === 1 ? 'block' : 'blocks'}, with what it stores)`,
			body: { kind: 'WAREHOUSE', system: warehouse.system },
		})),
		...(you.factorySales ?? []).map(factory => ({
			value: `FACTORY|${factory.system}|${factory.goods}`,
			label: `${factory.goods} factory at ${systemName(factory.system)} (${factory.units} u)`,
			body: { kind: 'FACTORY', system: factory.system, goods: factory.goods },
		})),
	];
}

/** The players the viewer may sell to: every other one still in the game. */
export function buyerChoices(game, viewerId) {
	return game.players.filter(player => player.id !== viewerId && !player.eliminated)
		.map(player => ({ value: player.id, label: player.corporationName }));
}

function corporation(game, id) {
	return game.players.find(player => player.id === id)?.corporationName ?? 'Another player';
}

/** The viewer's open offers, each `{ id, text, mine }`: [mine] for one they made (they may withdraw it), else one made to them. */
export function assetOfferRows(game, viewerId) {
	return (game.you?.assetOffers ?? []).map(offer => offer.sellerId === viewerId
		? { id: offer.id, mine: true, text: `You offer ${offer.name} to ${corporation(game, offer.buyerId)} for ${offer.price} HT.` }
		: { id: offer.id, mine: false, text: `${corporation(game, offer.sellerId)} offers you ${offer.name} for ${offer.price} HT.` });
}

/** The question before buying offer [offer] (`askFirst`'s argument). */
export function buyAssetQuestion(game, offer) {
	const what = offer.kind === 'SHIP' ? 'with its cargo, crew and passengers' : offer.kind === 'WAREHOUSE' ? 'with everything stored in it' : 'with all its units';
	return {
		title: `Do you want to buy ${offer.name}?`,
		text: `${offer.price} HT to ${corporation(game, offer.sellerId)}, ${what}. A warehouse or factory joins yours there, if you have one. It can't be undone.`,
		yes: `Yes, buy for ${offer.price} HT`,
	};
}

/** The question before paying the fine: with cash short and nothing left to sell, the rest is written off. */
export function payFineQuestion(game) {
	const fine = game.you?.fineOwed ?? 0;
	const money = game.you?.money ?? 0;
	return {
		title: 'Do you want to pay the fine now?',
		text: money >= fine ? `${fine} HT from your cash.` : `You have ${money} HT of ${fine} HT. If you have nothing left to sell, you pay that and the rest is written off; otherwise you'll be asked to sell first.`,
		yes: 'Yes, pay',
	};
}
