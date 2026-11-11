package shuttle.client.stream

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import shuttle.annotation.ShuttleGeneratedApi

// A cold flow running one invocation per collection, which emits into its collector.
// A failure downstream leaves the invocation, which cancels it on the server.
@ShuttleGeneratedApi
public fun <T> invocationFlow(call: suspend (FlowCollector<T>) -> Unit): Flow<T> = flow {
    call(DownstreamCollector(this))
}

// The collector of the flow itself. Its failures belong to the collection, never the program.
internal class DownstreamCollector<T>(private val collector: FlowCollector<T>) : FlowCollector<T> {

    override suspend fun emit(value: T) = collector.emit(value)
}
