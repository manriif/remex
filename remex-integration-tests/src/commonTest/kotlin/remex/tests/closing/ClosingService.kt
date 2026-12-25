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
@file:Suppress("unused")

package remex.tests.closing

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.yield
import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.Fault
import remex.annotation.ResourceBinding
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.server.SuspendCloseable
import remex.stdlib.IllegalStateException

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// A buffer refusing to close while a statement uses it, like a Ksqlite buffer.
interface Buffer {

    fun size(): Int
}

// A stream that closes by suspending, and fails to close while it holds bytes it cannot store.
interface Stream {

    fun pending(): Int
}

// What a stream fails to close with, declared so that who closes it receives it typed.
@Fault
class Unstored(val bytes: Int) : IllegalStateException("$bytes bytes were not stored")

class UnstoredException(val bytes: Int) :
    kotlin.IllegalStateException("$bytes bytes were not stored")

@Service(
    id = "test.ClosingService",
    faults = [Unstored::class],
    resources = [Buffer::class, Stream::class]
)
interface ClosingService {

    fun buffer(): Buffer

    fun stream(pending: Int): Stream

    // The statements no longer use the buffers, and the streams hold no byte.
    fun unbind()
}

// Both directions of the fault, written once for the client and the server.
interface ClosingFaults : ClosingService.Faults {

    override fun unstored(throwable: Throwable): Unstored? =
        (throwable as? UnstoredException)?.let { Unstored(it.bytes) }

    override fun unstored(model: Unstored, cause: Throwable?): UnstoredException =
        UnstoredException(model.bytes)
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

class BoundBuffer : AutoCloseable {

    var bound = true
    var closed = false

    override fun close() {
        check(!bound) { "The buffer is in use" }
        closed = true
    }
}

// Its close waits for the gate of the service, then suspends once more, so it never ends in
// place.
class StoredStream(var pending: Int, private val gate: CompletableDeferred<Unit>) :
    SuspendCloseable {

    var attempts = 0
    val closing = CompletableDeferred<Unit>()
    val closed = CompletableDeferred<Unit>()

    override suspend fun close() {
        attempts++

        val _ = closing.complete(Unit)
        gate.await()
        yield()

        if (pending > 0) {
            throw UnstoredException(pending)
        }

        val _ = closed.complete(Unit)
    }
}

@ServerService(
    ClosingService::class,
    resources = [
        ResourceBinding(Buffer::class, BoundBuffer::class),
        ResourceBinding(Stream::class, StoredStream::class)
    ]
)
class ClosingServerService : ClosingFaults {

    val buffers = mutableListOf<BoundBuffer>()
    val streams = mutableListOf<StoredStream>()

    // Each stream once opened, for a test that waits for one that a program opens.
    val opened = Channel<StoredStream>(Channel.UNLIMITED)

    // What the close of a stream opened from now on waits for. Open, unless a test holds it.
    var gate = CompletableDeferred(Unit)

    override fun buffer(): BoundBuffer = BoundBuffer().also(buffers::add)

    override fun size(receiver: BoundBuffer): Int = 0

    override fun stream(pending: Int): StoredStream {
        val stream = StoredStream(pending, gate)

        streams += stream
        val _ = opened.trySend(stream)

        return stream
    }

    override fun pending(receiver: StoredStream): Int = receiver.pending

    override fun unbind() {
        buffers.forEach { it.bound = false }
        streams.forEach { it.pending = 0 }
    }
}

@ServerEnvironment(ClosingServerService::class)
interface ClosingServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(ClosingService::class)
class ClosingClientService : ClosingFaults

@ClientEnvironment(ClosingClientService::class)
interface ClosingClientEnvironment
