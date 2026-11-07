// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.FlowCollector
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.Service

@FunctionInput
class Emitting(val value: String, val collector: FlowCollector<String>)

@FunctionInput
class Collecting(val collector: FlowCollector<String>)

@FunctionInput
class Plain(val value: String)

@Service(
    id = "test.ValidFlows",
    functions = [
        Function("emit", Emitting::class, Unit::class, suspend = true, flow = true),
        Function("only", Collecting::class, Unit::class, suspend = true, flow = true)
    ],
    extensions = [Function("emitOn", Emitting::class, Unit::class, suspend = true, flow = true)]
)
interface ValidFlows

<!INVALID_FLOW!>@Service(id = "test.FlowOutput", functions = [Function("emit", Emitting::class, Int::class, suspend = true, flow = true)])<!>
interface FlowOutput

<!INVALID_FLOW!>@Service(id = "test.NoCollector", functions = [Function("emit", Plain::class, Unit::class, flow = true)])<!>
interface NoCollector

// The collector would be its receiver.
<!INVALID_FLOW!>@Service(id = "test.CollectorReceiver", extensions = [Function("emit", Collecting::class, Unit::class, suspend = true, flow = true)])<!>
interface CollectorReceiver
