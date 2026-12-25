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

package remex.tests.property

import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.HandleBinding
import remex.annotation.ResourceBinding
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// A namespace, like SQLite in Ksqlite.
object Settings

// A handle reading like its parent marker, like a Ksqlite Buffer reads like a ReadableBuffer.
interface Readable {

    fun read(): Int
}

// A handle whose member is a var.
interface Counter : Readable {

    var count: Int
}

// A resource reading like the handle it extends, like a Ksqlite Buffer.
interface Tape : Readable {

    fun rewind()
}

@Service(
    id = "test.PropertyService",
    resources = [Tape::class],
    handles = [Readable::class, Counter::class]
)
interface PropertyService {

    var limit: Long

    var Settings.label: String

    fun counter(): Counter

    fun tape(value: Int): Tape

    fun twice(readable: Readable): Int

    fun same(tape: Tape): Tape

    fun reading(value: Int): Readable

    fun readable(tape: Tape): Readable

    // The sum of the values of the tapes the lambda gives, a missing one counting zero.
    fun total(count: Int, tape: (Int) -> Tape?): Int

    // The value of the tape the lambda gives.
    fun pick(tape: () -> Tape): Int
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

open class ServerReadable(val value: Int)

class ServerCounter(var count: Int) : ServerReadable(100)

// A handle equal to another holding the same value, like a data class.
class ValueReadable(value: Int) : ServerReadable(value) {

    override fun equals(other: Any?): Boolean = other is ValueReadable && other.value == value

    override fun hashCode(): Int = value
}

class ServerTape(value: Int) : ServerReadable(value), AutoCloseable {

    override fun close() = Unit
}

// A var without receiver is implemented as one. With a receiver, it is a getter and a setter
// taking it, like a function of the service body.
@ServerService(
    PropertyService::class,
    resources = [ResourceBinding(Tape::class, ServerTape::class)],
    handles = [
        HandleBinding(Readable::class, ServerReadable::class),
        HandleBinding(Counter::class, ServerCounter::class)
    ]
)
class PropertyServerService {

    private var label = "none"
    private val counter = ServerCounter(0)

    override var limit: Long = 0

    override fun label(receiver: Settings): String = label

    override fun label(receiver: Settings, value: String) {
        label = value
    }

    override fun counter(): ServerCounter = counter

    override fun read(receiver: ServerReadable): Int = receiver.value

    override fun count(receiver: ServerCounter): Int = receiver.count

    override fun count(receiver: ServerCounter, value: Int) {
        receiver.count = value
    }

    override fun tape(value: Int): ServerTape = ServerTape(value)

    override fun twice(readable: ServerReadable): Int = readable.value * 2

    override fun rewind(receiver: ServerTape) = Unit

    override fun same(tape: ServerTape): ServerTape = tape

    override fun reading(value: Int): ServerReadable = ValueReadable(value)

    override fun readable(tape: ServerTape): ServerReadable = tape

    override fun total(count: Int, tape: (Int) -> ServerTape?): Int =
        List(count) { tape(it)?.value ?: 0 }.sum()

    override fun pick(tape: () -> ServerTape): Int = tape().value
}

@ServerEnvironment(PropertyServerService::class)
interface PropertyServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(PropertyService::class)
class PropertyClientService

@ClientEnvironment(PropertyClientService::class)
interface PropertyClientEnvironment
