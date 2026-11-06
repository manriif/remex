package shuttle.client

import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import shuttle.client.invocable.InvokerImpl
import shuttle.client.program.ProgramFactoryImpl
import shuttle.client.service.ClientServiceRegistrarImpl.Companion.create
import shuttle.client.session.SessionManager
import shuttle.transport.ClientTransport
import shuttle.utils.closeable.AtomicCloseableScope

internal class ShuttleClientImpl<Services>(
    factory: ClientEnvironmentFactory<Services>,
    transport: ClientTransport,
    coroutineContext: CoroutineContext
) : ShuttleClient<Services>,
    AtomicCloseableScope() {

    private val coroutineScope = CoroutineScope(coroutineContext + SupervisorJob())
    private val invoker = InvokerImpl(coroutineScope, this::sessions)
    private val sessions: SessionManager

    override val programs: ProgramFactoryImpl<Services>
    override val services: Services

    init {
        val registeredServices = buildList {
            services = factory.create(invoker, this)
        }

        programs = ProgramFactoryImpl(invoker, services)
        sessions = SessionManager(transport, registeredServices, coroutineScope)
    }

    override fun onClose() {
        coroutineScope.cancel("Client is closed")
        programs.close()
        invoker.close()
        sessions.close()
    }
}