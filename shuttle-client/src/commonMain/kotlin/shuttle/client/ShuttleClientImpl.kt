@file:OptIn(ExperimentalAtomicApi::class)

package shuttle.client

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import shuttle.buffer.ShuttleSink
import shuttle.buffer.ShuttleSource
import shuttle.client.function.FunctionFactoryImpl
import shuttle.client.invocable.InvocableContext
import shuttle.client.invocable.Invocation
import shuttle.client.invocable.Invoker
import shuttle.client.program.ProgramFactoryImpl
import shuttle.closeable.AtomicCloseableScope
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.coroutines.CoroutineContext
import kotlin.getValue

internal class ShuttleClientImpl<Functions>(
    context: ShuttleClientContext<Functions>,
    private val source: ShuttleSource,
    private val sink: ShuttleSink,
    coroutineContext: CoroutineContext,
) : ShuttleClient<Functions>,
    Invoker,
    AtomicCloseableScope() {

    private val scope = CoroutineScope(coroutineContext + SupervisorJob())
    private val exceptionHandler = context.createExceptionHandler()

    override val functions by lazy { FunctionFactoryImpl(this).use(context::registerFunctions) }
    override val programs by lazy { ProgramFactoryImpl(this, functions) }

    override fun <Import, Input, Output, Export> execute(
        config: InvocableContext<Import, Input, Output, Export>,
        import: Import
    ): Invocation<Export> {
        TODO("Not yet implemented")
    }

    override fun onClose() {
        scope.cancel("Client is closed")
        programs.close()
    }
}