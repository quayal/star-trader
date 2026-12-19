# Playtest fixes: agents lost to pirates, and the offer warning with a warehouse

**Date:** 2026-12-19 · **Status:** implemented on `feat/your-games-and-playtest-fixes` · **Rules:** R107 (revised), R49

The creator's feedback from the 2026-11-29 playtest.

## 1. Agents aboard a ship lost to pirates are lost with it

**Before:** pirates (E12) storm a system's Port. A ship that rolls 1–3 is lost through `Player.confiscateShip`, which
drops its agents into the Port, as R107 says for "a ship destroyed in Port".

**Creator, 2026-12-19:** "When a ship is lost due to pirate attack, the agent on the ship should be lost too."

**Now:** a ship lost to pirates goes like a ship destroyed in battle (`Player.loseShip`). Its agents are killed and
leave the game, and the public line says so ("1 agent aboard Starfarer was killed"), as after a battle. R107 is
revised to match. A ship confiscated by security (R117, R128) or sold still drops its agents at its location.

## 2. No "no ship here" warning where the player's warehouse has room

**Before:** the offer form on the Market and System details warned "You have no ship here…" whenever the player had no
ship at the system, even with a warehouse there. Yet a warehouse counts as presence for Trading (R49). The offers check
on the Deck already counted the warehouse.

**Now:** the form doesn't warn when the player has a warehouse at the system with free space. With a full warehouse
and no ship there, it says so instead: "Your warehouse here is full: a won buy is lost unless a ship with free space
jumps here before Trading." With neither, the old warning stays.

## 3. "Done with the news" in the top bar

**Before:** the button sat at the bottom of the News screen, under the tip-offs and announcements.

**Creator, 2026-12-19:** "make the button done with the news at the top, like done with investment".

**Now:** it's in the top bar's done area beside "I'm done investing", on the Deck, System details, Opportunity,
Infrastructure and News screens. Once pressed, the bar says "Done with the news: Jumps start once everyone is." The top
bar also shows the done area on the News screen in other phases, so "I'm done investing" is there too. A refused press
shows in the top bar's message.
