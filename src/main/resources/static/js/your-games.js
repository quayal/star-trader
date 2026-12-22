/*
 * "Your games": since R142 the server lists every game the player is in (GET /api/my-games), so a new
 * browser or address still finds a started game. This browser also remembers the games it opened, in
 * localStorage next to the session token, most recent first, only so the Deck can go back to the last
 * one (E02-S05 follow-up); a game that answers 403 or 404 is forgotten.
 */

import { lengthText } from './game.js';

export const GAMES_KEY = 'starTrader.games';
export const MAX_REMEMBERED_GAMES = 10;

const STATUS_NAMES = { LOBBY: 'In the lobby', RUNNING: 'Running', FINISHED: 'Finished' };

function defaultStorage() {
	try {
		return globalThis.localStorage ?? null;
	} catch {
		return null;
	}
}

/** The remembered game ids, most recent first; empty when storage is blocked or holds something else. */
export function rememberedGames(storage = defaultStorage()) {
	try {
		const ids = JSON.parse(storage?.getItem(GAMES_KEY) ?? '[]');
		return Array.isArray(ids) ? ids.filter(id => typeof id === 'string') : [];
	} catch {
		return [];
	}
}

function save(ids, storage) {
	try {
		storage?.setItem(GAMES_KEY, JSON.stringify(ids));
	} catch {
		// Storage blocked: the list just isn't kept.
	}
}

export function rememberGame(id, storage = defaultStorage()) {
	save([id, ...rememberedGames(storage).filter(other => other !== id)].slice(0, MAX_REMEMBERED_GAMES), storage);
}

export function forgetGame(id, storage = defaultStorage()) {
	save(rememberedGames(storage).filter(other => other !== id), storage);
}

export function latestGame(storage = defaultStorage()) {
	return rememberedGames(storage)[0] ?? null;
}

/**
 * One "Your games" row from a GET /api/my-games summary (R142): a running game says which turn it's on. Plain text only:
 * the page puts it in with textContent.
 */
export function gameRow(game) {
	const length = game.status === 'RUNNING' && game.turn ? `Turn ${game.turn} of ${game.turns}` : lengthText(game.turns);
	return {
		href: `/#game/${encodeURIComponent(game.id)}`,
		status: STATUS_NAMES[game.status] ?? game.status,
		details: `${length} · ${game.corporations.join(', ')}`,
	};
}

/** The game the Deck opens when this browser remembers none (R142): the player's only running game, or null. */
export function onlyRunningGame(games) {
	const running = games.filter(game => game.status === 'RUNNING');
	return running.length === 1 ? running[0].id : null;
}
