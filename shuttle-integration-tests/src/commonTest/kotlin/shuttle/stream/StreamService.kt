package shuttle.stream

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.fold
import kotlinx.coroutines.flow.take
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service

@FunctionInput
class Numbers(val values: Flow<Int>)

@FunctionInput
class Counter(val count: Int, val sink: FlowCollector<Int>)

@Service(
    id = "test.StreamService",
    functions = [
        Function("sum", Numbers::class, Int::class, suspend = true),
        Function("sumFirstTwo", Numbers::class, Int::class, suspend = true),
        Function("countTo", Counter::class, Unit::class, suspend = true)
    ]
)
interface StreamService

@ProgramInput
class Batch(val values: Flow<Int>)

@ProgramOutput
class Totals(val input: Int, val produced: Int, val counted: Int)

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(StreamService::class)
class StreamServerService {

    override suspend fun sum(values: Flow<Int>): Int =
        values.fold(0) { total, value -> total + value }

    // Stops after two elements, which closes the collection.
    override suspend fun sumFirstTwo(values: Flow<Int>): Int =
        values.take(2).fold(0) { total, value -> total + value }

    override suspend fun countTo(count: Int, sink: FlowCollector<Int>) {
        repeat(count) { sink.emit(it) }
    }
}

@ServerEnvironment(StreamServerService::class)
interface StreamServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(StreamService::class)
abstract class StreamClientService

@ClientEnvironment(StreamClientService::class)
interface StreamClientEnvironment
