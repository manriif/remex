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
