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

<!STREAM_INPUT_NOT_SUSPEND!>@Service(id = "test.Regular", functions = [Function("sum", Numbers::class, Int::class)])<!>
interface RegularService

<!STREAM_INPUT_NOT_SUSPEND!>@Service(id = "test.Inner", functions = [Function("sum", Request::class, Int::class)])<!>
interface InnerService

<!NESTED_STREAM_INPUT!>@Service(id = "test.Nested", functions = [Function("count", Shelf::class, Int::class, suspend = true)])<!>
interface NestedService

@Service(
    id = "test.Valid",
    functions = [
        Function("sum", Numbers::class, Int::class, suspend = true),
        Function("fill", Sink::class, Unit::class, suspend = true)
    ]
)
interface ValidService
