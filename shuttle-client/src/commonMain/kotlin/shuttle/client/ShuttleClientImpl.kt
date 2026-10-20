package shuttle.client

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import shuttle.buffer.ShuttleSink
import shuttle.buffer.ShuttleSource
import shuttle.client.environment.ClientEnvironmentFactory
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

internal class ShuttleClientImpl<Environment>(
    factory: ClientEnvironmentFactory<Environment>,
    private val source: ShuttleSource,
    private val sink: ShuttleSink,
    coroutineContext: CoroutineContext,
    override val debug: Boolean,
) : ShuttleClient<Environment>,
    Invoker,
    AtomicCloseableScope() {

    private val coroutineScope = CoroutineScope(coroutineContext + SupervisorJob())
    private val services: List<RegisteredService>

    override val environment: Environment
    override val programs: ProgramFactory<Environment>

    init {
        val idGenerator = ProgramIdentifierGenerator(this)

        services = buildList {
            environment = ClientServiceRegistrarImpl(idGenerator, this, this@ShuttleClientImpl)
                .use { factory.run { it.create() } }
        }

        programs = ProgramFactoryImpl(idGenerator, this, environment, this)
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