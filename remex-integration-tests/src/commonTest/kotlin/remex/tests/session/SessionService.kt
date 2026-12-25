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

package remex.tests.session

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.FlowCollector
import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.ResourceBinding
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// What a program holds while it waits on the server.
interface Lease

@Service(id = "test.SessionService", resources = [Lease::class])
interface SessionService {

    fun lease(): Lease

    // The same lease at each call.
    fun shared(): Lease

    // Waits until its program is cancelled.
    suspend fun hold(lease: Lease): Int

    // Counts up from start until its collector stops.
    suspend fun count(lease: Lease, start: Int, collector: FlowCollector<Int>)

    fun echo(value: Int): Int
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

class ServerLease : AutoCloseable {

    val closed = CompletableDeferred<Unit>()

    override fun close() {
        val _ = closed.complete(Unit)
    }
}

@ServerService(
    SessionService::class,
    resources = [ResourceBinding(Lease::class, ServerLease::class)]
)
class SessionServerService {

    val leases = mutableListOf<ServerLease>()
    val common = ServerLease()
    val held = CompletableDeferred<Unit>()

    override fun lease(): ServerLease = ServerLease().also(leases::add)

    override fun shared(): ServerLease = common

    override suspend fun hold(lease: ServerLease): Int {
        val _ = held.complete(Unit)
        awaitCancellation()
    }

    override suspend fun count(lease: ServerLease, start: Int, collector: FlowCollector<Int>) {
        var value = start

        while (true) {
            collector.emit(value++)
        }
    }

    override fun echo(value: Int): Int = value
}

@ServerEnvironment(SessionServerService::class)
interface SessionServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(SessionService::class)
class SessionClientService

@ClientEnvironment(SessionClientService::class)
interface SessionClientEnvironment
