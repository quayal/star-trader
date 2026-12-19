# The map on the Market and Jumps screens

**Date:** 2026-11-30 · **Status:** implemented on `feat/map-on-phase-screens` · **Decision:** D35

## Why

A player who decides visually struggled on the Market (Bidding) and Jumps screens without the system map beside the
decision. Both screens' specs had kept the map on the Deck only (`implemented/2026-11-26-bidding-market-screen.md`,
`implemented/2026-11-26-jumps-screen-and-phase-rail.md`); the creator changed that.

## What

- **Mini-map** in the side column: under "Your ships" on Jumps (sticky while the destination table scrolls), above the
  inspector on Market (the two sticky together). Each system's initials, a dot where the viewer has ships, the focus
  outlined, and a route from the focused ship's system to the chosen or pointed-at one. One column (≤ 900 px): a
  "Map M" button.
- **Big map**: a click on the mini-map or M opens the Deck's map in a dialog; Escape closes it; a system's link leads to
  its details as on the Deck. It updates with the poll while open.
- **It follows the screen** (`js/map-focus.js`): Jumps: the selected ship, the chosen destination, the table row pointed
  at or focused. Market: the selected market's system, the pressed or pointed-at ship chip. With a ship, its own jump
  chances (crew and Safe jump included, `you.ships[].jumpChances`) replace the base arrows: a route to each destination,
  coloured high (≥ 75%), mid (≥ 40%) or low, with its % in a pill; the jump-modifier box goes (the chances include them).
  A line above the map says what it shows.

## Left out

- Hover-to-expand (the creator's first idea): it pops up as the mouse crosses the screen, covers what's being read, and
  doesn't exist on touch or the keyboard.
- Choosing a jump destination on the map (offered as an option; not chosen).
- A mini-map fixed to the window's corner: tried first, it covered the Jumps table's "Jump here" buttons and the
  Market inspector's offer form.
