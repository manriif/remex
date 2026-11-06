// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.Property
import shuttle.annotation.Service

@FunctionInput
class Bounds(val value: Int, val limit: Int)

@FunctionInput
class Maybe(val value: Int?, val limit: Int)

object Dice

// Extensions are called on their input, on the first field of their input model, or on an
// object. Properties are read on their receiver.
@Service(
    id = "test.ReceiverService",
    extensions = [
        Function("twice", Int::class, Int::class),
        Function("clamp", Bounds::class, Int::class),
        Function("roll", Dice::class, Int::class)
    ],
    properties = [
        Property("half", Int::class, Int::class),
        Property("faces", Dice::class, Int::class)
    ]
)
interface ReceiverService

// Nothing receives an extension without input, nor one whose first field is nullable.
<!MISSING_RECEIVER, MISSING_RECEIVER, MISSING_RECEIVER!>@Service(
    id = "test.MissingService",
    extensions = [
        Function("random", Unit::class, Int::class),
        Function("clamp", Maybe::class, Int::class)
    ],
    properties = [Property("random", Unit::class, Int::class)]
)<!>
interface MissingService
