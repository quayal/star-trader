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
