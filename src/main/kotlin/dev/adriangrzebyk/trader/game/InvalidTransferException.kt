package dev.adriangrzebyk.trader.game

/** Money that can't be sent to another player (D44): refused with a message the player can act on. */
class InvalidTransferException(message: String) : RuntimeException(message)
