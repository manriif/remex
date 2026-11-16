package shuttle.server.interpreter

import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import shuttle.server.adapter.FunctionArgumentReader
import shuttle.server.adapter.FunctionResultWriter
import kotlin.coroutines.Continuation
import kotlin.coroutines.startCoroutine

// A lambda a program passes to a service function: its body and the frame it captured.
// Each call runs the body as a task on its own copy of the frame. Variables stay shared, like
// those a Kotlin lambda captures.
internal class Lambda(
    private val invocation: Invocation,
    private val entry: Int,
    private val locals: Array<Any?>
) {

    // The caller does not suspend, so neither may the body. Called by a blocking implementation,
    // off the program thread, the body runs back on it, so program code keeps a single thread.
    // Once the program ended, the caller waits for the event the call runs as.
    fun <R> call(
        arguments: (results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R
    ): R {
        if (invocation.host.ended) {
            return invocation.runEvent { run(arguments, result, caller = null, event = true) }
        }

        val blocking = invocation.blockingTask

        if (blocking != null) {
            return runBlockingOn(invocation.dispatcher) { run(arguments, result, blocking) }
        }

        return run(arguments, result, invocation.callingTask)
    }

    // The client compiler refuses a body that suspends, the server never trusts it.
    // The caller is the task whose call calls the lambda, unknown for an event.
    private fun <R> run(
        arguments: (results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R,
        caller: Task?,
        event: Boolean = false
    ): R {
        val task = task(arguments, caller)
        val job = Job()
        var outcome: Result<RuntimeValue?>? = null

        if (!event) {
            invocation.calledLambda()
        }

        val body: suspend () -> RuntimeValue? = { task.run() }
        body.startCoroutine(Continuation(job + InPlace + task) { outcome = it })

        val ended = outcome ?: run {
            job.cancel()
            invalid("A lambda that is not suspend suspended")
        }

        ended.rethrow()
        return read(task, result)
    }

    // The body runs on the invocation dispatcher, like every task of the program, whatever the
    // context the service function calls it from.
    // Once the program ended, the call runs as an event.
    suspend fun <R> callSuspend(
        arguments: (results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R
    ): R {
        if (invocation.host.ended) {
            return invocation.event { suspending(arguments, result, caller = null, event = true) }
        }

        return suspending(arguments, result, currentCoroutineContext()[Task])
    }

    private suspend fun <R> suspending(
        arguments: (results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R,
        caller: Task?,
        event: Boolean = false
    ): R {
        val task = task(arguments, caller)

        // The throwable is rebuilt on the invocation dispatcher, then thrown here. Thrown out of
        // withContext, coroutines could recover it as a copy, which is not the throwable kept.
        val failure = withContext(invocation.dispatcher + task) {
            if (!event) {
                invocation.calledLambda()
            }

            try {
                val _ = task.run()
                null
            } catch (cause: ProgramException) {
                invocation.lambdaFailed(cause.throwable)
            }
        }

        if (failure != null) {
            throw failure
        }

        return read(task, result)
    }

    // The arguments are pushed like the results of a call, which the body reads the same way.
    // The body is called from the call of its caller, like a Kotlin lambda.
    private fun task(arguments: (results: FunctionResultWriter) -> Unit, caller: Task?): Task {
        val stack = mutableListOf<RuntimeValue>()
        arguments(StackFunctionResultWriter(stack, invocation))

        return Task(invocation, entry, locals.copyOf(), stack, caller?.frames.orEmpty())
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
            result(StackFunctionArgumentReader(task.remaining, streams, invocation))
        } finally {
            streams.end()
        }
    }
}
