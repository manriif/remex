package remex.client.stream

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.annotation.RemexGeneratedApi
import remex.utils.flow.uncheckedFlow

/**
 * A cold flow that runs [call] once per collection, emitting into its collector. The generated
 * direct calls of a function that returns a flow use it.
 *
 * A failure downstream, like a `take` that stops the collection, cancels the run on the server.
 */
@RemexGeneratedApi
public fun <T> invocationFlow(call: suspend (FlowCollector<T>) -> Unit): Flow<T> =
    uncheckedFlow { collector -> call(DownstreamCollector(collector)) }
