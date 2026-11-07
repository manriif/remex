package shuttle.stream

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.fold
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.withContext
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Fault
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.fault.IllegalArgumentException

@FunctionInput
class Numbers(val values: Flow<Int>)

@FunctionInput
class Counter(val count: Int, val sink: FlowCollector<Int>)

@Fault
class ElementRejected(val element: Int) : IllegalArgumentException("Rejected $element")

@Service(
    id = "test.StreamService",
    functions = [
        Function("sum", Numbers::class, Int::class, suspend = true),
        Function("sumFirstTwo", Numbers::class, Int::class, suspend = true),
        Function("countTo", Counter::class, Unit::class, suspend = true),
        Function("sumOrRejected", Numbers::class, Int::class, suspend = true),
        Function("sumOnDefault", Numbers::class, Int::class, suspend = true)
    ],
    faults = [ElementRejected::class]
)
interface StreamService

@ProgramInput
class Batch(val values: Flow<Int>)

@ProgramOutput
class Totals(val input: Int, val produced: Int, val counted: Int)

@ProgramInput
class Sink(val sink: FlowCollector<Int>)

@ProgramOutput
class Rejections(val count: Int, val last: Int)

// The exception both sides know, matched and rebuilt once for the client and the server.
class ElementRejectedException(val element: Int) : kotlin.IllegalArgumentException("$element")

interface StreamFaults : StreamService.Faults {

    override fun elementRejected(throwable: Throwable): ElementRejected? =
        (throwable as? ElementRejectedException)?.let { ElementRejected(it.element) }

    override fun elementRejected(model: ElementRejected, cause: Throwable?): Throwable =
        ElementRejectedException(model.element)
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(StreamService::class)
class StreamServerService : StreamFaults {

    override suspend fun sum(values: Flow<Int>): Int =
        values.fold(0) { total, value -> total + value }

    // Stops after two elements, which closes the collection.
    override suspend fun sumFirstTwo(values: Flow<Int>): Int =
        values.take(2).fold(0) { total, value -> total + value }

    override suspend fun countTo(count: Int, sink: FlowCollector<Int>) {
        repeat(count) { sink.emit(it) }
    }

    // A rejected element gives its negation, caught as the exception the server rebuilds.
    override suspend fun sumOrRejected(values: Flow<Int>): Int = try {
        sum(values)
    } catch (exception: ElementRejectedException) {
        -exception.element
    }

    // Collects on another dispatcher, where a failure crosses a coroutine boundary.
    override suspend fun sumOnDefault(values: Flow<Int>): Int =
        withContext(Dispatchers.Default) { sum(values) }
}

@ServerEnvironment(StreamServerService::class)
interface StreamServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(StreamService::class)
abstract class StreamClientService : StreamFaults

@ClientEnvironment(StreamClientService::class)
interface StreamClientEnvironment
