# Opportunity order, connection bars, and asking before what can't be undone

**Date:** 2026-12-20 · **Status:** built on `feat/your-games-and-playtest-fixes` · **Decision:** D38

## Why

The creator asked for three things at once:

1. The Opportunity turn order should be visible, as the Jumps order is.
2. Raising a connection should be visual: a 10-segment bar per kind with a plus, then Confirm, then "Do you want to
   increase connections?".
3. Generally, anything that can't easily be undone should ask "Do you want to…?" first.

## What

### Opportunity order

An "Opportunity order" panel at the top of the Opportunity screen, built like the Jumps order: each player in turn order
(R102 follows R26), with "on turn now" (badge), "— done" or "— to come". `opportunityOrder(game)` in `js/opportunity.js`.
It shows only during Opportunity.

### Connection bars (R83)

On the Corporations card, Connections becomes three rows (Political, Business, Criminal), each a 10-segment bar with the
level filled in and its number. Every card gets them, for others to read too. On the viewer's own card in Investment, a
`+` sits at the end of each bar that can rise. Pressing it shows the next segment as pending (outlined, "4 — 40 HT")
and brings up **Confirm** and **Cancel**; a second `+` moves the pending point there, since R83 allows one raise per
Investment. Confirm opens "Do you want to increase connections?" with "Political 3 → 4 for 40 HT. You can raise one
connection once per Investment; it can't be undone." and **Yes, increase** / **Not now**. The reasons a `+` is disabled
(at 10, short of money, already raised) stay next to it, as now.

### Asking first

**Rule:** ask "Do you want to…?" before a click that spends or gives away money, goods, ships, agents or connections and
can't be undone, unless the click is itself the confirm step of a dialog or form made for it. Done buttons are not covered:
they say what they do, and the ones with something left still ask, as now.

One shared modal dialog (`#confirm-dialog`, `askFirst({ title, text, yes })` → `Promise<boolean>`), the same look as
"I'm done bidding"'s question, added to:

| Action | Where | Asks |
|---|---|---|
| Raise a connection | Corporations | as above |
| Buy reputation | Corporations | "Do you want to buy reputation?" + cost |
| Learn a tip-off | News | "Do you want to learn tip-off #n?" + its cost |
| Repair a ship | Fleet | + cost |
| Replace a crew | Fleet | + cost, the old crew isn't paid back (R89) |
| Fit modules | Fleet | + count and cost |
| Remove a module | Fleet | + refund |
| Buy a ship | Infrastructure | + its total |
| Take a loan / repay it | Infrastructure | + amount and term / what's owed |
| Sell factory units | Infrastructure | + units and price |
| Recruit agents | Opportunity | + the amount, which is spent whether anyone joins or not |
| Buy an offered agent | Opportunity | + price |
| Sabotage / challenge | Opportunity | + target and cost |
| Take a tip-off / passengers | Opportunity | + ship |
| Black-market or fur sale | Opportunity | + what's sold |

**Already asking, left as they are:** a jump (Confirm jump), selling a ship, selling warehouse blocks, warehouse and
factory purchases (their dialog), offering an agent, trades and wholesale (the amount form's Confirm/Trade), done
bidding with nothing placed, done with news while a tip-off can be learned.

## Left out

- Undo, for anything.
- Confirming Pass/Decline (nothing is spent), moving goods or modules (free and can be moved back), placing offers (can be
  deleted while Bidding is open).

## As built (2026-12-20)

- Checked in headless Chrome on the two-player test game. Opportunity order: "Ann Freight ON TURN NOW / Gus Haulers — to
  come". Take passengers asks, and Not now sends nothing. On Corporations in Investment: + on Political shows the 4th
  segment dashed and Confirm/Cancel; Confirm asks, with focus on Not now; Yes raised Political to 4 (300 → 260 HT), and
  the card then says a connection was raised this Investment.
- The dialog focuses Not now first, so a stray Enter keeps things as they are.
- Not walked in the browser: the Fleet, ship purchase, loan, factory sale, agents, sabotage, challenge, tip-off, sale
  and news questions. They use the same `askFirst`, and `node --check` (index-html test) parses the page.
