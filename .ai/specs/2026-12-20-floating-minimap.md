# The mini-map floats in the top-right corner

**Date:** 2026-12-20 · **Status:** built on `feat/your-games-and-playtest-fixes`, awaiting the creator's look · **Decision:** D36 (amends D35)

## Why

The creator wants the mini-map out of the side columns of Market (Bidding) and Jumps. Instead it should float in the
window's top-right corner, small and light, and grow when the mouse is on it. Today it is a card in the side column
(`2026-11-30-map-on-phase-screens.md`, D35). It takes the column's top 280 px and pushes "Your ships" (Jumps)
and the inspector (Market) down.

**This undoes two things D35 left out.** They were left out for these reasons, and this proposal has to answer each one:

| D35's reason | Answer here |
|---|---|
| Hover-to-expand "pops up as the mouse crosses the screen, covers what's being read" | It opens only after the pointer rests on it for a moment (open delay), and it grows from a small corner. It never opens because the pointer passes over it. |
| "Doesn't exist on touch or the keyboard" | Hover only adds detail. The click/tap → big map and the M key stay as they are. Keyboard focus expands it like hover does. |
| A corner mini-map "covered the Jumps table's 'Jump here' buttons and the Market inspector's offer form" | The top bar keeps space free for it, and Market's sticky inspector stops below it. See "What it may cover". |

## What

### Collapsed (always on Market and Jumps while the game runs)

- `position: fixed`, top-right: `top`/`right` = `--space-panel`, above the page content (z-index below dialogs and toasts).
- About **120 × 110 px**: the ring with no title. Edges as hairlines, systems as dots, a dot for your ships, the focus
  ringed (origin / marked / pointed at, as now) and the route line. The system initials go: at 120 px they would be 9 px
  text. Only a small "M" keycap shows in a corner.
- Light: `--surface-panel` at about 85% opacity with a backdrop blur, a hairline `--border-subtle` border, no glow. It
  should look like part of the window frame, not a card.
- It keeps following the screen as it does now (`map-focus.js` stays as it is): the selected ship, the destination you
  chose, and the row you point at.

### Expanded (pointer resting on it, or keyboard focus)

- It grows down and to the left from the same corner, to about **360 px** wide, in 150 ms (`--duration-hover`; none
  under reduced motion).
- It shows what the big map shows, at a smaller size: initials, **the focused ship's own jump chances as coloured routes
  with their % in a pill** (`shipRoutes`), and the line saying what it shows (`mapFocusText`). Then you rarely need the big
  map while choosing a jump.
- **Open delay of 250 ms**, **close delay of 300 ms** after the pointer leaves, so a pointer crossing on its way to the
  top bar doesn't open it, and a small slip off the edge doesn't snap it shut.
- `@media (hover: hover)` only. On touch there is no expanded state.
- Click / tap / Enter / M opens the big map dialog, as today. Escape closes it.

### What it may cover

- **Top of the page:** while the mini-map shows, the top bar gets right padding equal to its collapsed width, so the
  corporation name, the done buttons and the status strip wrap before reaching it
  (`body:has(#minimap:not([hidden])) .topbar`).
- **Market, scrolled:** the inspector is sticky at the top of the right column, which is the same corner. Its sticky `top`
  becomes the mini-map's collapsed height plus a gap, so the offer form is never under it.
- **Jumps, scrolled:** the Destinations table's last column ("Jump here") is the one at risk. With six systems the table
  usually fits under the top bar without scrolling. Check this in the browser at 1280 × 800. If a row's button can go
  under the mini-map, the Destinations panel gets right padding of the collapsed width at ≥ 901 px.
- **Expanded** covers more, but only while the player is pointing at the map itself, so nothing under it is being used.

### Narrow screens (≤ 900 px, one column)

No floating map: the corner is where the inspector's bottom sheet and the top bar wrap. It stays the small "Map M"
button that opens the big map, as now, placed at the end of the top bar instead of in the side column.

## Changes

- `index.html`: the `#minimap` markup stays one element. It moves out of `#jumps-map-host` / `#market-map-host` (both
  removed), and `updateMap` stops re-parenting it. The `.jumps__side .map-host` / `.market__side` sticky rules go.
- `index.html` CSS: `.minimap` becomes the fixed corner chip, with `.minimap.is-expanded` for the expanded state. The
  hover delay sits in a small open/close timer (a class toggle, not a CSS `:hover`), so the delays work and focus can
  use the same state.
- `miniMapSvg` takes a `size` ('collapsed' | 'expanded'). Expanded adds initials and the route pills from `shipRoutes`.
  This is pure drawing; `map-focus.js` gets no new logic beyond maybe a test for the expanded node set.
- Product brief: a new decision row amending D35 ("the mini-map floats in the top-right corner and expands on hover;
  hover-to-expand allowed with an open delay, keyboard focus and click as equivalents"). D35's row gets a pointer to it.
- `docs/design-system.md`: one line on the floating chip, the only element pinned to the window besides toasts.

## Verification

- In the browser at 1440 × 900 and 1280 × 800, on Jumps and Market, scrolled to the top and to the bottom. Nothing you
  can click is under the collapsed chip. The expanded map shows the routes and their %.
- Move the pointer across the corner fast: it doesn't open. Rest on it: it opens after about ¼ s.
- Tab to it: it expands; Enter opens the big map; Escape returns.
- At ≤ 900 px: no floating chip, and "Map M" sits in the top bar.
- `./gradlew build` with Docker running, `skipped="0"`. `./gradlew jsTest`.

## Left out

- The floating map on other screens (Deck has its own map; Fleet, Assets, etc. don't need it for a decision). It is
  easy to add later: it's one list, `MAP_VIEWS`.
- Pinning it open, or dragging it to another corner.
- Choosing a jump destination by clicking a system on the expanded map (still not chosen, as in D35).

## As built (2026-12-20)

- Checked in headless Chrome at 1440 × 900, 1280 × 800 and 800 × 900 on a two-player game. Closed at 100 ms of hover,
  open at 500 ms, closed again 500 ms after leaving. Keyboard focus opens it, blur closes it, and M opens the big map
  (the mini-map closes first). It sits under a modal's backdrop.
- With no ship's chances to draw (Market with no ship chip pressed), the open mini-map says "Pick one of your ships to see
  its jump chances". It doesn't use the big map's "Arrows: base jump chances", because the mini-map draws no arrows.
- Jumps: at 1280 × 800, scrolled to the end, the first row is still below the chip (top ~232 px, chip bottom 126 px), so
  the Destinations panel got no right padding. On a window under ~700 px tall, a row's "Jump here" can pass under the
  chip. Pad the panel if that shows up in play.
- Creator, after seeing it: lighter initials on the open map (weight 400, not 700), and small initials on the closed
  chip too (about 10 px on screen, weight 500), instead of dots alone.
- Creator, later the same day (D37): the mini-map on every game screen but the Command Deck (`MAP_VIEWS`). System details
  ring their system; Trading rings the system of the good being resolved. Checked on Jumps, System, Corporations. Out of
  scope here but decided at the same time: the wholesale form starts on Sell or Buy depending on the price (D37,
  `wholesalePrice` in `js/trading.js`).
