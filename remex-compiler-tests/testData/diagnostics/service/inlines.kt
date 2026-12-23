// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import remex.annotation.ClientService
import remex.annotation.Inline
import remex.annotation.Model
import remex.annotation.Service
import remex.client.dsl.BlockScope
import remex.reference.EnumReference

class Indexed(val index: Int, val value: Char?)

@Model
class Entry(val index: Int)

@Model
sealed interface Shape {

    @Model
    class Circle(val radius: Int) : Shape

    @Model
    data object Empty : Shape
}

@Model
class Page<T>(val items: List<T>)

// Inline functions take and return references programs hold, their lambdas too. A model is held
// as its twin, and a sealed one as its sealed reference. A class that is no model has none, nor a
// generic model, and a case is passed as its sealed class.
@Service(id = "test.InlineService")
interface InlineService {

    @Inline
    fun ensure(value: Boolean)

    @Inline
    fun <T> T?.orFail(): T

    @Inline
    fun String.visit(action: (Int, Char) -> Unit)

    @Inline
    fun sum(values: Flow<Int>): Int

    <!UNSUPPORTED_INLINE_TYPE!>@Inline
    fun index(value: Int): Indexed<!>

    <!UNSUPPORTED_INLINE_TYPE!>@Inline
    fun String.each(action: (Char) -> Indexed)<!>

    @Inline
    fun Entry?.next(): Entry

    @Inline
    fun Shape.visit(action: (Shape?) -> Entry)

    <!UNSUPPORTED_INLINE_TYPE!>@Inline
    fun Shape.Circle.area(): Int<!>

    <!UNSUPPORTED_INLINE_TYPE!>@Inline
    fun Page<Int>.size(): Int<!>

    // The array of a vararg of bytes is a builtin, which programs pass whole. An unsigned array
    // has no reference.
    @Inline
    fun checksum(vararg bytes: Byte): Int

    <!UNSUPPORTED_INLINE_TYPE!>@Inline
    fun total(vararg values: <!OPT_IN_USAGE!>UInt<!>): Int<!>
}

enum class Level { Low, High }

// An enum crosses through the mapper Remex builds for it, which the type of its reference names.
@Service(id = "test.LevelService")
interface LevelService {

    @Inline
    fun Level.same(): Level
}

@ClientService(LevelService::class)
class LevelClientService {

    context(provider: Provider)
    override fun <R> BlockScope<R>.same(receiver: EnumReference<Level>): EnumReference<Level> =
        receiver
}
