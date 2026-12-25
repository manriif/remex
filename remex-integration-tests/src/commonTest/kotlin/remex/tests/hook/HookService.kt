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

package remex.tests.hook

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.HandleBinding
import remex.annotation.Model
import remex.annotation.ResourceBinding
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.handle.ResourceHandle

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// A connection whose changes the client observes while it keeps using it, like a SQLite update
// hook.
interface Channel {

    fun send(value: Int)

    fun updates(): Flow<Int>

    val log: Log
}

// A handle of a channel with its own flow, like the write-ahead log of a Ksqlite connection.
interface Log {

    fun entries(): Flow<Int>
}

// A flow a program returns, from a channel it takes.
@Model
class Entries(val values: Flow<Int>)

@Model
class Opened(val channel: ResourceHandle<Channel>)

// A namespace with its own flow, like SQLite.logs() in Ksqlite.
object Hub

@Service(id = "test.HookService", resources = [Channel::class], handles = [Log::class])
interface HookService {

    fun open(): Channel

    fun Hub.counts(limit: Int, step: Int = 1): Flow<Int>
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

class ServerLog

class ServerChannel : AutoCloseable {

    val listeners = mutableListOf<(Int) -> Unit>()

    override fun close() = Unit
}

@ServerService(
    HookService::class,
    resources = [ResourceBinding(Channel::class, ServerChannel::class)],
    handles = [HandleBinding(Log::class, ServerLog::class)]
)
class HookServerService {

    override fun open(): ServerChannel = ServerChannel()

    override fun log(receiver: ServerChannel): ServerLog = ServerLog()

    override fun entries(receiver: ServerLog): Flow<Int> = flowOf(1, 2, 3)

    override fun counts(receiver: Hub, limit: Int, step: Int): Flow<Int> =
        (0 until limit step step).asFlow()

    override fun send(receiver: ServerChannel, value: Int) {
        receiver.listeners.toList().forEach { it(value) }
    }

    // The hook is installed while the client collects. The sender never waits, the buffer drops
    // the oldest changes when the client is slow. It first sends 0 once installed.
    override fun updates(receiver: ServerChannel): Flow<Int> = callbackFlow {
        val listener: (Int) -> Unit = { trySend(it) }

        receiver.listeners += listener
        trySend(0)

        awaitClose { receiver.listeners -= listener }
    }.buffer(64, BufferOverflow.DROP_OLDEST)
}

@ServerEnvironment(HookServerService::class)
interface HookServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(HookService::class)
class HookClientService

@ClientEnvironment(HookClientService::class)
interface HookClientEnvironment
