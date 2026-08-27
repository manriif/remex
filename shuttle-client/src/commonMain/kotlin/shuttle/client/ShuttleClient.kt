package shuttle.client

import kotlinx.coroutines.Dispatchers
import shuttle.buffer.ShuttleSink
import shuttle.buffer.ShuttleSource
import shuttle.client.function.FunctionContainer
import shuttle.client.function.HasFunctions
import shuttle.client.program.ProgramFactory
import kotlin.coroutines.CoroutineContext

public interface ShuttleClient<Functions> :
    HasFunctions<Functions>,
    AutoCloseable {

    public val programs: ProgramFactory<Functions>
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

public fun <Functions : FunctionContainer> ShuttleClient(
    proxy: ShuttleClientProxy<Functions>,
    source: ShuttleSource,
    sink: ShuttleSink,
    coroutineContext: CoroutineContext = Dispatchers.Default,
    debug: Boolean = false
): ShuttleClient<Functions> = ShuttleClientImpl(
    proxy = proxy,
    source = source,
    sink = sink,
    coroutineContext = coroutineContext,
    debug = debug
)