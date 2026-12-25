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
package remex.transport.memory

import remex.transport.ClientTransport
import remex.transport.ServerTransport

/**
 * A transport that connects a client and a server of the same process, in memory. One object is
 * both sides: the server and the client take the same transport.
 *
 * ```kotlin
 * val transport = MemoryTransport()
 *
 * val server = RemexServer.local(AppServerEnvironment(), transport)
 * val client = RemexClient(AppClientEnvironment(), transport)
 * ```
 *
 * Messages keep their values as they are, without encoding them. So a `ByteArray` reaches the
 * other side as the same array, which both sides then share. Closing the transport closes its
 * connections and refuses new ones.
 */
public interface MemoryTransport :
    AutoCloseable,
    ClientTransport,
    ServerTransport<Unit>

/**
 * Creates a transport that connects a client and a server of the same process.
 */
public fun MemoryTransport(): MemoryTransport = MemoryTransportImpl()