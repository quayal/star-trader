# The player chooses what to sell: loans, fines, and sales to other players

**Date:** 2026-12-20 · **Status:** in progress on `feat/your-games-and-playtest-fixes` · **Decision:** D39 (changes R94,
R129's payment, R106)

## Why

Today a loan that falls due (R94) and a reputation-control fine the player can't pay in cash (R129) are collected by the
game. It sells their ships, most valuable first, then factory units, highest price first. The creator: "The player can
decide what they are selling. They can sell warehouses, factories, ships, agents to other players, warehouses with
goods to other players. Don't make decisions for the player."

## Decided by the creator (2026-12-20)

1. **A loan due:** in the Investment where it falls due, the player sells whatever they choose with the normal sale
   actions, or to other players. "I'm done investing" is refused while they're short and still own something to sell.
   Investment waits for them.
2. **Nothing left to sell:** whatever is still owed is written off, as today.
3. **Sold to other players:** warehouses with their goods, factories, ships, and agents, in Investment too.
4. **Open to everyone** in every Investment. Fines change the same way: never sold automatically.

## Rules

### R94 (changed): a loan falling due

- What's owed is the loan plus that turn's interest if it's due and unpaid (R93's repayment).
- In that Investment, while the player's cash is below what's owed:
  - **Done is refused** while they own a ship, a factory or a warehouse: "Your loan of 320 HT falls due this Investment
    and you have 120 HT. Sell something first: ships, factories, warehouse blocks, or to another player."
  - **Spending is refused.** Any action that lowers their cash is refused, with the same numbers (buying ships, modules,
    blocks, units, crew, repairs, reputation, connections, interest included, and buying from another player). Otherwise
    a player who is done could spend below it before Investment closes.
- When Investment closes, the loan is paid from cash. If cash is still short (so nothing was left to sell), the rest is
  written off. Logged publicly without amounts only when something was written off: "Vega Lines's loan fell due and
  couldn't be paid in full; the rest is written off."
- Unpaid interest still costs −4 reputation first (R92).

### R129 (changed): a fine the player can't pay

- When the second roll gives a fine, the connections and reputation change at once, as now. The fine is paid at once if
  cash covers it.
- Otherwise **Control waits** for the fined player (`fineOwed` on the turn). Meanwhile, in Control:
  - They may sell to the bank (ships R66, factories R96, warehouse blocks R141).
  - They may offer assets to other players, and the other players may answer.
  - They press **Pay the fine** once cash covers it. With nothing left to sell, it pays what there is and the rest is
    written off.
- Control then goes on to the next reputation control.

### Selling to another player (new; R106 widened)

- A player offers one asset to one other active player for a price of 1 HT or more:
  - **A warehouse:** all its blocks, the goods stored and the modules stored.
  - **A factory:** all its units, disabled turns included.
  - **A ship:** hull, modules, cargo, crew, damage, passengers booked aboard, and where it stands (yard, hangar).
  - **An agent:** as R106. A ship's riders aren't part of the sale; agents ride for whoever owns them.
- **When:** any time in Investment. Agents also on the seller's Opportunity turn, as now. In Control, only for a player
  who owes a fine.
- **Open offers:** at most one per asset. The seller may withdraw it. It lapses when the phase it was made in closes, or
  when the asset stops being the seller's (sold, lost, destroyed).
- **The buyer** accepts or declines. Accepting needs the price in cash, is refused by the spending rule above when they
  have a loan due, and is refused when a factory would put them over their factory cap (R84).
  - A warehouse merges into the buyer's warehouse at that system, if they have one: blocks and stock add up.
  - A factory merges into the buyer's factory of that goods there, if any: units add up, and the longer disabled time
    stays.
- **Visibility:** the sale is logged publicly ("Ann Freight sold Wayfarer to Gus Haulers"). The price is private to the
  two (R29), as for agents.
- An offer is private to its seller and buyer until it's accepted.

## Changes

- Domain: `Player.loanOwedIn(turn, interestUnpaid)`, `Player.hasAssetsToSell()`, the spending guard in `Game`'s
  Investment path. `Player.collectLoan` pays from cash and writes off the rest, with no seizure. Fine: `Turn.fineOwed`,
  `Game.payFine(email, dice)`. Asset offers: a new `game/sale` package (`AssetOffer`, `OfferedAsset`), with the transfers
  on `Player`, `Warehouse`, `Factory` and `Ship`.
- Storage: the turn item carries asset offers and the fine owed; the item round-trip tests extend.
- API: `POST /games/{id}/asset-offers`, `POST /asset-offers/{offer}/accept|decline`, `DELETE /asset-offers/{offer}`,
  `POST /games/{id}/control/fine`. `POST agents/offer` is also allowed in Investment. The view gets `you.assetOffers`,
  `you.loanDue` and `turn.fineOwed`.
- Frontend:
  - The loan box warns when the loan falls due this Investment.
  - A "Sell to another player" form (asset, buyer, price) and an offers list (withdraw; buy or decline, which asks
    first, D38).
  - In Control, a fine panel for the fined player, with the sale forms enabled.

## Left out

- Buying from another player without an offer (asking a price).
- Partial warehouses or factories to players: whole ones only. Selling part of one goes to the bank, as now.
- Selling goods alone to players: they trade through the markets.

## As built (2026-12-20)

- Built as planned, on `Player`, `Turn`, `Warehouse` and `Factory`, plus `game/sale` (`AssetOffer`, `OfferedAsset`,
  `SoldAsset`), `control/FineOwed` and `SaleService`. `LoanCollection` now only holds what was paid and written off.
- A bank sale goes through `Game.withSale`: open in Investment, and in Control only for the player whose fine waits ("In
  Control, only a player paying a fine can sell."). Outside both, it still says "Investment isn't open."
- The spending guard is in `withInvestment` and in accepting an agent or asset offer. Earning money is never refused.
- Agent offers (R106) may now be made and answered in Opportunity, Investment and Control. An unanswered one still lapses
  when its phase closes.
- `turn.fineOwedBy` (public) feeds the top bar: "Vega Lines selling to pay a fine".
- An offer made to the viewer pops up once with the buy question (D38's dialog), as agent offers do. "Not now" leaves it
  in the list on Infrastructure.
- Checked in a browser: offering, the buyer's list, the buy question and the purchase, and the popup. Not walked in a
  browser (they need turn 5 or a failed control): the loan-due warning and the fine panel. Their wording has JS tests, and
  the rules have Kotlin tests.
