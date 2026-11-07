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

// Extensions are called on their input, on the first field of their input model, nullable or
// not, or on an object. Properties are read on their receiver.
@Service(
    id = "test.ReceiverService",
    extensions = [
        Function("twice", Int::class, Int::class),
        Function("clamp", Bounds::class, Int::class),
        Function("clampOrNull", Maybe::class, Int::class),
        Function("roll", Dice::class, Int::class)
    ],
    properties = [
        Property("half", Int::class, Int::class),
        Property("faces", Dice::class, Int::class)
    ]
)
interface ReceiverService

// Nothing receives an extension without input.
<!MISSING_RECEIVER, MISSING_RECEIVER!>@Service(
    id = "test.MissingService",
    extensions = [Function("random", Unit::class, Int::class)],
    properties = [Property("random", Unit::class, Int::class)]
)<!>
interface MissingService

// A named receiver is an object an extension is called on, its input gives every parameter.
@Service(
    id = "test.NamedService",
    extensions = [Function("roll", Int::class, Int::class, receiver = Dice::class)]
)
interface NamedService

<!INVALID_RECEIVER!>@Service(id = "test.ClassReceiverService", extensions = [Function("roll", Int::class, Int::class, receiver = Bounds::class)])<!>
interface ClassReceiverService

<!INVALID_RECEIVER!>@Service(id = "test.RegularReceiverService", functions = [Function("roll", Int::class, Int::class, receiver = Dice::class)])<!>
interface RegularReceiverService
