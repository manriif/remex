package shuttle.client

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import shuttle.buffer.ShuttleSink
import shuttle.buffer.ShuttleSource
import shuttle.client.invocable.Invocation
import shuttle.client.invocable.Invoker
import shuttle.client.program.CompiledProgram
import shuttle.client.program.ProgramFactory
import shuttle.client.program.ProgramFactoryImpl
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.client.service.ClientServiceRegistrarImpl
import shuttle.client.service.RegisteredService
import shuttle.closeable.AtomicCloseableScope
import kotlin.coroutines.CoroutineContext

internal class ShuttleClientImpl<Services>(
    factory: ClientEnvironmentFactory<Services>,
    private val source: ShuttleSource,
    private val sink: ShuttleSink,
    coroutineContext: CoroutineContext,
    override val debug: Boolean,
) : ShuttleClient<Services>,
    Invoker,
    AtomicCloseableScope() {

    private val coroutineScope = CoroutineScope(coroutineContext + SupervisorJob())
    private val registeredServices: List<RegisteredService>

    override val services: Services
    override val programs: ProgramFactory<Services>

    init {
        val idGenerator = ProgramIdentifierGenerator(this)

        registeredServices = buildList {
            services = ClientServiceRegistrarImpl(idGenerator, this, this@ShuttleClientImpl)
                .use { factory.run { it.create() } }
        }

        programs = ProgramFactoryImpl(idGenerator, this, services, this)
    }

    override fun <Input, Export, Output> invoke(
        program: Lazy<CompiledProgram<Input, Export, Output>>,
        input: Input
    ): Invocation<Output> {
        TODO("Not yet implemented")
    }

    override fun onClose() {
        coroutineScope.cancel("Client is closed")
    }
}