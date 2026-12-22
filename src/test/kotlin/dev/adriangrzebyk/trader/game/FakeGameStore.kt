package dev.adriangrzebyk.trader.game

class FakeGameStore : GameStore {

	val games = mutableMapOf<String, Game>()

	override fun create(game: Game) {
		check(game.id !in games) { "A game with id ${game.id} already exists" }
		games[game.id] = game
	}

	override fun find(id: String): Game? = games[id]

	override fun lobbies(): List<Game> = games.values.filter { it.status == GameStatus.LOBBY }

	override fun games(): List<Game> = games.values.toList()

	override fun update(id: String, mutate: (Game) -> Game): Game {
		val updated = mutate(games[id] ?: throw GameNotFoundException())
		games[id] = updated
		return updated
	}
}
