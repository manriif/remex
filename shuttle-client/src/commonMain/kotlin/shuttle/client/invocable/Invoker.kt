package shuttle.client.invocable

import kotlinx.coroutines.CoroutineScope
import shuttle.adapter.Mapper
import shuttle.client.program.CompiledProgram
import shuttle.client.session.SessionManager
import shuttle.internal.getAndIncrementChecking
import shuttle.utils.closeable.UnsafeCloseableScope
import kotlin.concurrent.atomics.AtomicInt

internal class Invoker(
    private val coroutineScope: CoroutineScope,
    private val sessions: () -> SessionManager
) : UnsafeCloseableScope() {

    private val nextProgramId = AtomicInt(Short.MIN_VALUE.toInt())

    // The keys of the composites the services of the client declare, by mapper.
    val composites = mutableMapOf<Mapper<*, *>, Long>()

    fun generateIdentifier(): Short = notClosed {
        nextProgramId.getAndIncrementChecking(Short.MAX_VALUE) {
            "Reached the maximum number of programs that can be created"
        }
    }

    // Runs the program in the calling coroutine.
    suspend operator fun <Input, Export, Output> invoke(
        lazyProgram: Lazy<CompiledProgram<Input, Export, Output>>,
        input: Input
    ): Output {
        val sessions = notClosed({ "Invoker is closed" }) { sessions() }
        return InvokeExecution(lazyProgram, sessions, input).run()
    }

    fun <Input, Export, Output> call(
        lazyProgram: Lazy<CompiledProgram<Input, Export, Output>>,
        input: Input
    ): Call<Output> = notClosed({ "Invoker is closed" }) {
        CallImpl(lazyProgram, input, sessions(), coroutineScope)
    }
}
