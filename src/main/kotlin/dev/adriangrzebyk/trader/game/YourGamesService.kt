package dev.adriangrzebyk.trader.game

class YourGamesService(private val gameStore: GameStore) {

	/**
	 * R142: every game [email] is a player in, whatever its status, eliminated or not (R130); a game they only asked to
	 * join isn't theirs yet (R119 lists it). Running games first, then lobbies, then finished games, each by id.
	 */
	fun yourGames(email: String): List<Game> =
		gameStore.games().filter { it.hasPlayer(email) }.sortedWith(compareBy({ it.status.yourGamesRank }, { it.id }))
}
