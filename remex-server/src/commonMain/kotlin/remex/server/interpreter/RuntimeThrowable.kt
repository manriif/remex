/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.server.interpreter

import remex.internal.codec.encodeCollection
import remex.server.fault.BoundFaults
import remex.server.fault.RegisteredFault
import remex.transport.Writer
import kotlin.coroutines.cancellation.CancellationException

/**
 * A throwable a program holds through a handle: a fault with its model, then its cause.
 */
internal sealed class RuntimeThrowable {

    abstract val cause: RuntimeThrowable?

    /**
     * What a service function sees when a stream it reads fails with it.
     */
    abstract val throwable: Throwable

    /**
     * The frames of the instruction that created or first raised it, innermost first, which the
     * client maps to the source lines of the program. Empty for a cause from a service function.
     */
    var origin: List<Int> = emptyList()
        private set

    abstract fun match(host: InvocationHost): FaultMatch

    /**
     * Keeps the first frames, like a Kotlin throwable keeps the stack trace it was created with
     * when it is rethrown.
     */
    fun raisedAt(frames: List<Int>) {
        if (origin.isEmpty()) {
            origin = frames
        }
    }

    /**
     * Whether it is the fault or one of its descendants, like a Kotlin catch clause.
     */
    open fun isFault(fault: RegisteredFault<*>, host: InvocationHost): Boolean =
        match(host).fault.isA(fault)

    /**
     * The data leaves, read as the fault, which is the matched one or one of its ancestors.
     */
    fun leaves(fault: RegisteredFault<*>, invocation: Invocation): List<RuntimeValue> =
        fault.leaves(match(invocation.host).model, invocation)

    /**
     * The fault as the client knows it: its origin, its leaves, then its cause, down to the root
     * cause.
     */
    fun encode(writer: Writer, invocation: Invocation) {
        val host = invocation.host

        writer.encodeCollection(origin) { writeInt(it) }
        host.encode(writer, match(host), invocation)

        val cause = cause
        writer.writeBoolean(cause != null)
        cause?.encode(writer, invocation)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Kinds
    ///////////////////////////////////////////////////////////////////////////

    /**
     * A fault the program created.
     */
    class Fault(
        private val match: FaultMatch,
        override val cause: RuntimeThrowable?
    ) : RuntimeThrowable() {

        override fun match(host: InvocationHost): FaultMatch = match

        // Rebuilt once, so a function rethrowing it rethrows this fault.
        override val throwable: Throwable by lazy { match.rebuild(cause?.throwable) }
    }

    /**
     * A Kotlin throwable, from a service function, an instruction or the close of a resource.
     * Cancellation is no fault. The faults of the called service are tried with those of its
     * dependencies and the stdlib ones, once. The close of a resource names [EVERY_SERVICE].
     */
    class Kotlin(
        override val throwable: Throwable,
        private val namespace: Short?
    ) : RuntimeThrowable() {

        private var match: FaultMatch? = null

        override val cause: RuntimeThrowable? by lazy {
            throwable.cause?.let { Kotlin(it, namespace) }
        }

        override fun match(host: InvocationHost): FaultMatch =
            match ?: host.match(throwable, namespace).also { match = it }

        override fun isFault(fault: RegisteredFault<*>, host: InvocationHost): Boolean =
            throwable !is CancellationException && super.isFault(fault, host)
    }
}

///////////////////////////////////////////////////////////////////////////
// Faults
///////////////////////////////////////////////////////////////////////////

/**
 * The namespace of a throwable that no service function raised, but that a service may declare
 * as a fault: the failure of the close of a resource. A resource names no service, so the faults
 * of every service are tried, in the order of the environment, before the stdlib ones.
 */
internal const val EVERY_SERVICE: Short = -1

/**
 * The fault of a throwable, with its model, and the faults its session bound.
 */
internal class FaultMatch(
    val fault: RegisteredFault<*>,
    val model: Any,
    private val bound: BoundFaults
) {

    /**
     * The throwable of the model, rebuilt by the nearest concrete fault from the matched one up.
     * The model is an instance of every ancestor, and the root is concrete.
     */
    fun rebuild(cause: Throwable?): Throwable = generateSequence(fault) { it.parent }
        .firstNotNullOf { bound.of(it) }
        .rebuild(model, cause)
}

/**
 * The most specific fault that fits the throwable. A fault loses to a fitting descendant,
 * then the first declared wins. The runtime class of the model refines it to a listed subclass.
 */
internal fun List<RegisteredFault<*>>.match(throwable: Throwable, bound: BoundFaults): FaultMatch? {
    val matches = mapNotNull { fault ->
        bound.of(fault)?.match(throwable)?.let { refine(fault, it, bound) }
    }

    return matches.firstOrNull { match ->
        matches.none { it.fault !== match.fault && it.fault.isA(match.fault) }
    }
}

// The deepest listed fault the model is an instance of, at least the matching fault.
private fun List<RegisteredFault<*>>.refine(
    fault: RegisteredFault<*>,
    model: Any,
    bound: BoundFaults
): FaultMatch {
    val refined = filter { it.model.isInstance(model) }.maxByOrNull { it.depth } ?: fault
    return FaultMatch(refined, model, bound)
}

///////////////////////////////////////////////////////////////////////////
// Exceptions
///////////////////////////////////////////////////////////////////////////

/**
 * Carries a program throwable through Kotlin code: tasks, awaits and channels.
 */
internal class ProgramException(val throwable: RuntimeThrowable) : Exception()

/**
 * The program aborted with an exit code. Programs cannot catch it.
 */
internal class AbortException(val code: Int) : Exception()

/**
 * The program throwable a service function rethrows, as it saw it. Across a coroutine boundary of
 * the function, coroutines may recover the throwable as a copy of the same class and message,
 * caused by the original. The copy stands for it too.
 */
internal fun List<RuntimeThrowable>.standingFor(throwable: Throwable): RuntimeThrowable? =
    firstOrNull { failure ->
        val original = failure.throwable

        throwable === original ||
                throwable.cause === original &&
                throwable::class == original::class &&
                throwable.message == original.message
    }
