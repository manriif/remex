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

package remex.tests.inheritance

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.HandleBinding
import remex.annotation.ProgramOnly
import remex.annotation.ResourceBinding
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// A handle whose members the resources that extend it inherit, like a Ksqlite ReadableBuffer.
interface Source {

    fun read(): Int

    fun skip(count: Int, wrap: Boolean = false): Int

    var limit: Int

    val position: Int

    fun values(): Flow<Int>

    fun <T> tagged(value: T): Pair<Int, T>

    fun describe(): String

    @ProgramOnly
    fun peek(): Int
}

// A handle that declares a member of its parent again.
interface Seekable : Source {

    override fun describe(): String

    fun seek(position: Int)
}

// A handle that declares a member of Source without extending it.
interface Named {

    fun describe(): String
}

// Its own read wins over the one of Source.
interface Tape : Source {

    override fun read(): Int

    fun rewind()
}

// Seekable, Source and Named all declare describe. Seekable is the nearest.
interface Disk : Seekable, Named

// Inherits the members of Source in programs only.
@ProgramOnly
interface Reel : Source

@Service(
    id = "test.InheritanceService",
    resources = [Tape::class, Disk::class, Reel::class],
    handles = [Source::class, Seekable::class, Named::class]
)
interface InheritanceService {

    fun tape(value: Int): Tape

    fun disk(value: Int): Disk

    fun reel(value: Int): Reel
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

open class ServerSource(val value: Int) {

    var position = 0
    var limit = 100
}

open class ServerSeekable(value: Int) : ServerSource(value)

interface ServerNamed

class ServerTape(value: Int) : ServerSource(value), AutoCloseable {

    override fun close() = Unit
}

class ServerDisk(value: Int) : ServerSeekable(value), ServerNamed, AutoCloseable {

    override fun close() = Unit
}

class ServerReel(value: Int) : ServerSource(value), AutoCloseable {

    override fun close() = Unit
}

@ServerService(
    InheritanceService::class,
    resources = [
        ResourceBinding(Tape::class, ServerTape::class),
        ResourceBinding(Disk::class, ServerDisk::class),
        ResourceBinding(Reel::class, ServerReel::class)
    ],
    handles = [
        HandleBinding(Source::class, ServerSource::class),
        HandleBinding(Seekable::class, ServerSeekable::class),
        HandleBinding(Named::class, ServerNamed::class)
    ]
)
class InheritanceServerService {

    override fun tape(value: Int): ServerTape = ServerTape(value)

    override fun disk(value: Int): ServerDisk = ServerDisk(value)

    override fun reel(value: Int): ServerReel = ServerReel(value)

    override fun read(receiver: ServerSource): Int = receiver.value

    override fun skip(receiver: ServerSource, count: Int, wrap: Boolean): Int {
        val position = receiver.position + count

        receiver.position = if (wrap) position % receiver.limit else position
        return receiver.position
    }

    override fun limit(receiver: ServerSource): Int = receiver.limit

    override fun limit(receiver: ServerSource, value: Int) {
        receiver.limit = value
    }

    override fun position(receiver: ServerSource): Int = receiver.position

    override fun values(receiver: ServerSource): Flow<Int> = flow {
        repeat(receiver.value) { emit(it) }
    }

    override fun <T> tagged(receiver: ServerSource, value: T): Pair<Int, T> =
        receiver.value to value

    override fun describe(receiver: ServerSource): String = "source ${receiver.value}"

    override fun peek(receiver: ServerSource): Int = -receiver.value

    override fun describe(receiver: ServerSeekable): String = "seekable ${receiver.value}"

    override fun seek(receiver: ServerSeekable, position: Int) {
        receiver.position = position
    }

    override fun describe(receiver: ServerNamed): String = "named"

    override fun read(receiver: ServerTape): Int = receiver.value * 10

    override fun rewind(receiver: ServerTape) {
        receiver.position = 0
    }
}

@ServerEnvironment(InheritanceServerService::class)
interface InheritanceServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(InheritanceService::class)
class InheritanceClientService

@ClientEnvironment(InheritanceClientService::class)
interface InheritanceClientEnvironment
