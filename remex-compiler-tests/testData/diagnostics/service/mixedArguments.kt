// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.adapter.Mapper
import remex.annotation.Composite
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.server.ServerEnvironmentDefinition

class Color(val rgb: Int)

object ColorMapper : Mapper<Color, Int> {

    override fun map(value: Color): Int = value.rgb

    override fun unmap(transfer: Int): Color = Color(transfer)
}

@Service(id = "test.PaletteService")
interface PaletteService {

    fun size(): Int
}

@ServerService(PaletteService::class)
class PaletteServerService {

    override fun size(): Int = 0
}

// An argument without a name may follow a named one that stands at its own place, like in any
// Kotlin call. It is read at the place of its parameter: here the mapper of the composite, and
// the dependencies of the server service.
@Service(
    id = "test.TintService",
    dependencies = [PaletteService::class],
    composites = [Composite(type = Color::class, ColorMapper::class)]
)
interface TintService {

    fun tint(color: Color): Color
}

@ServerService(service = TintService::class, [PaletteServerService::class])
class TintServerService {

    override fun tint(color: Color): Color = color
}

// The services of an environment may be named, as an array.
@ServerEnvironment(services = [TintServerService::class])
interface TintEnvironment

fun tintEnvironment(): ServerEnvironmentDefinition<Unit> = TintEnvironment(
    paletteServerService = { PaletteServerService() },
    tintServerService = { TintServerService() }
)
