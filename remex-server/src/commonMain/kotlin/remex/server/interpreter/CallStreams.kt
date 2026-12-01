package remex.server.interpreter

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.currentCoroutineContext
import kotlin.coroutines.ContinuationInterceptor
import remex.server.adapter.FunctionResultWriter
import remex.server.adapter.FunctionArgumentReader

/**
 * The streams a service function receives, as Kotlin flows and collectors.
 * They work only during the call, since the invocation state behind them ends with it.
 * The invocation state is touched on the invocation dispatcher, whatever context collects.
 * A failing stream throws the Kotlin throwable of its program throwable into the function.
 * A function rethrowing it fails with that program throwable, not with a new match.
 * A flow it opens is called from the call of the task, like a Kotlin flow from its collection.
 */
internal class CallStreams(private val invocation: Invocation, private val task: Task) {

    /**
     * How the client declares what crosses, for the readers of the call.
     */
    val tables: SessionTables
        get() = invocation.host.tables

    private var active = true
    private var failures = emptyList<RuntimeThrowable>()

    fun end() {
        active = false
    }

    /**
     * The program throwable a stream failed with, when the function rethrows its throwable.
     */
    fun failure(throwable: Throwable): RuntimeThrowable? = failures.standingFor(throwable)

    fun <T> flow(handle: RuntimeValue, element: (elements: FunctionArgumentReader) -> T): Flow<T> =
        flow(invocation.source(handle), element)

    /**
     * Like a program loop, the collection closes on every way out, after its end included.
     */
    fun <T> flow(source: FlowSource, element: (elements: FunctionArgumentReader) -> T): Flow<T> =
        flow {
            val collection = onInvocation { invocation.open(source, task) }

            try {
                while (true) {
                    // An element converted when read touches the invocation, so it is read there.
                    val next = onInvocation {
                        invocation.next(collection, task)?.also { element ->
                            val _ = element.leaves
                        }
                    } ?: break
                    emit(element(ElementArgumentReader(next.leaves, next.parent, this@CallStreams)))
                }
            } finally {
                withContext(NonCancellable) { onInvocation { invocation.close(collection, task) } }
            }
        }

    fun <T> collector(
        handle: RuntimeValue,
        element: (value: T, results: FunctionResultWriter) -> Unit
    ): FlowCollector<T> {
        val target = resolve<CollectorTarget>(handle)

        // The invocation owns a resource an element holds, like one a function returns.
        return FlowCollector { value ->
            val leaves = ArrayDeque<RuntimeValue>()
            element(value, StackFunctionResultWriter(leaves, invocation))
            onInvocation { invocation.emit(target, leaves) }
        }
    }

    private suspend inline fun <T> onInvocation(crossinline block: suspend () -> T): T {
        check(active) {
            "A stream of a service function was used after the function returned"
        }

        // The throwable is rebuilt and kept on the invocation dispatcher, then thrown here.
        // Thrown out of withContext, coroutines could recover it as a copy, which is not the
        // throwable kept. A function already on the invocation dispatcher runs the block in place.
        val dispatcher = currentCoroutineContext()[ContinuationInterceptor]

        val failure = try {
            return if (dispatcher === invocation.dispatcher) {
                kept(block)
            } else {
                withContext(invocation.dispatcher) { kept(block) }
            }
        } catch (cause: ProgramException) {
            cause
        }

        throw failure.throwable.throwable
    }

    private suspend inline fun <T> kept(block: suspend () -> T): T = try {
        block()
    } catch (cause: ProgramException) {
        failures += cause.throwable
        val _ = cause.throwable.throwable
        throw cause
    }
}
