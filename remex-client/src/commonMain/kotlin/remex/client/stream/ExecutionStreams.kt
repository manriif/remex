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
package remex.client.stream

import remex.transport.Reader

/**
 * Answers what the server asks about the flows, collectors and callbacks of an execution.
 */
internal interface ExecutionStreams {

    suspend fun open(message: Reader)

    suspend fun request(message: Reader)

    suspend fun close(message: Reader)

    suspend fun emit(message: Reader)

    fun call(message: Reader)
}

/**
 * The streams of a program whose input has no flow, collector or callback, which the server never
 * asks about.
 */
internal object NoStreams : ExecutionStreams {

    override suspend fun open(message: Reader) = unexpected()

    override suspend fun request(message: Reader) = unexpected()

    override suspend fun close(message: Reader) = unexpected()

    override suspend fun emit(message: Reader) = unexpected()

    override fun call(message: Reader) = unexpected()

    private fun unexpected(): Nothing = error("The server asked about a stream the program lacks")
}
