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
package remex.client.invocable

import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty

/**
 * A program or a service function that the client runs on the server.
 *
 * [invoke] runs it and suspends until its output, like a suspend function. [call] runs it on its
 * own, and returns the [Call] that follows it.
 *
 * ```kotlin
 * // Suspends until the program returns
 * val deleted = purge("draft")
 *
 * // Runs on its own
 * val call = purge.call("draft")
 * val total = call.await()
 * ```
 *
 * @param Input the type of its input, like `String`
 * @param Import the reference that a program gets for the input, like `StringReference`
 * @param Export the reference that a program gives for the output, like `IntReference`
 * @param Output the type of its output, like `Int`
 */
public sealed interface Invocable<Input, Import, Export, Output> {

    /**
     * The delegate of a `val` that holds an invocable, like
     * `val purge by client.programs.creating(...) { ... }`.
     */
    public typealias Property<Input, Import, Export, Output> =
            ReadOnlyProperty<Any?, Invocable<Input, Import, Export, Output>>

    /**
     * What `creating` returns, which gives a `val` its delegate and the program the name of the
     * `val`.
     */
    public typealias Provider<Input, Import, Export, Output> =
            PropertyDelegateProvider<Any?, Property<Input, Import, Export, Output>>

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Runs it on the server with [input], and suspends until its output.
     *
     * Cancelling the calling coroutine cancels the run on the server. A failure on the server is
     * thrown here, like a fault of a service, a `ProgramAbortedException` or a
     * `LimitExceededException`. The first call of a program also builds it, so a mistake in its
     * body throws an `IllegalStateException` then.
     */
    public suspend operator fun invoke(input: Input): Output

    /**
     * Runs it on the server with [input], on its own, and returns the [Call] that follows it.
     *
     * The run goes on after this function returns, until it completes, [Call.cancel] stops it, or
     * the client closes.
     */
    public fun call(input: Input): Call<Output>

    /**
     * Returns the bytecode that runs it, as text, for debugging. It builds the program first when
     * no call did yet.
     */
    override fun toString(): String
}

///////////////////////////////////////////////////////////////////////////
// Without input
///////////////////////////////////////////////////////////////////////////

/**
 * Runs it on the server, like a Kotlin function without parameters, and suspends until its
 * output.
 */
public suspend operator fun <Output> Invocable<Unit, *, *, Output>.invoke(): Output = invoke(Unit)

/**
 * Runs it on the server on its own, and returns the [Call] that follows it.
 */
public fun <Output> Invocable<Unit, *, *, Output>.call(): Call<Output> = call(Unit)
