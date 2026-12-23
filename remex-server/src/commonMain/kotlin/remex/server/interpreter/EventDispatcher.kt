package remex.server.interpreter

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlin.coroutines.CoroutineContext

/**
 * The dispatcher of the events of an invocation, what its lambdas run as once its program ended.
 * It runs them on the dispatcher of the program, marked as the program running on the thread. So
 * a lambda that an event calls knows that it is part of the event, wherever the event resumes.
 */
internal class EventDispatcher(
    private val invocation: Invocation,
    private val dispatcher: CoroutineDispatcher
) : CoroutineDispatcher() {

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        dispatcher.dispatch(context, Runnable { invocation.markedRunning { block.run() } })
    }
}
