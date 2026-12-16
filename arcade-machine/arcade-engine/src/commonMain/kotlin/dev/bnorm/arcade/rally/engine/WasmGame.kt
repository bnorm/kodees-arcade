package dev.bnorm.arcade.rally.engine

import dev.bnorm.arcade.driver.Car
import dev.bnorm.arcade.driver.Track
import dev.bnorm.arcade.geometry.Point
import dev.bnorm.arcade.geometry.Vector
import dev.bnorm.arcade.machine.Game
import kotlinx.io.RawSource
import kotlinx.io.buffered
import kotlinx.io.readString
import dev.bnorm.arcade.driver.Race as DriverRaceModel

class WasmGame(
    private val track: Track,
    private val modules: List<Pair<String, WasmModule>>,
    private val laps: Int,
    private val driverDebug: Game.DriverDebug = Game.DriverDebug.Disabled,
) : Game {
    init {
        require(modules.size <= track.positions.size)
    }

    override suspend fun start(onEvent: suspend (Game.Event) -> Unit) {
        val raceModel = DriverRaceModel(track, laps)
        val drivers = modules.map { (name, module) -> module.createDriver(name) }

        onEvent(Game.Event.Start(track, modules.map { it.first }))

        val gameState = GameState(
            track = track,
            laps = laps,
            finished = false,
            time = 0,
            driverStates = List(drivers.size) {
                val driver = drivers[it]
                val position = track.positions[it]
                DriverState(
                    driver = driver,
                    x = position.location.x,
                    y = position.location.y,
                    heading = position.heading,
                )
            }
        )

        try {
            for (state in gameState.driverStates) {
                state.driver.onRace(raceModel)
            }

            // Initial update for all drivers.
            onEvent(
                Game.Event.Update(
                    drivers = gameState.driverStates.map { it.toDriverUpdate() },
                )
            )

            while (!gameState.finished) {

                // Inform all drivers of all other drivers.
                for (first in gameState.driverStates) {
                    if (first.finished) continue

                    val firstCar = Car(
                        name = first.driver.name,
                        time = gameState.time,
                        location = Point(first.x, first.y),
                        velocity = Vector(first.heading, first.speed),
                        lap = first.lap,
                        nextCheckpoint = first.checkpoint,
                    )

                    for (second in gameState.driverStates) {
                        if (second.finished || second === first) continue
                        second.driver.onCar(firstCar)
                    }
                }

                // Allow drivers to manipulate controls.
                for (state in gameState.driverStates) {
                    if (state.finished) continue

                    state.driver.onTurn(
                        Car(
                            name = state.driver.name,
                            time = gameState.time,
                            location = Point(state.x, state.y),
                            velocity = Vector(state.heading, state.speed),
                            lap = state.lap,
                            nextCheckpoint = state.checkpoint,
                        )
                    )
                }

                // Update game state.
                update(gameState)

                onEvent(
                    Game.Event.Update(
                        drivers = gameState.driverStates.map { state ->
                            // Skip
                            if (state.finished) return@map null

                            state.toDriverUpdate(
                                Game.Event.Update.Driver.Debug(
                                    stdout = state.driver.stdout.readAll().takeIf { it.isNotEmpty() },
                                    stderr = state.driver.stderr.readAll().takeIf { it.isNotEmpty() },
                                    drawRequests = when (driverDebug.isDrawingEnabled(state.driver.name)) {
                                        true -> state.driver.onDraw()
                                        false -> emptyList()
                                    },
                                )
                            )
                        },
                    )
                )
            }
        } finally {
            for (state in gameState.driverStates) {
                state.driver.close()
            }
        }

        val results = gameState.driverStates
            .associate { state -> state.driver.name to Game.Event.Complete.Result(state.lapTimes) }
        onEvent(Game.Event.Complete(results))
    }
}

private fun RawSource.readAll(): String {
    return buffered().use { source -> source.readString() }
}

private fun DriverState.toDriverUpdate(debug: Game.Event.Update.Driver.Debug? = null): Game.Event.Update.Driver {
    return Game.Event.Update.Driver(
        x = x,
        y = y,
        heading = heading,
        debug = debug,
    )
}

