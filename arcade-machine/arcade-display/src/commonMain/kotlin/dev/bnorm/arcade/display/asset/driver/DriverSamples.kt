package dev.bnorm.arcade.display.asset.driver

import dev.bnorm.arcade.arcade_display.generated.resources.Res

object DriverSamples {
    suspend fun readSnail(): ByteArray = Res.readBytes("files/Snail.wasm")
    suspend fun readKodee(): ByteArray = Res.readBytes("files/Kodee.wasm")
    suspend fun readFarris(): ByteArray = Res.readBytes("files/Farris.wasm")
}
