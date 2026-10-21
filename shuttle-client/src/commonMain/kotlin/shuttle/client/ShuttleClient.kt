package shuttle.client

import kotlinx.coroutines.Dispatchers
import shuttle.buffer.ShuttleSink
import shuttle.buffer.ShuttleSource
import shuttle.client.service.ServiceContainer
import shuttle.client.program.ProgramFactory
import kotlin.coroutines.CoroutineContext

public interface ShuttleClient<Services> :
    ServiceContainer<Services>,
    AutoCloseable {

    public val programs: ProgramFactory<Services>
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

public fun <Services> ShuttleClient(
    factory: ClientEnvironmentFactory<Services>,
    source: ShuttleSource,
    sink: ShuttleSink,
    coroutineContext: CoroutineContext = Dispatchers.Default,
    debug: Boolean = false
): ShuttleClient<Services> = ShuttleClientImpl(
    factory = factory,
    source = source,
    sink = sink,
    coroutineContext = coroutineContext,
    debug = debug
)