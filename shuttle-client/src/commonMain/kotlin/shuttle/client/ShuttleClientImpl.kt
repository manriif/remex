@file:OptIn(ExperimentalAtomicApi::class)

package shuttle.client

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import shuttle.buffer.ShuttleSink
import shuttle.buffer.ShuttleSource
import shuttle.client.function.FunctionContainer
import shuttle.client.function.FunctionFactoryImpl
import shuttle.client.program.Program
import shuttle.client.invocable.Invocation
import shuttle.client.invocable.Invoker
import shuttle.client.program.ProgramFactoryImpl
import shuttle.closeable.AtomicCloseableScope
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.coroutines.CoroutineContext
import kotlin.getValue

internal class ShuttleClientImpl<Functions : FunctionContainer>(
    proxy: ShuttleClientProxy<Functions>,
    private val source: ShuttleSource,
    private val sink: ShuttleSink,
    coroutineContext: CoroutineContext,
) : ShuttleClient<Functions>,
    Invoker,
    AtomicCloseableScope() {

    private val scope = CoroutineScope(coroutineContext + SupervisorJob())
    private val exceptionHandler = proxy.createExceptionHandler()

    override val functions by lazy { FunctionFactoryImpl(this, None).use(proxy::registerFunctions) }
    override val programs by lazy { ProgramFactoryImpl(this, functions) }

    override fun <Import, Export> execute(
        program: Program<Import, Export>,
        import: Import
    ): Invocation<Export> {
        TODO("Not yet implemented")
    }

    override fun onClose() {
        scope.cancel("Client is closed")
        programs.close()
    }
}