package dev.adriangrzebyk.trader.game

/** [yourGamesRank]: where games in this status come in a player's "Your games" (R142), running ones first. */
enum class GameStatus(val yourGamesRank: Int) {
	LOBBY(1),
	RUNNING(0),
	FINISHED(2)
}
