// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.adapter.Mapper
import shuttle.annotation.Composite
import shuttle.annotation.Service

class Level(val value: Int) {

    companion object
}

object LevelMapper : Mapper<Level, Int> {

    override fun map(value: Level): Int = value.value

    override fun unmap(transfer: Int): Level = Level(transfer)
}

// Factories are called on the companion, and may return null. A property on Int creates the
// composite too.
@Service(id = "test.LevelService", composites = [Composite(Level::class, LevelMapper::class)])
interface LevelService {

    fun Level.Companion.of(value: Int): Level

    fun Level.Companion.ofOrNull(value: Int): Level?

    val Int.level: Level
}
