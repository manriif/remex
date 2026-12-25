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
package remex.tests

import remex.transport.ClientTransport
import remex.transport.ServerTransport
import remex.transport.memory.MemoryTransport

// The two sides of the transport the tests run over.
interface TestTransport :
    AutoCloseable,
    ClientTransport,
    ServerTransport<Unit> {

    // The window of its connections.
    val flowWindow: Int
}

// The memory transport, or Ktor's test engine when the JVM tests run through jvmKtorTest.
expect fun TestTransport(): TestTransport

class MemoryTestTransport(transport: MemoryTransport = MemoryTransport()) :
    TestTransport,
    AutoCloseable by transport,
    ClientTransport by transport,
    ServerTransport<Unit> by transport {

    override val flowWindow: Int = 64
}
