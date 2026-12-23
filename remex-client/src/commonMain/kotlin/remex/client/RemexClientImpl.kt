package remex.client

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import remex.client.invocable.Invoker
import remex.client.program.ProgramFactoryImpl
import remex.client.service.ClientServiceRegistrarImpl.Companion.create
import remex.client.session.SessionManager
import remex.transport.ClientTransport
import remex.utils.closeable.AtomicCloseableScope
import kotlin.coroutines.CoroutineContext

internal class RemexClientImpl<Services>(
    environment: ClientEnvironmentFactory<Services>,
    transport: ClientTransport,
    coroutineContext: CoroutineContext
) : RemexClient<Services>,
    AtomicCloseableScope() {

    private val coroutineScope = CoroutineScope(coroutineContext + SupervisorJob())
    private val invoker = Invoker(coroutineScope, this::sessions)
    private val sessions: SessionManager

    override val programs: ProgramFactoryImpl<Services>
    override val services: Services

    init {
        val registeredServices = buildList {
            services = environment.create(invoker, this)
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