@file:OptIn(ExperimentalAtomicApi::class)

package shuttle.client

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import shuttle.buffer.ShuttleSink
import shuttle.buffer.ShuttleSource
import shuttle.client.function.FunctionFactoryImpl
import shuttle.client.invocable.Invocation
import shuttle.client.invocable.Invoker
import shuttle.client.program.CompiledProgram
import shuttle.client.program.ProgramFactoryImpl
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.client.proxy.ProxyApi
import shuttle.client.proxy.ShuttleClientProxy
import shuttle.closeable.AtomicCloseableScope
import shuttle.getAndIncrementChecking
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.coroutines.CoroutineContext

internal class ShuttleClientImpl<Api : ProxyApi>(
    proxy: ShuttleClientProxy<Api>,
    private val source: ShuttleSource,
    private val sink: ShuttleSink,
    coroutineContext: CoroutineContext,
    override val debug: Boolean,
) : ShuttleClient<Api>,
    Invoker,
    AtomicCloseableScope() {

    private val coroutineScope = CoroutineScope(coroutineContext + SupervisorJob())
    private val exceptionHandler = proxy.createExceptionHandler()
    private val nextProgramId = AtomicInt(Short.MIN_VALUE.toInt())

    private val programIdGenerator = ProgramIdentifierGenerator {
        nextProgramId.getAndIncrementChecking(Short.MAX_VALUE) {
            "Reached the maximum number of programs that can be created"
        }
    }

    override val api by lazy {
        FunctionFactoryImpl(programIdGenerator, this, 0).use(proxy::createApi)
    }

    override val programs by lazy {
        ProgramFactoryImpl(programIdGenerator, this, api)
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