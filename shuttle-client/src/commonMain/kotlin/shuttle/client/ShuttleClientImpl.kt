package shuttle.client

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import shuttle.client.invocable.Invocation
import shuttle.client.invocable.InvocationImpl
import shuttle.client.invocable.Invoker
import shuttle.client.program.CompiledProgram
import shuttle.client.program.ProgramFactory
import shuttle.client.program.ProgramFactoryImpl
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.client.service.ClientServiceRegistrarImpl
import shuttle.client.session.SessionManager
import shuttle.transport.ClientTransport
import shuttle.utils.closeable.AtomicCloseableScope
import kotlin.coroutines.CoroutineContext

internal class ShuttleClientImpl<Services>(
    factory: ClientEnvironmentFactory<Services>,
    transport: ClientTransport,
    coroutineContext: CoroutineContext
) : ShuttleClient<Services>,
    Invoker,
    AtomicCloseableScope() {

    private val coroutineScope = CoroutineScope(coroutineContext + SupervisorJob())
    private val sessions: SessionManager

    override val services: Services
    override val programs: ProgramFactory<Services>

    init {
        val idGenerator = ProgramIdentifierGenerator(this)

        val registeredServices = buildList {
            services = ClientServiceRegistrarImpl(idGenerator, this, this@ShuttleClientImpl)
                .use { factory.run { it.create() } }
        }

        programs = ProgramFactoryImpl(idGenerator, this, services, this)
        sessions = SessionManager(transport, registeredServices, coroutineScope)
    }

    override fun onClose() {
        coroutineScope.cancel("Client is closed")
        sessions.close()
    }

    override fun <Input, Export, Output> invoke(
        lazyProgram: Lazy<CompiledProgram<Input, Export, Output>>,
        input: Input
    ): Invocation<Output> = notClosed({ "Client is closed" }) {
        InvocationImpl(lazyProgram, input, sessions, coroutineScope)
    }
}