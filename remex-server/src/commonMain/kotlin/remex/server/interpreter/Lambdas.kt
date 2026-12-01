package remex.server.interpreter

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.currentCoroutineContext
import remex.server.adapter.FunctionArgumentReader
import remex.server.adapter.FunctionResultWriter
import remex.server.adapter.ServiceLambdaCall
import kotlin.coroutines.Continuation
import kotlin.coroutines.startCoroutine

/**
 * A lambda a program passes to a service function: its body and the frame it captured.
 * Each call runs the body as a task on its own copy of the frame. Variables stay shared, like
 * those a Kotlin lambda captures.
 */
internal class Lambda(
    private val invocation: Invocation,
    private val entry: Int,

    /**
     * The frame the lambda captured, which each call copies.
     */
    val locals: Array<Any?>
) : ServiceLambdaCall {

    val functions = ServiceFunctions()

    // The caller does not suspend, so neither may the body. Called by a blocking implementation,
    // off the program thread, the body runs back on it, so program code keeps a single thread.
    // Once the program ended, the caller waits for the event the call runs as.
    override fun <R> call(
        values: (results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R
    ): R {
        if (invocation.host.ended) {
            return invocation.runEvent { run(values, result, caller = null, event = true) }
        }

        val blocking = invocation.blockingTask

        if (blocking != null) {
            return runBlockingOn(invocation.dispatcher) { run(values, result, blocking) }
        }

        return run(values, result, invocation.callingTask)
    }

    // The client compiler refuses a body that suspends, the server never trusts it.
    // The caller is the task whose call calls the lambda, unknown for an event.
    private fun <R> run(
        values: (results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R,
        caller: Task?,
        event: Boolean = false
    ): R {
        val task = task(values, caller, inPlace = true)
        var outcome: Result<RuntimeValue?>? = null

        if (!event) {
            invocation.calledLambda()
        }

        // The body stops with the job of its caller, which the crash of a body that suspended
        // cancels. An event has a job of its own.
        val job = caller?.job ?: Job()
        val body: suspend () -> RuntimeValue? = { task.run() }

        invocation.running(task) {
            body.startCoroutine(Continuation(job + task) { outcome = it })
        }

        val ended = outcome ?: run {
            if (caller == null) {
                job.cancel()
            }

            invalid("A lambda that is not suspend suspended")
        }

        ended.rethrow()
        return read(task, result)
    }

    // The body runs on the invocation dispatcher, like every task of the program, whatever the
    // context the service function calls it from.
    // Once the program ended, the call runs as an event.
    override suspend fun <R> callSuspend(
        values: (results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R
    ): R {
        if (invocation.host.ended) {
            return invocation.event { suspending(values, result, caller = null, event = true) }
        }

        return suspending(values, result, currentCoroutineContext()[Task]?.running())
    }

    private suspend fun <R> suspending(
        values: (results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R,
        caller: Task?,
        event: Boolean = false
    ): R {
        val task = task(values, caller)

        // The throwable is rebuilt on the invocation dispatcher, then thrown here. Thrown out of
        // withContext, coroutines could recover it as a copy, which is not the throwable kept.
        val failure = invocation.running(task) {
            task.runFor(caller) { job ->
                if (!event) {
                    invocation.calledLambda()
                }

                try {
                    val _ = task.run(job)
                    null
                } catch (cause: ProgramException) {
                    invocation.lambdaFailed(cause.throwable)
                }
            }
        }

        if (failure != null) {
            throw failure
        }

        return read(task, result)
    }

    // The values are pushed like the results of a call, which the body reads the same way.
    // The body is called from the call of its caller, like a Kotlin lambda.
    private fun task(
        values: (results: FunctionResultWriter) -> Unit,
        caller: Task?,
        inPlace: Boolean = false
    ): Task {
        val stack = ArrayDeque<RuntimeValue>()
        values(StackFunctionResultWriter(stack, invocation))

        return Task(invocation, entry, locals.copyOf(), stack, caller?.frames.orEmpty(), inPlace)
    }

    // A program throwable reaches the service function as the throwable it stands for. The
    // invocation keeps it, so the program gets its own throwable back when the function rethrows.
    private fun Result<RuntimeValue?>.rethrow() {
        val cause = exceptionOrNull() ?: return

        if (cause !is ProgramException) {
            throw cause
        }

        throw invocation.lambdaFailed(cause.throwable)
    }

    // The body ends with its result fields on the stack, the first one on top.
    private fun <R> read(task: Task, result: (arguments: FunctionArgumentReader) -> R): R {
        val streams = CallStreams(invocation, task)

        return try {
            result(StackFunctionArgumentReader(task.remaining, streams))
        } finally {
            streams.end()
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Functions
///////////////////////////////////////////////////////////////////////////

/**
 * The functions service functions get for a lambda of a program, one per Kotlin function type,
 * created once. Every call passing the lambda then gets the same function, like to remove a
 * listener it added.
 */
internal class ServiceFunctions {

    private val functions = mutableMapOf<String, Function<*>>()

    // A type key names a single function type, so the function kept under it has that type.
    @Suppress("UNCHECKED_CAST")
    fun <F : Function<*>> of(type: String, create: () -> F): F =
        functions.getOrPut(type, create) as F
}

///////////////////////////////////////////////////////////////////////////
// Client callbacks
///////////////////////////////////////////////////////////////////////////

/**
 * A callback of the client a program passes to a service function, by its index among the
 * callbacks of the input. Each call is a round trip to the client. The invocation keeps one per
 * index, so passing the same callback gives the same function.
 */
internal class ClientCallback(
    private val invocation: Invocation,
    val index: Short
) : ServiceLambdaCall {

    val functions = ServiceFunctions()

    // One that is not suspend blocks its caller, a @Blocking function, until the client answers.
    // Called from the program thread, which cannot wait, it fails the function.
    override fun <R> call(
        values: (results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R
    ): R {
        check(invocation.blockingTask != null) {
            "Only a @Blocking function calls a callback that is not suspend"
        }

        return blockOn { invocation.callback(this, values, result) }
    }

    override suspend fun <R> callSuspend(
        values: (results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R
    ): R = invocation.callback(this, values, result)
}

/**
 * What the client answers to a call of one of its callbacks.
 */
internal sealed interface CallbackReply {

    class Result(val leaves: List<RuntimeValue>) : CallbackReply

    /**
     * The fault the client matched to the failure of its callback.
     */
    class Failed(val throwable: RuntimeThrowable) : CallbackReply
}

/**
 * Reads the result of a callback, which holds no flow.
 */
internal class CallbackResultReader(leaves: List<RuntimeValue>, tables: SessionTables) :
    LeavesArgumentReader(leaves, tables),
    FunctionArgumentReader {

    override fun <T> readFlow(element: (elements: FunctionArgumentReader) -> T): Flow<T> =
        invalid(NO_FLOW)

    override fun <T> readFlowCollector(
        element: (value: T, results: FunctionResultWriter) -> Unit
    ): FlowCollector<T> = invalid(NO_FLOW)

    override fun <T> readNullableFlow(
        element: (elements: FunctionArgumentReader) -> T
    ): Flow<T>? = invalid(NO_FLOW)

    override fun <T> readNullableFlowCollector(
        element: (value: T, results: FunctionResultWriter) -> Unit
    ): FlowCollector<T>? = invalid(NO_FLOW)

    override fun absent(): FunctionArgumentReader = tables.absent

    private companion object {

        const val NO_FLOW = "The result of a callback holds no flow"
    }
}
