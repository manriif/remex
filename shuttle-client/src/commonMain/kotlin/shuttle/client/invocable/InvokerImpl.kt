package shuttle.client.invocable

import kotlinx.coroutines.CoroutineScope
import shuttle.client.program.CompiledProgram
import shuttle.client.session.SessionManager
import shuttle.getAndIncrementChecking
import shuttle.utils.closeable.UnsafeCloseableScope
import kotlin.concurrent.atomics.AtomicInt

internal class InvokerImpl(
    private val coroutineScope: CoroutineScope,
    private val sessions: () -> SessionManager
) : Invoker,
    UnsafeCloseableScope() {

    private val nextProgramId = AtomicInt(Short.MIN_VALUE.toInt())

    override fun generateIdentifier(): Short = notClosed {
        nextProgramId.getAndIncrementChecking(Short.MAX_VALUE) {
            "Reached the maximum number of programs that can be created"
        }
    }

    override fun <Input, Export, Output> invoke(
        lazyProgram: Lazy<CompiledProgram<Input, Export, Output>>,
        input: Input
    ): Invocation<Output> = notClosed({ "Invoker is closed" }) {
        InvocationImpl(lazyProgram, input, sessions(), coroutineScope)
    }
}