# "Your games" from the server

**Date:** 2026-12-19 · **Status:** implemented on `feat/your-games-and-playtest-fixes` · **Rule:** R142 (new) · **Builds on:** R119,
`implemented/2026-10-29-e02-s05-create-join-start-game.md` ("Your games" follow-up)

## Why

After the 2026-11-29 playtest the creator couldn't find the game again. It was still in the database: game
`ab1d54a0…`, RUNNING, on turn 8 of 20. But no screen led to it.

- The Lobby lists only games still in their lobby (R119), so a started game never shows there.
- "Your games" on s11 and the Deck's jump back to the last game read a list kept in the browser's `localStorage`
  (`static/js/your-games.js`). That list belongs to one browser and one address. The playtest ran over an ngrok URL, so
  `localhost:3000`, a new ngrok URL, another browser or cleared site data all start with an empty list. The game is then
  reachable only by typing `/#game/<id>`, and nobody knows the id.

The server already knows which games a player is in (`Game.hasPlayer`), so the list should come from it.

## What

- **R142, Your games:** every signed-in player sees every game they're a player in, with nothing remembered by the
  browser. That covers games in the lobby, running games and finished ones, eliminated players (R130) included. A game
  they only asked to join stays on the Lobby (R119), not here.
- **`GET /api/my-games`** returns the caller's games as summaries, never whole games: `id`, `status`, `turns`, the
  current turn's number (when running), the creator's corporation, and each player's corporation name. Running games
  come first, then lobbies, then finished games, each group by id. A row is a game the caller can open, so it never
  answers 403.
- **Domain:** a new `GameStore.gamesOf(email): List<Game>`, used by a `YourGamesService`. The membership rule stays
  with `Game.hasPlayer`.
- **DynamoDB:** the adapter scans the table for game items (`attribute_exists(creatorEmail)`, as `lobbies()` does) and
  the service keeps the ones the caller is in. Players are a list of maps, which a filter expression can't search. This
  is fine at playtest scale, as `lobbies()` already says. A membership index (`member#<email>#<gameId>` items, or a GSI)
  waits until there are enough games to matter.
- **Frontend:** s11's "Your games" panel shows the server's list: one request, not one per remembered id. Rows look as
  they do now (status badge, length, corporations), and a running game's row adds "turn 8 of 20". The Deck's "back to
  the last game" (`openLatestGame`) still prefers the browser's most recent game. When the browser has none, it opens
  the caller's only running game if there is exactly one. With several, it shows the Deck, which lists them all.
  `your-games.js` keeps its `localStorage` list only for that "most recent" choice.

## Tests

- `YourGamesService`: a player sees the games they're in, in each status, an eliminated player included. They don't see
  games they've only asked to join or aren't in. The order is as above.
- `DynamoDbGameStore.gamesOf` against DynamoDB Local: it finds games in every status, and skips non-game items
  (`session#…`, `log#…`, `notepad#…`).
- `GameControllerTest`: `/api/my-games` without a session answers 401; with one, it returns the summaries.
- JS: rows are built from a summary, and the Deck's fallback opens the single running game.

## Left out

- A membership index or GSI: not needed until there are many games.
- Leaving, hiding or archiving a finished game from the list.
- Showing other players' games or spectating games you're not in (A05 stays: only players see a game).

## Changed while building

- The store has `games()` (every game) instead of `gamesOf(email)`. `YourGamesService` keeps the caller's with
  `Game.hasPlayer`, so the membership rule stays out of the DynamoDB adapter. The order is `GameStatus.yourGamesRank`.
- The summary's fields are `id, status, turns, turn, creatorCorporation, corporations` (`BACKWARD_COMPATIBILITY.md`).
- The Deck's fallback runs on every visit to the home view, not only when the browser remembers a game, or it would never
  run for a new browser.

