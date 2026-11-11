// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import shuttle.annotation.Inline
import shuttle.annotation.Service

class Indexed(val index: Int, val value: Char?)

// Inline functions take and return references programs hold, their lambdas too. A stream or a
// model has none.
<!UNSUPPORTED_INLINE_TYPE, UNSUPPORTED_INLINE_TYPE, UNSUPPORTED_INLINE_TYPE!>@Service(id = "test.InlineService")<!>
interface InlineService {

    @Inline
    fun ensure(value: Boolean)

    @Inline
    fun <T> T?.orFail(): T

    @Inline
    fun String.visit(action: (Int, Char) -> Unit)

    @Inline
    fun sum(values: Flow<Int>): Int

    @Inline
    fun index(value: Int): Indexed

    @Inline
    fun String.each(action: (Char) -> Indexed)
}
