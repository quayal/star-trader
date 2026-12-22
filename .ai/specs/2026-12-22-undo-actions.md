# Undoing what hasn't affected anyone else

**Date:** 2026-12-22 · **Status:** built on `feat/your-games-and-playtest-fixes` · **Decisions:** D41, D42 (amend D38)

## Why

The creator: "Players should be able to reverse actions that haven't affected other players yet. Specifically, it's buying
ships or factories, or taking loans in the same investment phase. Also, passengers and other opportunities become
irreversible when we hit `done with`."

## Rules

| When | Can be undone | Final |
|---|---|---|
| Investment, until it closes (done is only a readiness flag, D09) | ships, factory units, warehouse blocks, loans, modules, crews, repairs, module moves | when the last player is done |
| Opportunity, on the player's own turn | passengers, a taken opportunity, a fur sale, a completed delivery | "I'm done with opportunities" |

- **Never undoable:** anything that rolled dice (buying reputation, recruiting, sabotage, challenges, the expedition, the
  black market) and deals with other players. Also left final, because the request didn't name them: sales to the bank,
  loan interest and repayment, raising a connection, collecting output.
- **Each action is undone on its own**, in any order, for exactly what it changed. A dice roll or another player's deal in
  between doesn't stop it and isn't undone by it.
- **Refused, with the reason shown beside the disabled button**, while:
  - something it touched has changed since (goods now in the warehouse, a module added to the new ship);
  - agents are aboard a ship that would vanish, or passengers are booked on its seats;
  - the money it brought in is spent, or needed for a loan falling due (D39);
  - a loan was given against the ship or warehouse blocks it added (R90). Undo or repay the loan first; otherwise buying,
    borrowing and undoing would get around the cap.
- An opportunity whose taking is undone is free again for the next player.
- The undo is logged ("Undone: …") only if the action was. The ledger keeps both movements.

## Placement (§13)

| Rule | Data it reads / changes | §13 row | Where it goes |
|---|---|---|---|
| What an action changed; whether a thing is still as it left it | one thing before and after | 4, 8 | `undo.Change`, `undo.PlayerChange` |
| Whether and how a change is undone | the player's money, assets, agents, passengers | 5 | `Player.changeSince`, `undoRefusal`, `undo` |
| Which actions can still be undone; when they become final | the turn's list | 4 | `Turn.undoable…`, `endOpportunityTurn`, `toInvestment`, `toControl` |
| Whether a loan was given against it | two of the turn's actions | 4 | `UndoableAction.backsLoanOf`, `Turn.hasLoanBackedBy` |
| Undoing: player, turn, tip-off, log | all of them | 7 | `Game.undo` |
| What the viewer sees | their own actions only | 0 | `PlayerView.undoable` |

## Screens

"You can still undo" lists the player's actions, newest first, each with what happens to their money and an Undo button. It's
on Opportunity, Infrastructure and Fleet, and hidden when empty. Undo doesn't ask first: the action can be done again. The
D38 questions stay, but say until when the action can be undone instead of "It can't be undone."

## Which actions ask first (D42, the creator, same day)

"Remove confirmations for learning tip-offs. The cost is so low that it can't possibly break a player's game. For decisions
that can affect the player negatively if done badly (jumps, sizeable investment) and have potential for misclick, add
confirmation."

- **No question any more:** learning a tip-off.
- **New question:** warehouse blocks or factory units costing half the player's cash or more (`sizeablePurchaseQuestion`);
  smaller amounts are settled by the dialog's own button. Where an expedition returns, picked from a list and final.
- **Already two steps, unchanged:** a jump (pick the destination, then Confirm jump, with the chance shown); ships, modules,
  crews, loans and connections (D38).

## Warning before a loan is due (D43, the creator, same day)

"Add a warning that loan is due (starting from due-1 turn) if the player doesn't have enough cash so that can prepare."

- In the top bar, so on every game screen, from the first phase of the turn before until the loan is collected.
- Compares cash with what is owed plus the interest payments left, so paying interest doesn't bring the warning back.
- Worked out in the page from `you.loan` and `you.money` (`loanShortWarning`); nothing new in the API.
- As built: walked in the browser with the undo panels, except ships, factories and taken tip-offs, which tests cover.
