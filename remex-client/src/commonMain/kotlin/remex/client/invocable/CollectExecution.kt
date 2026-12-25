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
package remex.client.invocable

import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.FlowCollector
import remex.adapter.LeafReader
import remex.client.field.MessageLeafReader
import remex.client.program.CompiledProgram
import remex.client.session.ClientSession
import remex.client.session.SessionManager
import remex.client.stream.ExecutionStreams
import remex.client.stream.GivenStreams
import remex.client.stream.InvocationStreams
import remex.client.stream.encodeCollectors
import remex.internal.codec.ValueBuffer
import remex.internal.codec.encode
import remex.internal.session.FlowClosure
import remex.internal.session.LayoutTable
import remex.internal.session.MessageKind
import remex.internal.session.crossingCapacity
import remex.internal.session.encodeClosure
import remex.transport.Reader
import remex.transport.Writer
import remex.utils.concurrent.SingleConsumerQueue

/**
 * Collects a flow a program returned. The server runs its producer again from the closure, and
 * each element goes to the collector. The flows and collectors of the input serve it too.
 *
 * @property table the layouts that the flow came with, which lay out its elements at [laidOut]
 * @property read reads an element from its leaves
 */
internal class CollectExecution<Input, T>(
    lazyProgram: Lazy<CompiledProgram<Input, *, *>>,
    sessions: SessionManager,
    private val input: Input,
    private val closure: FlowClosure,
    private val returnedThrough: ClientSession,
    private val table: LayoutTable,
    private val laidOut: Short,
    private val read: (elements: LeafReader) -> T,
    private val collector: FlowCollector<T>
) : ProgramExecution<CompiledProgram<Input, *, *>, Unit>(lazyProgram, sessions) {

    override val kind: MessageKind
        get() = Collect

    // The server runs the flow ahead of its collector like a flow crossing, by what this side
    // sends, so both sides count the same credit.
    private fun capacity(session: ClientSession): Int =
        crossingCapacity(closure.capacity, session.flowWindow)

    // What the input gave the server by its place when the collection was last sent.
    private lateinit var given: GivenStreams

    // A resource the closure holds resolves only in the session that returned the flow. The
    // flows, the collectors and the callbacks of the input are found again by writing it.
    override fun Writer.request(program: CompiledProgram<Input, *, *>, session: ClientSession) {
        check(session === returnedThrough || !closure.holdsResource()) {
            "A returned flow holding a resource collects only through its own connection"
        }

        val streams = GivenStreams()
        program.write(ValueBuffer(), input, session, streams)

        given = streams
        encodeClosure(closure)
        LayoutTable.encode(this, table)
        writeShort(laidOut)
        writeInt(capacity(session))
        encodeCollectors(program, streams, session.flowWindow)
    }

    override suspend fun receive(
        session: ClientSession,
        program: CompiledProgram<Input, *, *>,
        id: Long,
        inbox: SingleConsumerQueue<ClientSession.Incoming>
    ) {
        val flows = ProgramFlows(lazyProgram, sessions, input, session)
        val layouts = program.binary.layouts

        InvocationStreams.create(layouts, given, session, id, flows).use { streams ->
            read(session, program, inbox, Streams(session, flows, streams)) {}
        }
    }

    // The flow emits to its own collector, apart from those of the input.
    private inner class Streams(
        private val session: ClientSession,
        private val flows: ReturnedFlows,
        private val streams: InvocationStreams
    ) : ExecutionStreams by streams {

        // A failure downstream leaves the execution, which cancels it on the server.
        override suspend fun emit(message: Reader) {
            val index = message.readShort()

            if (index != FlowClosure.COLLECTOR) {
                return streams.emit(index, message)
            }

            val capacity = capacity(session)
            val reader = MessageLeafReader(message, table, layouts = null, session, flows)
            val job = currentCoroutineContext()[Job]

            repeat(message.readInt()) {
                job?.ensureActive()
                collector.emit(read(reader.begin(laidOut)))
                streams.took(index, capacity)
            }
        }
    }
}
