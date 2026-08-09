package shuttle.client

import shuttle.buffer.ShuttleSink
import shuttle.buffer.ShuttleSource
import shuttle.client.execution.Execution
import shuttle.client.function.Function
import kotlin.coroutines.CoroutineContext

public interface ShuttleClient : AutoCloseable {

    public suspend fun <Input : Any, InputRef : Any, OutputRef : Any, Output : Any> execute(
        function: Function<Input, InputRef, OutputRef, Output>,
        input: Input
    ): Execution<Output>
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

public fun ShuttleClient(
    source: ShuttleSource,
    sink: ShuttleSink,
    context: CoroutineContext,
    maxConcurrentSessions: Int = 1
): ShuttleClient = ShuttleClientImpl(
    source = source,
    sink = sink,
    context = context,
    maxConcurrentSessions = maxConcurrentSessions
)