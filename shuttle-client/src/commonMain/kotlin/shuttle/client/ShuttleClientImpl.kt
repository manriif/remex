@file:OptIn(ExperimentalAtomicApi::class)

package shuttle.client

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import shuttle.buffer.ShuttleSink
import shuttle.buffer.ShuttleSource
import shuttle.client.environment.ClientEnvironment
import shuttle.client.function.FunctionFactoryImpl
import shuttle.client.invocable.Invocation
import shuttle.client.invocable.Invoker
import shuttle.client.program.CompiledProgram
import shuttle.client.program.ProgramFactoryImpl
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.closeable.AtomicCloseableScope
import shuttle.getAndIncrementChecking
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.coroutines.CoroutineContext

internal class ShuttleClientImpl<Environment : ClientEnvironment>(
    factory: ClientEnvironment.Factory<Environment>,
    private val source: ShuttleSource,
    private val sink: ShuttleSink,
    coroutineContext: CoroutineContext,
    override val debug: Boolean,
) : ShuttleClient<Environment>,
    Invoker,
    AtomicCloseableScope() {

    private val coroutineScope = CoroutineScope(coroutineContext + SupervisorJob())
    private val exceptionHandler = factory.createExceptionHandler()
    private val nextProgramId = AtomicInt(Short.MIN_VALUE.toInt())

    private val programIdGenerator = ProgramIdentifierGenerator {
        nextProgramId.getAndIncrementChecking(Short.MAX_VALUE) {
            "Reached the maximum number of programs that can be created"
        }
    }

    override val environment by lazy {
        FunctionFactoryImpl(programIdGenerator, this).use(factory::create)
    }

    override val programs by lazy {
        ProgramFactoryImpl(programIdGenerator, this, environment)
    }

    override fun <Input, Export, Output> invoke(
        program: Lazy<CompiledProgram<Input, Export, Output>>,
        input: Input
    ): Invocation<Output> {
        TODO("Not yet implemented")
    }

    override fun onClose() {
        coroutineScope.cancel("Client is closed")
        programs.close()
    }
}