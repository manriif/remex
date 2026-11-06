// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.adapter.Mapper
import shuttle.annotation.Composite
import shuttle.annotation.Function
import shuttle.annotation.Property
import shuttle.annotation.Service

class Level(val value: Int) {

    companion object
}

class Plain(val value: Int)

object LevelMapper : Mapper<Level, Int> {

    override fun map(value: Level): Int = value.value

    override fun unmap(transfer: Int): Level = Level(transfer)
}

object PlainMapper : Mapper<Plain, Int> {

    override fun map(value: Plain): Int = value.value

    override fun unmap(transfer: Int): Plain = Plain(transfer)
}

// A factory on the companion, and a property on Int creating the composite.
@Service(
    id = "test.LevelService",
    properties = [Property("level", Int::class, Level::class)],
    composites = [
        Composite(
            Level::class,
            LevelMapper::class,
            factories = [Function("of", Int::class, Level::class)]
        )
    ]
)
interface LevelService

// A factory needs a companion, and outputs its composite.
<!INVALID_FACTORY_OUTPUT, MISSING_COMPANION!>@Service(
    id = "test.PlainService",
    composites = [
        Composite(
            Plain::class,
            PlainMapper::class,
            factories = [Function("of", Int::class, Int::class)]
        )
    ]
)<!>
interface PlainService
