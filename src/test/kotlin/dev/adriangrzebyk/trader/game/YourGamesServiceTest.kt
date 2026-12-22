package dev.adriangrzebyk.trader.game

import dev.adriangrzebyk.trader.board.StarSystem
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class YourGamesServiceTest {

	private val gameStore = FakeGameStore()
	private val service = YourGamesService(gameStore)
	private val viewer = Player.newcomer("viewer@example.com", "Viewer", "Viewer Corp")
	private val other = Player.newcomer("other@example.com", "Other", "Other Corp")

	@Test
	fun shouldListEveryGameThePlayerIsInRunningFirstThenLobbiesThenFinished() {
		gameStore.create(Game.lobby("a-lobby", 20, viewer))
		gameStore.create(started("b-running"))
		gameStore.create(started("c-finished").copy(status = GameStatus.FINISHED))
		gameStore.create(started("d-running"))

		assertThat(service.yourGames(viewer.email).map { it.id }).containsExactly("b-running", "d-running", "a-lobby", "c-finished")
	}

	@Test
	fun shouldLeaveOutGamesThePlayerOnlyAskedToJoinOrIsNotIn() {
		gameStore.create(Game.lobby("asked", 20, other).requestToJoin(viewer))
		gameStore.create(Game.lobby("not-in", 20, other))

		assertThat(service.yourGames(viewer.email)).isEmpty()
	}

	@Test
	fun shouldStillListAGameForAnEliminatedPlayer() {
		// R130: an eliminated player stays in the game as a spectator
		val game = started("out")
		gameStore.create(game.copy(players = game.players.map { if (it.email == viewer.email) it.eliminate() else it }))

		assertThat(service.yourGames(viewer.email).map { it.id }).containsExactly("out")
	}

	private fun started(id: String): Game = Game.lobby(id, 20, other).addPlayer(viewer).start(other.email).let {
		StartingShips(
			FakeStartingSystemPicker(
				StarSystem.TAU_CETI to StarSystem.BETA_HYDRI,
				StarSystem.GAMMA_LEPORIS to StarSystem.MU_HERCULIS
			)
		).placedIn(it)
	}
}
