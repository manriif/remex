// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.Inline
import shuttle.annotation.Service

@FunctionInput
class Shift(val value: Int = 0, val by: Int)

@FunctionInput
class Scaled(val value: Int, val by: Int = 2)

class Padded(val value: Int, val step: Int = 1)

// An extension is called on its first field, so only the fields after it may have defaults.
// An inline function runs as program code, where no Kotlin default applies.
<!DEFAULTED_INLINE_FIELD, DEFAULTED_RECEIVER!>@Service(
    id = "test.DefaultsService",
    extensions = [
        Function("shifted", Shift::class, Int::class),
        Function("scaled", Scaled::class, Int::class)
    ],
    inlines = [Inline("pad", Padded::class, Int::class)]
)<!>
interface DefaultsService
