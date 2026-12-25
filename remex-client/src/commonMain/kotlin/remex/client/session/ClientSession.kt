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
package remex.client.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import remex.client.fault.CatchableImpl
import remex.client.fault.ancestors
import remex.client.fault.match
import remex.client.program.CompiledProgram
import remex.client.program.ProgramStackTrace
import remex.client.service.RegisteredService
import remex.internal.Protocol
import remex.internal.RemexBinary
import remex.internal.codec.decode
import remex.internal.codec.decodeList
import remex.internal.codec.encode
import remex.internal.codec.encodeCollection
import remex.internal.session.MessageKind
import remex.internal.session.Refusal
import remex.transport.ClientConnection
import remex.transport.ClientTransport
import remex.transport.Reader
import remex.transport.RemexTransportApi
import remex.transport.Writer
import remex.utils.closeable.AtomicCloseableScope
import remex.utils.concurrent.SingleConsumerQueue
import remex.utils.concurrent.SpinLock

/**
 * One connection after its handshake, with the programs installed through it.
 * The resource session is the id the server stamps the resources it keeps for this one. A server
 * that asked for binaries gets the binary of each program with its install.
 */
internal class ClientSession private constructor(
    private val connection: ClientConnection,
    private val services: List<RegisteredService>,
    val resourceSession: Long,
    private val binaries: Boolean,
    private val scope: CoroutineScope
) : AtomicCloseableScope() {

    private val inboxes = mutableMapOf<Long, SingleConsumerQueue<Incoming>>()
    private var failure: Throwable? = null
    private var nextInvocation = 0L
    private val lock = SpinLock()

    // The programs installed, and those whose install left, which the next executions skip.
    // Installs wait for each other, so an execution never leaves before the install of its
    // program.
    private val installed = mutableMapOf<Short, CompiledProgram<*, *, *>>()
    private val sent = mutableSetOf<Short>()
    private val installMutex = Mutex()

    val flowWindow: Int
        get() = connection.flowWindow

    override fun onClose() = connection.close()

    ///////////////////////////////////////////////////////////////////////////
    // Events
    ///////////////////////////////////////////////////////////////////////////

    fun onActive() = connection.onActive()

    fun onIdle() = connection.onIdle()

    ///////////////////////////////////////////////////////////////////////////
    // Writing
    ///////////////////////////////////////////////////////////////////////////

    class Incoming(
        val kind: MessageKind,
        val message: Reader
    )

    suspend fun send(message: Writer.() -> Unit) = connection.send(message)

    /**
     * Tells the server to close a resource, and waits until it did. The release leaves even when
     * the caller is cancelled, like a close in a finally. A close that fails on the server throws
     * its fault here, like a call. A connection that ends before the answer fails the wait like
     * the wait of a reply: the server closes the resource with the session, but nothing tells how
     * that close went.
     */
    suspend fun release(id: Long) {
        val inbox = SingleConsumerQueue<Incoming>()

        val exchange = lock.withLock {
            failure?.let { throw it }
            nextInvocation++.also { inboxes[it] = inbox }
        }

        try {
            withContext(NonCancellable) {
                send {
                    MessageKind.encode(Release)
                    writeLong(exchange)
                    writeLong(id)
                }
            }

            val answer = checkNotNull(inbox.take()) { "The session closed its inbox" }

            if (answer.kind == Failed) {
                throw fault(answer.message) { null }
            }
        } finally {
            lock.withLock { inboxes.remove(exchange) }
        }
    }

    /**
     * Sent once per session, before the first invocation of the program: its hash, so a server
     * that knows it runs it without its binary crossing again. A server that asked for binaries
     * holds no program, so the binary goes at once, and saves the round trip of a miss.
     */
    suspend fun install(program: CompiledProgram<*, *, *>) {
        val identifier = program.identifier

        if (lock.withLock { identifier in sent }) {
            return
        }

        installMutex.withLock {
            if (lock.withLock { installed.put(identifier, program) } == null) {
                send {
                    MessageKind.encode(Install)
                    writeShort(identifier)
                    writeBoolean(binaries)

                    if (binaries) {
                        RemexBinary.encode(program.binary)
                    } else {
                        writeByteArray(program.hash)
                    }
                }
            }

            lock.withLock { sent += identifier }
        }
    }

    // The binary of a program the server misses. Its executions wait for it on the server.
    private suspend fun installBinary(identifier: Short) {
        val program = lock.withLock { installed[identifier] }
            ?: error("The server misses program $identifier, which was never installed")

        send {
            MessageKind.encode(Binary)
            writeShort(identifier)
            RemexBinary.encode(program.binary)
        }
    }

    /**
     * Gives the block an invocation id and the messages the server sends for it.
     * A block leaving early, cancelled or failing, cancels the invocation on the server, without
     * any guarantee. The server ignores it for an invocation that already ended.
     */
    suspend fun <R> exchange(
        block: suspend (id: Long, inbox: SingleConsumerQueue<Incoming>) -> R
    ): R {
        val inbox = SingleConsumerQueue<Incoming>()

        val id = lock.withLock {
            failure?.let { throw it }
            nextInvocation++.also { inboxes[it] = inbox }
        }

        try {
            return block(id, inbox)
        } catch (cause: Throwable) {
            withContext(NonCancellable) {
                cancel(id)
            }

            throw cause
        } finally {
            lock.withLock { inboxes.remove(id) }
        }
    }

    // Best effort, the connection may be lost meanwhile. The server then cancels anyway.
    private suspend fun cancel(id: Long) {
        if (closed) {
            return
        }

        val _ = runCatching {
            send {
                MessageKind.encode(Cancel)
                writeLong(id)
            }
        }
    }

    /**
     * The fault that fits a throwable, then its cause when there is one, down to the root cause.
     */
    fun encodeFault(writer: Writer, throwable: Throwable) {
        services.match(throwable).encode(writer, this)

        val cause = throwable.cause
        writer.writeBoolean(cause != null)
        cause?.let { encodeFault(writer, it) }
    }

    /**
     * A known fault the server raised, then its cause when there is one, down to the root cause.
     * Each carries the [trace] of the frames it was raised at: the source line of the program
     * that raised it, when the program has source positions. The close of a resource has none.
     */
    fun fault(message: Reader, trace: (origin: List<Int>) -> ProgramStackTrace?): Throwable {
        val origin = message.decodeList { readInt() }
        val service = services[message.readShort().toInt()]

        // The server only sends concrete faults this client declared.
        val catchable = service.faults[message.readShort().toInt()] as? CatchableImpl.Concrete
            ?: error("The server sent an abstract fault")

        val throwable = catchable.reconstruct(message) {
            if (message.readBoolean()) fault(message, trace) else null
        }

        trace(origin)?.let(throwable::addSuppressed)
        return throwable
    }

    ///////////////////////////////////////////////////////////////////////////
    // Reading
    ///////////////////////////////////////////////////////////////////////////

    // Every server message starts with its kind and its invocation id.
    // A message for an invocation that already ended is dropped.
    @Suppress("SuppressedCancellationException")
    private suspend fun read() {
        val cause = try {
            dispatchAll()
        } catch (cause: Throwable) {
            cause
        }

        close()

        lock.withLock {
            failure = cause
            inboxes.values.forEach { it.close(cause) }
            inboxes.clear()
        }
    }

    private suspend fun dispatchAll(): Nothing {
        while (true) {
            dispatch(connection.receive())
        }
    }

    // A missed program is sent apart, so the reader goes on meanwhile.
    private fun dispatch(message: Reader) {
        val kind = MessageKind.decode(message)
        val id = message.readLong()

        if (kind == ProgramMissing) {
            scope.launch {
                val _ = runCatching { installBinary(id.toShort()) }
            }

            return
        }

        val inbox = lock.withLock { inboxes[id] }
        // Only a failed session closes its inboxes, and its executions already fail.
        inbox?.add(Incoming(kind, message))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("DestructuringDeclaration")
    companion object {

        @OptIn(RemexTransportApi::class)
        suspend fun open(
            transport: ClientTransport,
            services: List<RegisteredService>,
            coroutineScope: CoroutineScope
        ): ClientSession {
            val connection = transport.connect()

            val [resourceSession, binaries] = try {
                connection.send { handshake(services) }
                accept(connection.receive(), services)
            } catch (cause: Throwable) {
                connection.close()
                throw cause
            }

            val session = ClientSession(
                connection = connection,
                services = services,
                resourceSession = resourceSession,
                binaries = binaries,
                scope = coroutineScope
            )

            // The loop only hands each message to the execution that waits for it, so it runs
            // wherever the connection gives the message, without a dispatch of its own.
            coroutineScope.launch(Dispatchers.Unconfined) { session.read() }
            return session
        }

        ///////////////////////////////////////////////////////////////////////////
        // Handshake
        ///////////////////////////////////////////////////////////////////////////

        // The protocol version comes first, so an incompatible server stops before the rest.
        // A function or a fault is its signature, which holds its name and its wire types, and a
        // function its receiver too. An ancestor of a fault is its namespace and identifier. The
        // cases of an enum or a sealed hierarchy follow the order of their positions here, and the
        // fields of a model the order of its primary constructor.
        private fun Writer.handshake(services: List<RegisteredService>) {
            writeShort(Protocol.VERSION)

            encodeCollection(services) { service ->
                writeString(service.id)
                encodeCollection(service.functions) { writeLong(it.signature) }

                encodeCollection(service.faults) { fault ->
                    writeLong(fault.signature)

                    encodeCollection(services.ancestors(fault)) { ancestor ->
                        writeShort(ancestor.namespace)
                        writeShort(ancestor.identifier)
                    }
                }

                encodeCollection(service.cases) { cases ->
                    writeLong(cases.key)
                    encodeCollection(cases.cases) { writeLong(it) }
                }

                encodeCollection(service.models) { model ->
                    writeLong(model.key)
                    encodeCollection(model.fields) { writeLong(it) }
                }

                encodeCollection(service.composites) { writeLong(it.key) }
            }
        }

        // The resource session of an accepted connection, then whether its server asked for the
        // binary of each program with its install.
        private fun accept(
            message: Reader,
            services: List<RegisteredService>
        ): Pair<Long, Boolean> {
            if (!message.readBoolean()) {
                val reason = services.reason(Refusal.decode(message))
                error("The server refused the connection: $reason")
            }

            return message.readLong() to message.readBoolean()
        }

        // The server tells an entry by its place, this side names it.
        private fun List<RegisteredService>.reason(refusal: Refusal): String = when (refusal) {
            is Refusal.Reason -> refusal.text

            is Refusal.Function -> {
                val service = this[refusal.service.toInt()]
                val function = service.functions[refusal.function]
                val name = function.receiver?.let { "$it.${function.name}" } ?: function.name

                "Function $name of service ${service.id} is not offered, or has another " +
                        "signature on the server"
            }

            is Refusal.Fault -> {
                val service = this[refusal.service.toInt()]
                val fault = service.faults[refusal.fault].name

                "Fault $fault of service ${service.id} is not offered"
            }

            is Refusal.Model -> {
                val service = this[refusal.service.toInt()]
                val model = service.models[refusal.model].name

                "Model $model of service ${service.id} has fields that the server lacks, or in " +
                        "another order"
            }

            is Refusal.Composite -> {
                val service = this[refusal.service.toInt()]
                val composite = service.composites[refusal.composite].name

                "Composite $composite of service ${service.id} is not declared by the server, " +
                        "or with another mapper or transfer"
            }

            is Refusal.Ancestor -> {
                val service = this[refusal.service.toInt()]
                val fault = service.faults[refusal.fault]
                val ancestorService = this[refusal.ancestorService.toInt()]
                val ancestor = ancestorService.faults[refusal.ancestor.toInt()]

                "The ancestors of fault ${fault.name} of service ${service.id} changed, " +
                        "${ancestor.name} of service ${ancestorService.id} is missing or out " +
                        "of order"
            }
        }
    }
}
