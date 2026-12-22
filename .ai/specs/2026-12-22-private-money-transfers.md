# Sending money to another player

**Date:** 2026-12-22 · **Status:** built on `feat/your-games-and-playtest-fixes` · **Decision:** D44

## Why

The creator: "Add also option to transfer money between players (like player loans or bribes, not guarded by the game but only
by interested parties). This is private info."

## Rules

- Any amount from 1 HT up to the sender's cash, to any player still in the game, in any phase and on anyone's turn.
- The game doesn't know what it was for: no terms, no reminder, no repayment. Paying back is another transfer.
- Private to the two of them (R29): nothing in the log; a line in each one's account, and a pop-up for the receiver if they
  have the game open.
- Final, so it asks first (D38, D42).
- Money the game is about to collect stays: an initiative bid until Bidding closes (it's paid without a second look at
  cash, so sending it away would leave the player below zero), a loan falling due this Investment (D39), and a fine Control
  waits for. Others may send the fined player money.
- Left to the players on purpose: sending cash away in the turns before a loan falls due, or to raise someone's borrowing cap.
  The creator confirmed the first (2026-12-22): it doesn't break the original board game's rules.

## Where each rule lives (engineering standards §13)

| Rule | Data | Where |
|---|---|---|
| amount is whole, positive, within cash less what's promised | the sender's money | `Player.sendMoney` |
| what's promised: the bid while Bidding is open | the turn's bids and phase | `Turn.promisedBy` |
| not while their fine waits | the turn's fine | `Turn.requireNoFineOwedBy` |
| a loan falling due stays covered | the sender's loan | `Player.checkSpendingAllowed` (D39) |
| who can receive; moving it from one to the other | several players | `Game.sendMoney` |
