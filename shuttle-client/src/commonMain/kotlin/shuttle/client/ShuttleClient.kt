package shuttle.client

import kotlinx.coroutines.Dispatchers
import shuttle.buffer.ShuttleSink
import shuttle.buffer.ShuttleSource
import shuttle.client.program.ProgramFactory
import shuttle.client.proxy.HasProxyApi
import shuttle.client.proxy.ProxyApi
import shuttle.client.proxy.ShuttleClientProxy
import kotlin.coroutines.CoroutineContext

public interface ShuttleClient<Api> :
    HasProxyApi<Api>,
    AutoCloseable {

    public val programs: ProgramFactory<Api>
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

public fun <Api : ProxyApi> ShuttleClient(
    proxy: ShuttleClientProxy<Api>,
    source: ShuttleSource,
    sink: ShuttleSink,
    coroutineContext: CoroutineContext = Dispatchers.Default,
    debug: Boolean = false
): ShuttleClient<Api> = ShuttleClientImpl(
    proxy = proxy,
    source = source,
    sink = sink,
    coroutineContext = coroutineContext,
    debug = debug
)