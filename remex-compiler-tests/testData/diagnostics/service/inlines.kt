// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import remex.annotation.Inline
import remex.annotation.Model
import remex.annotation.Service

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
}
