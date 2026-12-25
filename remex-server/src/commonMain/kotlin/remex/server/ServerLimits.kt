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
package remex.server

import remex.LimitExceededException
import kotlin.time.Duration

/**
 * The limits that a remote server sets on each session, so that a program of a client cannot
 * take more than its share. `ServerLimits()` gives every limit its default, and each parameter
 * changes one of them.
 *
 * ```kotlin
 * val server = RemexServer.remote(
 *     environment = AppServerEnvironment(),
 *     transport = transport,
 *     limits = { ServerLimits(instructions = 1_000_000, timeout = 30.seconds) }
 * )
 * ```
 *
 * An invocation that goes over a limit fails, and its caller gets a [LimitExceededException] that
 * names it. A program cannot catch it, and its session goes on. A session that installs more
 * programs than allowed closes.
 */
public class ServerLimits(
    /**
     * How many programs a session installs.
     */
    public val programs: Int = 256,

    /**
     * How many invocations a session runs at once.
     */
    public val invocations: Int = 64,

    /**
     * How many instructions an invocation runs. A step through many elements, like a sort or a
     * search, spends one per element, and building a value one per 64 bytes. Each flow element
     * that the invocation exchanges with the client gives them back, so a long subscription goes
     * on while a runaway loop stops.
     */
    public val instructions: Long = 10_000_000,

    /**
     * How many lambdas and tasks run one inside another.
     */
    public val depth: Int = 64,

    /**
     * How many elements a collection that a program builds holds, or bytes a byte array holds.
     */
    public val collectionSize: Int = 1_000_000,

    /**
     * How many characters a string that a program builds holds.
     */
    public val stringLength: Int = 10_000_000,

    /**
     * How many bytes the values of an invocation hold, as an estimate: its collections, strings,
     * byte arrays, tasks and frames. The values that it no longer reaches do not count.
     */
    public val memory: Long = 256L * 1024 * 1024,

    /**
     * How many elements a flow runs ahead of its collection.
     */
    public val flowBuffer: Int = 4096,

    /**
     * How long an invocation runs, without end by default.
     */
    public val timeout: Duration = Duration.INFINITE
) {

    internal companion object {

        /**
         * The limits of a local server: none.
         */
        val Unlimited = ServerLimits(
            programs = Int.MAX_VALUE,
            invocations = Int.MAX_VALUE,
            instructions = Long.MAX_VALUE,
            depth = Int.MAX_VALUE,
            collectionSize = Int.MAX_VALUE,
            stringLength = Int.MAX_VALUE,
            memory = Long.MAX_VALUE,
            flowBuffer = Int.MAX_VALUE
        )
    }
}
