package dev.bnorm.arcade.rally.engine

import dev.bnorm.arcade.driver.Car
import dev.bnorm.arcade.driver.Race
import dev.bnorm.arcade.driver.canvas.internal.DrawRequest
import kotlinx.io.RawSource

class SafeWasmDriver(
    private val driver: WasmDriver,
    private val onError: (Throwable) -> Unit = {},
) : WasmDriver {
    override val name: String
        get() = driver.name
    override val steering: Double
        get() = driver.steering
    override val throttle: Double
        get() = driver.throttle
    override val stdout: RawSource
        get() = driver.stdout
    override val stderr: RawSource
        get() = driver.stderr

    override fun onRace(race: Race) {
        try {
            driver.onRace(race)
        } catch (t: Throwable) {
            onError(t)
            t.printStackTrace() // TODO proper logging
        }
    }

    override fun onTurn(car: Car) {
        try {
            driver.onTurn(car)
        } catch (t: Throwable) {
            onError(t)
            t.printStackTrace() // TODO proper logging
        }
    }

    override fun onCar(car: Car) {
        try {
            driver.onCar(car)
        } catch (t: Throwable) {
            onError(t)
            t.printStackTrace() // TODO proper logging
        }
    }

    override fun onDraw(): List<DrawRequest> {
        try {
            return driver.onDraw()
        } catch (t: Throwable) {
            onError(t)
            t.printStackTrace() // TODO proper logging
            return emptyList()
        }
    }

    override fun close() {
        try {
            driver.close()
        } catch (t: Throwable) {
            onError(t)
            t.printStackTrace() // TODO proper logging
        }
    }
}
