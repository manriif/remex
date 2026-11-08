// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.Service

@FunctionInput
class Numbers(val values: Flow<Int>)

@FunctionOutput
class Size(val value: Int)

@FunctionInput
class Sink(val sizes: FlowCollector<Size>)

// A stream nested in a model input still needs a suspend function.
@FunctionInput
class Request(val numbers: Numbers)

@FunctionInput
class Box(val sizes: Flow<Int>)

@FunctionInput
class Shelf(val boxes: Flow<Box>)

// A collection comes whole before the call, so the function needs no suspend.
@FunctionInput
class Tags(val tags: List<String>, val codes: Set<Int>, val names: Array<String>)

// A collection comes whole, so its elements hold no streams either.
@FunctionInput
class Rack(val boxes: List<Box>)

// A flow element may hold collections, which come whole with it.
@FunctionInput
class Stack(val tags: Flow<Tags>)

// A nullable stream is collected or emitted to as well.
@FunctionInput
class MaybeNumbers(val values: Flow<Int>?)

<!STREAM_INPUT_NOT_SUSPEND!>@Service(id = "test.Regular", functions = [Function("sum", Numbers::class, Int::class)])<!>
interface RegularService

<!STREAM_INPUT_NOT_SUSPEND!>@Service(id = "test.Inner", functions = [Function("sum", Request::class, Int::class)])<!>
interface InnerService

<!NESTED_STREAM_INPUT!>@Service(id = "test.Nested", functions = [Function("count", Shelf::class, Int::class, suspend = true)])<!>
interface NestedService

<!STREAM_INPUT_NOT_SUSPEND!>@Service(id = "test.Maybe", functions = [Function("sum", MaybeNumbers::class, Int::class)])<!>
interface MaybeService

<!NESTED_STREAM_INPUT!>@Service(id = "test.Rack", functions = [Function("count", Rack::class, Int::class)])<!>
interface RackService

@Service(id = "test.Stack", functions = [Function("count", Stack::class, Int::class, suspend = true)])
interface StackService

@Service(
    id = "test.Valid",
    functions = [
        Function("sum", Numbers::class, Int::class, suspend = true),
        Function("fill", Sink::class, Unit::class, suspend = true),
        Function("count", Tags::class, Int::class)
    ]
)
interface ValidService
