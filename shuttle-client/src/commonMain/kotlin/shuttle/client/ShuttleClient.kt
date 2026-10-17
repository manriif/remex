package shuttle.client

import kotlinx.coroutines.Dispatchers
import shuttle.buffer.ShuttleSink
import shuttle.buffer.ShuttleSource
import shuttle.client.environment.ClientEnvironment
import shuttle.client.environment.HasEnvironment
import shuttle.client.program.ProgramFactory
import kotlin.coroutines.CoroutineContext

public interface ShuttleClient<Environment> :
    HasEnvironment<Environment>,
    AutoCloseable {

    public val programs: ProgramFactory<Environment>
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

public fun <Environment : ClientEnvironment> ShuttleClient(
    factory: ClientEnvironment.Factory<Environment>,
    source: ShuttleSource,
    sink: ShuttleSink,
    coroutineContext: CoroutineContext = Dispatchers.Default,
    debug: Boolean = false
): ShuttleClient<Environment> = ShuttleClientImpl(
    factory = factory,
    source = source,
    sink = sink,
    coroutineContext = coroutineContext,
    debug = debug
)