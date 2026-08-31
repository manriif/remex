@file:OptIn(ExperimentalAtomicApi::class)

package shuttle.client

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import shuttle.buffer.ShuttleSink
import shuttle.buffer.ShuttleSource
import shuttle.client.function.FunctionContainer
import shuttle.client.function.FunctionFactoryImpl
import shuttle.client.invocable.Invocation
import shuttle.client.invocable.Invoker
import shuttle.client.program.Program
import shuttle.client.program.ProgramFactoryImpl
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.closeable.AtomicCloseableScope
import shuttle.getAndIncrementChecking
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.coroutines.CoroutineContext

internal class ShuttleClientImpl<Functions : FunctionContainer>(
    proxy: ShuttleClientProxy<Functions>,
    private val source: ShuttleSource,
    private val sink: ShuttleSink,
    coroutineContext: CoroutineContext,
    override val debug: Boolean,
) : ShuttleClient<Functions>,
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

    override val functions by lazy {
        FunctionFactoryImpl(programIdGenerator, this).use(proxy::registerFunctions)
    }

    override val programs by lazy {
        ProgramFactoryImpl(programIdGenerator, this, functions)
    }

    override fun <Import, Export, Output> execute(
        program: Lazy<Program<Import, Export, Output>>,
        import: Import
    ): Invocation<Output> {
        TODO("Not yet implemented")
    }

    override fun onClose() {
        coroutineScope.cancel("Client is closed")
        programs.close()
    }
}