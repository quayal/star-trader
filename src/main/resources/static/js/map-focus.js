/*
 * Pure helpers for the map on the Market and Jumps screens (playtest, 2026-11-30: a player who decides visually wants
 * the map beside the decision). The map follows what the player is looking at, the "focus":
 * `{ ship, marked, hover }`. [ship] is one of the viewer's ships, whose own jump chances (crew and Safe jump included,
 * from `you.ships[].jumpChances`) replace the base ones; [marked] is the system chosen on the screen (the Jumps
 * destination, the Market's selected column); [hover] the one being pointed at (a Jumps table row).
 */

import { NODE_POSITIONS, initials } from './board.js';

/** A ship's chance of a jump, in %, coloured like the base chances: high from 75, low under 40. */
export function jumpPercentLevel(percent) {
	if (percent >= 75) {
		return 'high';
	}
	return percent >= 40 ? 'mid' : 'low';
}

function ownShip(game, viewerId, shipName) {
	const placed = game.players.find(player => player.id === viewerId)?.ships.find(ship => ship.name === shipName);
	const yours = (game.you?.ships ?? []).find(ship => ship.name === shipName);
	return placed && yours ? { ...placed, jumpChances: yours.jumpChances ?? {} } : null;
}

function systemName(game, id) {
	return game.board.find(system => system.id === id)?.name ?? id;
}

/**
 * [shipName]'s own jumps as routes: a line from its system to each destination, `{ from, to, chance, level, x1, y1, x2,
 * y2, x, y }` in map units, [x], [y] the middle, where the chance in % goes; [] without one of the viewer's ships or chances.
 */
export function shipRoutes(game, viewerId, shipName) {
	const ship = shipName ? ownShip(game, viewerId, shipName) : null;
	const from = ship ? NODE_POSITIONS[ship.system] : null;
	if (!from) {
		return [];
	}
	return Object.entries(ship.jumpChances).filter(([to]) => NODE_POSITIONS[to]).map(([to, chance]) => {
		const [x2, y2] = NODE_POSITIONS[to];
		return {
			from: ship.system, to, chance: chance.percent, level: jumpPercentLevel(chance.percent),
			x1: from[0], y1: from[1], x2, y2, x: (from[0] + x2) / 2, y: (from[1] + y2) / 2,
		};
	});
}

/** The line under the big map saying what its arrows and marks show. */
export function mapFocusText(game, viewerId, focus) {
	const ship = focus?.ship ? ownShip(game, viewerId, focus.ship) : null;
	const parts = [ship && Object.keys(ship.jumpChances).length
		? `Lines: ${ship.name}'s jump chances from ${systemName(game, ship.system)}, in %.`
		: 'Arrows: base jump chances, before crew and Safe jump.'];
	if (focus?.marked) {
		parts.push(`Marked: ${systemName(game, focus.marked)}.`);
	}
	if (focus?.hover && focus.hover !== focus.marked) {
		parts.push(`Pointed at: ${systemName(game, focus.hover)}.`);
	}
	return parts.join(' ');
}

/**
 * The mini-map's systems: `{ id, code, x, y, yours, state, label }`. [code] is the name's initials ("GL"), [yours] how
 * many of the viewer's ships are there, [state] 'origin' (the focused ship's system), 'marked', 'hover' or ''.
 */
export function miniMapNodes(game, viewerId, focus) {
	const ships = game.players.find(player => player.id === viewerId)?.ships ?? [];
	const origin = focus?.ship ? ownShip(game, viewerId, focus.ship)?.system : null;
	return game.board.filter(system => NODE_POSITIONS[system.id]).map(system => {
		const yours = ships.filter(ship => ship.system === system.id).length;
		const state = system.id === focus?.hover ? 'hover' : system.id === focus?.marked ? 'marked' : system.id === origin ? 'origin' : '';
		const notes = [
			...(yours ? [yours === 1 ? 'your ship' : `${yours} of your ships`] : []),
			...(system.id === origin ? [`${focus.ship} jumps from here`] : []),
		];
		const flags = [...(system.id === focus?.marked ? ['marked'] : []), ...(system.id === focus?.hover ? ['pointed at'] : [])];
		const label = `${system.name}${notes.length ? `: ${notes.join(', ')}` : ''}${flags.length ? `, ${flags.join(', ')}` : ''}`;
		const [x, y] = NODE_POSITIONS[system.id];
		return { id: system.id, code: initials(system.name), x, y, yours, state, label };
	});
}
