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
package remex.server.function

import remex.adapter.LeafReader
import remex.adapter.LeafWriter

/**
 * A service function, or a function of one of its types, as the interpreter calls it.
 * A regular function is called directly, without the cost of a suspend call.
 */
internal sealed interface ServerFunction {

    /**
     * How many of the last inputs the client does not know, which take their defaults.
     */
    val unknownInputs: Int

    class Regular(
        override val unknownInputs: Int = 0,
        val call: (arguments: LeafReader, results: LeafWriter) -> Unit
    ) : ServerFunction

    class Suspend(
        override val unknownInputs: Int = 0,
        val call: suspend (arguments: LeafReader, results: LeafWriter) -> Unit
    ) : ServerFunction

    /**
     * Runs its implementation through the blocking call, off the program thread.
     */
    class Blocking(
        override val unknownInputs: Int = 0,
        val call: suspend (
            arguments: LeafReader,
            results: LeafWriter,
            blocking: BlockingCall
        ) -> Unit
    ) : ServerFunction
}
