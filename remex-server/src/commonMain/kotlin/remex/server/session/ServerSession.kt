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
package remex.server.session

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.withTimeoutOrNull
import remex.LimitExceededException
import remex.ProgramAbortedException
import remex.adapter.LeafReader
import remex.internal.Protocol
import remex.internal.RemexBinary
import remex.internal.bytecode.Bytecode
import remex.internal.codec.ValueBuffer
import remex.internal.codec.decode
import remex.internal.codec.decodeList
import remex.internal.codec.encode
import remex.internal.codec.encodeCollection
import remex.internal.session.FlowClosure
import remex.internal.session.FlowClosure.Companion.COLLECTOR
import remex.internal.session.LayoutTable
import remex.internal.session.Leaf
import remex.internal.session.MessageKind
import remex.internal.session.ProgramLayouts
import remex.internal.session.Refusal
import remex.internal.session.StreamStatus
import remex.internal.session.crossingCapacity
import remex.internal.session.decodeClosure
import remex.internal.session.decodeLeaf
import remex.internal.session.encodeLeaf
import remex.server.ServerLimits
import remex.server.composite.RegisteredComposite
import remex.server.fault.BoundFaults
import remex.server.fault.RegisteredFault
import remex.server.function.RegisteredFunction
import remex.server.function.ServerFunction
import remex.server.interpreter.AbortException
import remex.server.interpreter.CallbackReply
import remex.server.interpreter.ClientElements
import remex.server.interpreter.DirectCallReader
import remex.server.interpreter.EVERY_SERVICE
import remex.server.interpreter.Export
import remex.server.interpreter.FaultMatch
import remex.server.interpreter.FlowSource
import remex.server.interpreter.InstalledProgram
import remex.server.interpreter.InvalidBytecode
import remex.server.interpreter.Invocation
import remex.server.interpreter.InvocationHost
import remex.server.interpreter.KnownFields
import remex.server.interpreter.LEAF_BYTES
import remex.server.interpreter.LayoutDecoder
import remex.server.interpreter.LayoutEncoder
import remex.server.interpreter.LeavesReader
import remex.server.interpreter.ProgramException
import remex.server.interpreter.ReceivedLeafReader
import remex.server.interpreter.ReceivedResources
import remex.server.interpreter.RuntimeThrowable
import remex.server.interpreter.RuntimeValue
import remex.server.interpreter.SessionTables
import remex.server.interpreter.StreamReply
import remex.server.interpreter.arrayBytes
import remex.server.interpreter.checkBuffer
import remex.server.interpreter.faultLeaf
import remex.server.interpreter.invalid
import remex.server.interpreter.keepResources
import remex.server.interpreter.leavesBytes
import remex.server.interpreter.match
import remex.server.interpreter.textBytes
import remex.server.resource.ResourceCounter
import remex.server.resource.SessionResources
import remex.server.service.CaseTable
import remex.server.service.EnvironmentService
import remex.server.service.RegisteredService
import remex.server.service.UnknownCaseException
import remex.server.service.ValueOrder
import remex.server.stdlib.RegisteredStdlib
import remex.transport.Connection
import remex.transport.Reader
import remex.transport.ServerConnection
import remex.transport.Writer
import remex.utils.concurrent.SingleConsumerQueue
import remex.utils.concurrent.SpinLock
import kotlin.LazyThreadSafetyMode.PUBLICATION
import kotlin.concurrent.Volatile
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.max
import kotlin.math.min
import kotlin.reflect.KClass
import kotlin.time.TimeSource

/**
 * One connection after its handshake: installs programs and runs their invocations.
 */
internal class ServerSession private constructor(
    private val connection: Connection,
    private val services: List<ConnectedService>,
    private val stdlib: Short,
    private val tables: SessionTables,
    counter: ResourceCounter,
    private val options: SessionOptions
) {

    // The concrete faults of every service, bound to the instances of the session.
    private val faults = BoundFaults(services.flatMap { it.bound })

    // For each service, the services whose faults its functions may raise: itself, then its
    // dependencies and theirs, in the order they are listed. A dependency that the client does
    // not declare is left out, since the client knows none of its faults.
    private val faultScopes: List<List<ConnectedService>> by lazy(PUBLICATION) {
        val byId = services.associateBy { it.service.id }
        services.map { faultScope(it, byId) }
    }

    // Where the client numbers each fault it knows, by namespace and identifier.
    private val positions = buildMap {
        services.forEachIndexed { namespace, service ->
            service.faults.forEachIndexed { identifier, fault ->
                put(fault, namespace.toShort() to identifier.toShort())
            }
        }
    }

    private val programs = mutableMapOf<Short, InstalledProgram>()
    private val invocations = mutableMapOf<Long, Running>()
    private val lock = SpinLock()

    // The executions of each program whose binary the client sends after its hash, in order.
    private val waiting = mutableMapOf<Short, MutableList<suspend () -> Unit>>()

    // Set once the connection is gone, which expires the lambdas programs left behind.
    @Volatile
    private var ended = false

    // The job serving the client, which cancels and awaits what runs below it when it ends.
    private lateinit var serving: Job

    // The resources exported to the client, closed when the connection ends.
    private val resources = SessionResources(counter, options.onCloseFailure)

    /**
     * The id of the session, the one that the calls of its client show.
     */
    val id: Long
        get() = resources.session

    // Each composite the services declare, by its key.
    private val composites = services
        .flatMap { it.service.composites.entries }
        .associate { it.key to it.value }

    // Each model the services cross, by its key. Programs name the ones they order by it.
    private val models = services
        .flatMap { it.service.models.entries }
        .associate { it.key to it.value }

    ///////////////////////////////////////////////////////////////////////////
    // Messages
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Serves the client until the connection is lost or the client breaks the protocol.
     * Running invocations are cancelled then, and the resources the client held are closed. A
     * close that suspends is waited for, so the session ends once every resource is closed.
     */
    suspend fun run() {
        try {
            serve()
        } finally {
            ended = true
            resources.closeAll()
        }
    }

    private suspend fun serve() = coroutineScope {
        serving = coroutineContext.job

        while (true) {
            val message = connection.receive()

            when (val kind = MessageKind.decode(message)) {
                Install -> install(message)
                Binary -> binary(message)

                Invoke -> execution(message) { id, program ->
                    invoke(id, program, message)
                }

                Collect -> execution(message) { id, program ->
                    collect(id, program, message)
                }

                Cancel -> cancel(message)
                Release -> release(message)
                StreamElements -> host(message)?.elements(message)
                CollectorAck -> host(message)?.ack(message)
                MessageKind.CallbackReply -> host(message)?.reply(message)
                else -> error("Unexpected $kind message from the client")
            }
        }
    }

    // A program comes as its binary from a client that was asked for binaries, and as its hash
    // otherwise. The executions of a program the server misses wait for its binary, which the
    // client sends once told.
    private suspend fun install(message: Reader) {
        val identifier = message.readShort()

        check(identifier !in programs && identifier !in waiting) {
            "Program $identifier is installed twice"
        }

        if (programs.size + waiting.size >= options.limits.programs) {
            throw LimitExceededException("programs")
        }

        val program = if (message.readBoolean()) {
            options.programs.put(RemexBinary.decode(message))
        } else {
            options.programs.get(message.readByteArray())
        }

        if (program == null) {
            waiting[identifier] = mutableListOf()
            return send(ProgramMissing, identifier.toLong())
        }

        programs[identifier] = program
    }

    private suspend fun binary(message: Reader) {
        val identifier = message.readShort()
        val executions = waiting.remove(identifier) ?: error("Program $identifier was not missed")

        programs[identifier] = options.programs.put(RemexBinary.decode(message))
        executions.forEach { it() }
    }

    // An execution names its invocation, then its program.
    private suspend fun CoroutineScope.execution(
        message: Reader,
        start: suspend CoroutineScope.(id: Long, program: InstalledProgram) -> Unit
    ) {
        val id = message.readLong()
        val identifier = message.readShort()
        val program = programs[identifier]
        val queue = waiting[identifier]

        when {
            program != null -> start(id, program)
            queue == null -> error("Program $identifier is not installed")

            waiting.values.sumOf { it.size } >= options.limits.invocations ->
                send(Limited, id) { writeString(ServerLimits::invocations.name) }

            else -> queue += { start(id, programs.getValue(identifier)) }
        }
    }

    // The collectors come with the invocation, then the inputs in the order of the program, each
    // decoded by its layout, read once when the client starts the invocation. The invocation
    // decodes them, so the session loop goes on meanwhile. A direct call decodes none: its
    // function reads them from the message.
    private suspend fun CoroutineScope.invoke(
        id: Long,
        program: InstalledProgram,
        message: Reader
    ) {
        val layouts = program.layouts
        val capacities = message.decodeCollectors(program)

        start(id, capacities.values) { dispatcher ->
            if (program.directCall >= 0) {
                val inputs = Inputs(size = 0)
                val host = Host(id, program, inputs, capacities, scope = this, message = message)

                return@start execute(id, program, dispatcher, host) { run(direct = true) }
            }

            val decoder = LayoutDecoder(layouts.table, resources)
            val inputs = Inputs(layouts.inputs.size)

            layouts.inputs.forEachIndexed { place, input ->
                inputs.put(place, decoder.decodeInput(message, input.layout), decoder.take())
            }

            val host = Host(id, program, inputs, capacities, scope = this)
            execute(id, program, dispatcher, host) { run() }
        }
    }

    // A flow a program returned, run again from its closure. The inputs it read come with it, then
    // the layouts of its elements, which the program never laid out, the capacity of its own
    // collector, then the collectors of the input. It emits to its own collector, buffered like
    // the flow.
    private suspend fun CoroutineScope.collect(
        id: Long,
        program: InstalledProgram,
        message: Reader
    ) {
        val closure = message.decodeClosure()
        val table = LayoutTable.decode(message)
        val element = message.readShort().also(table::check)
        val capacity = message.readInt()
        check(capacity >= 0) { "The returned flow has a negative capacity" }

        val collected = Collected(capacity, table, element)
        val capacities = message.decodeCollectors(program)

        start(id, capacities.values + capacity) { dispatcher ->
            val inputs = closure.inputs(program)
            val host = Host(id, program, inputs, capacities, scope = this, collected)

            execute(id, program, dispatcher, host) {
                collect(closure)
                emptyList()
            }
        }
    }

    // A running invocation. Its host comes once it executes, so a message of the client before
    // then is dropped. Its client left it once it is abandoned, and takes no reply of it.
    private class Running(val job: Job) {

        var host: Host? = null
        var abandoned = false
    }

    // The inputs of an invocation, each at the place of its layout among those of the program,
    // with the resources that it holds. An input that the invocation did not get is null.
    private class Inputs(size: Int) {

        private val values = arrayOfNulls<RuntimeValue>(size)
        private var resources: Array<ReceivedResources?>? = null

        fun put(place: Int, value: RuntimeValue, held: ReceivedResources?) {
            values[place] = value

            if (held != null) {
                val resources = resources ?: arrayOfNulls<ReceivedResources>(values.size)
                    .also { resources = it }

                resources[place] = held
            }
        }

        /**
         * The input, whose resources are checked at each read, so one closed meanwhile fails the
         * program.
         */
        fun get(place: Int): RuntimeValue? {
            val value = values.getOrNull(place)

            resources?.getOrNull(place)?.check()
            return value
        }
    }

    // The collector of a collected flow: how far it runs ahead, and the layouts of its elements.
    private class Collected(val capacity: Int, val table: LayoutTable, val element: Short)

    // An invocation fails before it starts when the session runs as many as it may, or when a
    // collector would buffer more than a flow may.
    private suspend fun CoroutineScope.start(
        id: Long,
        buffers: Collection<Int>,
        block: suspend CoroutineScope.(dispatcher: CoroutineDispatcher) -> Unit
    ) {
        // The program runs on one thread of the server dispatcher. It starts there, so it never
        // hops on and off it. Its coroutine is the scope of what the invocation launches.
        val dispatcher = options.dispatcher.limitedParallelism(1)
        val job = launch(dispatcher, start = LAZY) { block(dispatcher) }

        val limit = lock.withLock {
            check(id !in invocations) { "Invocation $id is already running" }

            when {
                invocations.size >= options.limits.invocations -> ServerLimits::invocations.name
                buffers.any { it > options.limits.flowBuffer } -> ServerLimits::flowBuffer.name

                else -> {
                    invocations[id] = Running(job)
                    null
                }
            }
        }

        if (limit == null) {
            job.start()
        } else {
            job.cancel()
            send(Limited, id) { writeString(limit) }
        }
    }

    // Best effort, the invocation may have ended meanwhile. The client sends it once it left the
    // invocation, so it never took a reply that was sent before. The resources that such a reply
    // was the first to hand over would stay kept with no one to close them, so they are closed:
    // here for an invocation that ended, and at its end for one that still runs.
    private fun CoroutineScope.cancel(message: Reader) {
        val id = message.readLong()
        val running = lock.withLock { invocations[id]?.also { it.abandoned = true } }

        if (running != null) {
            return running.job.cancel()
        }

        val returned = resources.returnedBy(id)

        if (returned.isNotEmpty()) {
            launch(start = UNDISPATCHED) { resources.close(returned) }
        }
    }

    // The client waits for the answer, so that its close returns once the resource was closed,
    // and with the failure of the close. A close may suspend, so it runs beside the loop, which
    // goes on reading. It starts in place: the session forgets the resource before the next
    // message, and a close that never suspends ends before it too.
    private fun CoroutineScope.release(message: Reader) {
        val id = message.readLong()
        val resource = resources.released(message.readLong())

        launch(start = UNDISPATCHED) {
            val failure = resource?.let { resources.closeAsked(it) }

            if (failure == null) {
                send(Released, id)
            } else {
                failRelease(id, failure)
            }
        }
    }

    // The fault of a close that the client asked for, sent like the one of a call. The close
    // failed outside of every invocation, and the model of a fault is laid out by one, so an
    // invocation of the empty program lays it out. A resource names no service, so the faults
    // of every service are tried.
    private suspend fun CoroutineScope.failRelease(id: Long, cause: Throwable) {
        val host = Host(id, EmptyProgram, Inputs(size = 0), capacities = emptyMap(), scope = this)

        val invocation = Invocation(
            program = EmptyProgram,
            host = host,
            dispatcher = options.dispatcher,
            blockingDispatcher = options.blockingDispatcher,
            limits = options.limits
        )

        val throwable = RuntimeThrowable.Kotlin(cause, EVERY_SERVICE)
        send(Failed, id) { throwable.encode(this, invocation) }
    }

    // The host of the invocation a message of the client is about. A message for an invocation
    // that ended is dropped.
    private fun host(message: Reader): Host? {
        val id = message.readLong()
        return lock.withLock { invocations[id]?.host }
    }

    // How many elements each collector of the input takes ahead of the program, by index.
    private fun Reader.decodeCollectors(program: InstalledProgram): Map<Short, Int> =
        program.layouts.collectors.indices.associate { index ->
            val capacity = readInt()
            check(capacity >= 0) { "Collector $index has a negative capacity" }
            index.toShort() to capacity
        }

    ///////////////////////////////////////////////////////////////////////////
    // Invocations
    ///////////////////////////////////////////////////////////////////////////

    // A cancelled invocation replies nothing, the client no longer listens.
    // The elements sent to the collectors of the client come before the end of the invocation.
    // The resources it created and did not export are closed when it ends.
    private suspend fun execute(
        id: Long,
        program: InstalledProgram,
        dispatcher: CoroutineDispatcher,
        host: Host,
        execution: suspend Invocation.() -> List<Export>
    ) {
        val invocation = Invocation(
            program = program,
            host = host,
            dispatcher = dispatcher,
            blockingDispatcher = options.blockingDispatcher,
            limits = options.limits
        )

        val started = options.events?.let { TimeSource.Monotonic.markNow() }
        var cause: Throwable? = null
        var closed = false

        // The resources it created and did not export, taken once and closed before any reply, so
        // a client learning that the invocation ended finds them closed. The program is over
        // then, also before any reply, so a lambda that it passed and that is called as soon as
        // the client hears of the end runs as an event. Most invocations leave nothing to close,
        // and are over here.
        fun unkept(): List<Any> {
            if (closed) {
                return emptyList()
            }

            closed = true
            val unkept = resources.unkept(invocation.resources)

            if (unkept.isEmpty()) {
                host.over()
            }

            return unkept
        }

        // The elements the program emitted leave before the reply too.
        suspend fun reply(kind: MessageKind, write: Writer.() -> Unit) {
            host.flush()
            closeTaken(unkept(), host::over)
            send(kind, id, write)
        }

        lock.withLock { invocations.getValue(id).host = host }
        options.events?.invoked(resources.session, id)

        try {
            val timeout = options.limits.timeout

            // An infinite timeout arms no timer, which web targets would set for each call.
            val exports = if (timeout.isInfinite()) {
                invocation.execution()
            } else {
                withTimeoutOrNull(timeout) { invocation.execution() }
                    ?: throw LimitExceededException(ServerLimits::timeout.name)
            }

            // The resources that the output returns are kept first, so a flow of the output
            // finds those that it reads kept, and the invocation closes only the others.
            if (program.exportsResources) {
                exports.forEach { it.value.keepResources(resources, reply = id) }
            }

            reply(Executed) {
                host.encoder.encodeLeaves(this, exports.map { it.value }, exports.map { it.layout })
            }
        } catch (cancellation: CancellationException) {
            cause = cancellation
            currentCoroutineContext().ensureActive()
            closeTaken(unkept(), host::over)
            crash(id, cancellation)
        } catch (failure: ProgramException) {
            cause = failure.throwable.throwable
            reply(Failed) { failure.throwable.encode(this, invocation) }
        } catch (limit: LimitExceededException) {
            cause = limit
            reply(Limited) { writeString(limit.limit) }
        } catch (abort: AbortException) {
            cause = ProgramAbortedException(abort.code)
            reply(Aborted) { writeInt(abort.code) }
        } catch (invalid: InvalidBytecode) {
            cause = invalid
            closeTaken(unkept(), host::over)
            crash(id, invalid, invalid.frames)
        } catch (failure: Throwable) {
            cause = failure
            closeTaken(unkept(), host::over)
            crash(id, failure)
        } finally {
            host.end()
            closeTaken(unkept(), host::over)

            val abandoned = lock.withLock { invocations.remove(id)?.abandoned == true }

            if (abandoned) {
                closeTaken(resources.returnedBy(id))
            }

            if (started != null) {
                options.events.completed(resources.session, id, started.elapsedNow(), cause)
            }
        }
    }

    // The inputs the closure and the flows it reads pulled, like those of an invocation.
    private fun FlowClosure.inputs(program: InstalledProgram): Inputs {
        val decoder = LayoutDecoder(program.layouts.table, resources)
        val inputs = Inputs(program.layouts.inputs.size)

        fun add(closure: FlowClosure) {
            closure.inputs.forEach { capture ->
                val place = program.inputPlace(capture.index)
                check(place >= 0) { "Local ${capture.index} is not an input" }

                inputs.put(place, decoder.value(capture.leaf), decoder.take())
            }

            closure.locals.forEach { (it.leaf as? Leaf.OfFlow)?.let { flow -> add(flow.closure) } }
        }

        add(this)
        return inputs
    }

    // Inline, so an invocation that leaves nothing to close ends without a suspending call.
    private suspend inline fun closeTaken(taken: List<Any>, closed: () -> Unit = {}) {
        if (taken.isNotEmpty()) {
            resources.close(taken)
            closed()
        }
    }

    // With the frames of the instruction it crashed at, when a task ran one.
    private suspend fun crash(id: Long, cause: Throwable, frames: List<Int> = emptyList()) =
        send(Crashed, id) {
            writeString(cause.toString())
            encodeCollection(frames) { writeInt(it) }
        }

    // Every server message starts with its kind and its invocation id.
    private suspend fun send(kind: MessageKind, id: Long, body: Writer.() -> Unit = {}) {
        connection.send {
            MessageKind.encode(kind)
            writeLong(id)
            body()
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Host
    ///////////////////////////////////////////////////////////////////////////

    // The capacities are those of the collectors of the client, by index, then the collector of a
    // collected flow. The senders of the collectors run in the scope. A direct call keeps its
    // message, which holds the arguments of its function, and has no input.
    private inner class Host(
        private val id: Long,
        private val program: InstalledProgram,
        private val inputs: Inputs,
        capacities: Map<Short, Int>,
        private val scope: CoroutineScope,
        collected: Collected? = null,
        private val message: Reader? = null
    ) : InvocationHost {

        private val layouts = program.layouts

        // Decodes what the client sends meanwhile, in the session loop only.
        private val decoder = LayoutDecoder(layouts.table, resources)

        /**
         * Encodes what the program sends, by the layouts of the program.
         */
        val encoder = LayoutEncoder(layouts.table, resources)

        // The client flows the program reads, by collection, and the collectors it emits to, by
        // index.
        private val streams = mutableMapOf<Long, ClientStream>()

        private val outboxes = buildMap {
            capacities.forEach { [index, capacity] ->
                val layout = layouts.collectors[index.toInt()]
                put(index, outbox(index, capacity, layouts.table, layout))
            }

            if (collected != null) {
                put(
                    COLLECTOR,
                    outbox(COLLECTOR, collected.capacity, collected.table, collected.element)
                )
            }
        }

        override val faults: BoundFaults
            get() = this@ServerSession.faults

        override val tables: SessionTables
            get() = this@ServerSession.tables

        @Volatile
        override var ended = false
            private set

        override val expired: Boolean
            get() = this@ServerSession.ended

        override val session: Job
            get() = serving

        // The calls of the callbacks of the client waiting for their reply, by call, with the
        // layouts of the callback.
        private val calls = mutableMapOf<Long, Pair<CompletableDeferred<CallbackReply>, Short>>()
        private var nextCall = 0L

        override suspend fun callback(index: Short, values: List<RuntimeValue>): CallbackReply {
            checkActive()

            val layout = layouts.callbacks.getOrNull(index.toInt())
                ?: invalid("Callback $index does not exist")

            if (layouts.table.holdsResource(layout.values)) {
                values.forEach { it.keepResources(resources) }
            }

            val reply = CompletableDeferred<CallbackReply>()
            val call = lock.withLock { nextCall++.also { calls[it] = reply to layout.result } }

            send(CallbackCall, id) {
                writeShort(index)
                writeLong(call)
                encoder.encodeElement(this, values, layout.values)
            }

            return reply.await()
        }

        /**
         * The call, then whether the callback gave its result, its leaves, or failed, its fault.
         * The leaves are decoded in the session loop, which owns the message, so a reply to a call
         * no longer waited for is dropped before.
         */
        fun reply(message: Reader) {
            val call = message.readLong()
            val [reply, result] = lock.withLock { calls.remove(call) } ?: return

            val outcome = if (message.readBoolean()) {
                CallbackReply.Result(decoder.decodeElement(message, result), decoder.take())
            } else {
                CallbackReply.Failed(message.decodeFault())
            }

            reply.complete(outcome)
        }

        /**
         * The program is over, so its lambdas run as events from now on. Its senders go on until
         * [end], since what it emitted leaves with its reply.
         */
        fun over() {
            ended = true
        }

        /**
         * The senders stop with the invocation, along with what they still hold.
         */
        fun end() {
            ended = true
            scope.coroutineContext.cancelChildren()
        }

        override suspend fun closeUnkept(resources: List<Any>) =
            closeTaken(this@ServerSession.resources.unkept(resources))

        // The client no longer answers an invocation that ended, like one a lambda runs in.
        private fun checkActive() = check(!ended) {
            "The program of this lambda ended, its client is gone"
        }

        // A resource is resolved when the invocation starts and checked when read, so a handle
        // closed meanwhile fails the program. Every read gives the same value.
        override fun import(index: Short): RuntimeValue =
            inputs.get(program.inputPlace(index)) ?: invalid("Local $index is not an input")

        override fun arguments(unknownInputs: Int): LeafReader = DirectCallReader(
            message = message ?: invalid("The invocation is no direct call"),
            program = program,
            tables = tables,
            resources = resources,
            unknownInputs = unknownInputs
        )

        override suspend fun close(resource: Any) {
            resources.forget(resource)
            resources.closeAsked(resource)?.let { throw it }
        }

        override suspend fun echo(message: String) =
            send(Echo, id) { writeString(message) }

        override fun function(namespace: Short, identifier: Short): ServerFunction =
            service(namespace).functions.getOrNull(identifier.toInt())
                ?: invalid("Function $identifier of service $namespace does not exist")

        override fun fault(namespace: Short, identifier: Short): RegisteredFault<*> =
            service(namespace).faults.getOrNull(identifier.toInt())
                ?: invalid("Fault $identifier of service $namespace does not exist")

        override fun compositeText(key: Long): (LeafReader) -> String =
            composite(key).text

        override fun order(key: Long): ValueOrder<*> {
            val order = composites[key]?.order ?: models[key]?.order
            return order ?: invalid("No service declares an order under the key $key")
        }

        private fun composite(key: Long): RegisteredComposite =
            composites[key] ?: invalid("No service declares the composite $key")

        // Every fault of the server is tried, even those the client does not know.
        // A fault of the service beats those of its dependencies, and every stdlib fault, as a
        // descendant or declared first. So the faults of a dependency are tried only when none
        // of the service fits, and the stdlib faults when none of a dependency fits either. The
        // first service with a fault that fits wins when every service is tried.
        // The stdlib throwable fault fits any throwable.
        override fun match(throwable: Throwable, namespace: Short?): FaultMatch {
            val builtins = services[stdlib.toInt()].service.faults

            val own = when (namespace) {
                null, stdlib -> null

                EVERY_SERVICE -> services.firstNotNullOfOrNull { connected ->
                    connected.service.faults
                        .takeIf { it !== builtins }
                        ?.match(throwable, faults)
                }

                else -> faultScope(namespace).firstNotNullOfOrNull { connected ->
                    connected.service.faults
                        .takeIf { it !== builtins }
                        ?.match(throwable, faults)
                }
            }

            return own
                ?: builtins.match(throwable, faults)
                ?: error("No fault fits $throwable")
        }

        override fun match(model: Any): FaultMatch {
            val builtins = services[stdlib.toInt()].service.faults
            val fault = builtins.first { it.model == model::class }

            return FaultMatch(fault, model, faults)
        }

        // An older client may not know the fault, so its nearest known ancestor is sent. Nor may
        // it know the case of a value that the fault holds, then the nearest ancestor without that
        // value is sent. The model is an instance of every ancestor, and every client knows the
        // root.
        override fun encode(writer: Writer, match: FaultMatch, invocation: Invocation) {
            val [fault, leaves] = generateSequence(match.fault) { it.parent }
                .filter { it is Concrete && it in positions }
                .firstNotNullOf { fault ->
                    fault.knownLeaves(match.model, invocation)?.let { fault to it }
                }

            val [namespace, identifier] = positions.getValue(fault)

            writer.writeShort(namespace)
            writer.writeShort(identifier)
            leaves.forEach { writer.encodeLeaf(it) }
        }

        // The leaves of the model as the fault holds them, null when one holds a case that the
        // client does not know.
        private fun RegisteredFault<*>.knownLeaves(
            model: Any,
            invocation: Invocation
        ): List<Leaf?>? = try {
            leaves(model, invocation).map { it.faultLeaf() }
        } catch (_: UnknownCaseException) {
            null
        }

        ///////////////////////////////////////////////////////////////////////////
        // Client flows
        ///////////////////////////////////////////////////////////////////////////

        // A root flow, or a flow field of an element of an open collection. The client sends
        // elements up to the capacity before the server asks for more. Elements that hold a
        // flow are read one at a time, since each opens its flows while it is the current one.
        override suspend fun open(
            collection: Long,
            source: FlowSource.Client,
            straight: Boolean
        ): ClientElements {
            checkActive()

            val capacity = crossingCapacity(source.capacity, connection.flowWindow)
            options.limits.checkBuffer(capacity)

            val layout = layout(source)
            val table = layouts.table
            val kept = straight && table.isPlain(layout) && !table.nests(layout)
            val stream = ClientStream(collection, capacity, layout, kept)

            lock.withLock { streams[collection] = stream }

            send(StreamOpen, id) {
                writeLong(collection)
                writeShort(source.stream)
                writeInt(capacity)
                writeBoolean(source.parent != null)

                source.parent?.let { parent ->
                    writeLong(parent.collection)
                    writeInt(parent.element)
                }
            }

            return stream
        }

        // The elements of a root flow, or of a nested flow of the elements of its parent.
        private fun layout(source: FlowSource.Client): Short {
            val parent = source.parent
                ?: return layouts.streams.getOrNull(source.stream.toInt())
                ?: invalid("Flow ${source.stream} does not exist")

            // A nested flow opens from the current element of its parent only, like the client
            // keeps only that element.
            val stream = lock.withLock { streams[parent.collection] }

            check(stream != null && stream.taken == parent.element + 1) {
                "A nested flow is read only while its element is the current one"
            }

            return layouts.table.nested(stream.layout, source.stream.toInt())
        }

        override suspend fun close(collection: Long) {
            lock.withLock { streams.remove(collection) }
            send(StreamClose, id) { writeLong(collection) }
        }

        /**
         * Elements of a client flow, decoded in the session loop, which owns the message. Those
         * of a flow the program stopped reading are dropped.
         */
        fun elements(message: Reader) {
            val collection = message.readLong()
            lock.withLock { streams[collection] }?.receive(message)
        }

        // A client flow the program reads. The client gets credit for the capacity, then the
        // server gives back what it took, half the capacity at a time. Without capacity, the
        // server asks for each element when it needs one, like a rendezvous channel.
        private inner class ClientStream(
            private val collection: Long,
            private val capacity: Int,
            val layout: Short,
            override val kept: Boolean
        ) : ClientElements {

            private val replies = SingleConsumerQueue<StreamReply>()
            private var untold = 0

            override var taken = 0
                private set

            // The credit the client got, and the elements it sent.
            @Volatile
            private var granted = capacity.toLong()
            private var received = 0L

            // The bytes of the elements received, and of those the program took, each counted
            // by one side. The credit counts elements, each as large as a message, so the bytes
            // waiting are bounded apart.
            private var receivedBytes = 0L

            @Volatile
            private var takenBytes = 0L

            private var exceeded = false

            // The elements of a message kept as they came, how many of them the function did
            // not get yet, and how many it got last, which count as taken once it asks for more.
            private var keptElements: StreamReply.Kept? = null
            private var keptLeft = 0
            private var handed = 0

            /**
             * The elements, then whether the flow ended. Past the memory budget of the
             * invocation, the flow stops, and the program fails when it reads that far.
             */
            fun receive(message: Reader) {
                if (exceeded) {
                    return
                }

                val count = message.readInt()
                received += count

                check(received <= granted) {
                    "The client sent more elements of collection $collection than it was asked"
                }

                val batch = ArrayList<StreamReply>(if (kept) 2 else count + 1)

                if (kept) {
                    keep(message, count)?.let(batch::add)
                } else {
                    repeat(count) {
                        val leaves = decoder.decodeElement(message, layout)
                        val bytes = leavesBytes(leaves)

                        receivedBytes += bytes
                        batch += StreamReply.Next(leaves, bytes, decoder.take())
                    }
                }

                if (receivedBytes - takenBytes > options.limits.memory) {
                    exceeded = true
                    batch += StreamReply.Exceeded
                } else {
                    when (StreamStatus.decode(message)) {
                        Open -> Unit
                        End -> batch += StreamReply.End
                        Failed -> batch += StreamReply.Failed(message.decodeFault())
                    }
                }

                replies.addAll(batch)
            }

            // The elements of a message, copied as they came. A server without a memory budget
            // skips their bytes, which only the budget reads.
            private fun keep(message: Reader, count: Int): StreamReply.Kept? {
                if (count == 0) {
                    return null
                }

                val table = layouts.table
                val buffer = ValueBuffer()

                repeat(count) { table.copyElement(message, buffer, layout) }

                val bytes = when (options.limits.memory) {
                    Long.MAX_VALUE -> 0L
                    else -> buffer.bytes(LEAF_BYTES, ::textBytes, ::arrayBytes)
                }

                val reader = ReceivedLeafReader(buffer.reader(), table, tables, resources)

                receivedBytes += bytes
                return StreamReply.Kept(reader, layout, count, bytes)
            }

            // On the invocation dispatcher, like the program reading the flow.
            override suspend fun next(): StreamReply {
                checkActive()

                if (kept) {
                    return nextKept()
                }

                val reply = reply()

                if (reply is StreamReply.Next) {
                    took(count = 1, reply.bytes.toLong())
                }

                return reply
            }

            // The next reply, asked for when the flow has no capacity.
            private suspend fun reply(): StreamReply = replies.poll() ?: run {
                if (capacity == 0) {
                    request(1)
                }

                checkNotNull(replies.take()) { "The replies of a client flow never end" }
            }

            // The function took elements, which the client hears half the capacity at a time.
            private suspend fun took(count: Int, bytes: Long) {
                taken += count
                untold += count
                takenBytes += bytes

                if (capacity > 0 && untold >= max(1, capacity / 2)) {
                    request(untold)
                }
            }

            // The elements kept as they came, at most half the capacity at a time, so the client
            // hears of them as often as of elements read one at a time. Those that the function
            // got last count as taken now that it asks for more, so the client never runs
            // further ahead of it than the capacity.
            private suspend fun nextKept(): StreamReply {
                if (handed > 0) {
                    val bytes = if (keptLeft == 0) keptElements?.bytes ?: 0L else 0L

                    took(handed, bytes)
                    handed = 0
                }

                if (keptLeft == 0) {
                    val reply = reply()

                    if (reply !is StreamReply.Kept) {
                        return reply
                    }

                    keptElements = reply
                    keptLeft = reply.count
                }

                val elements = checkNotNull(keptElements) { "No element is kept" }

                handed = min(keptLeft, max(1, capacity / 2))
                keptLeft -= handed

                return elements.next(handed)
            }

            // The current element tells the client the ones it no longer keeps for nested flows.
            private suspend fun request(count: Int) {
                granted += count
                untold = 0

                send(StreamRequest, id) {
                    writeLong(collection)
                    writeInt(count)
                    writeInt(taken - 1)
                }
            }
        }

        ///////////////////////////////////////////////////////////////////////////
        // Client collectors
        ///////////////////////////////////////////////////////////////////////////

        // The session keeps a resource an element holds, the client receives its id.
        override suspend fun emit(collector: Short, leaves: List<RuntimeValue>) {
            checkActive()

            val outbox = outboxes[collector] ?: invalid("Collector $collector does not exist")
            outbox.emit(leaves)
        }

        override fun tryEmit(collector: Short, leaves: List<RuntimeValue>): Boolean =
            !ended && outboxes[collector]?.tryEmit(leaves) == true

        /**
         * How many elements a collector took, decoded in the session loop.
         */
        fun ack(message: Reader) {
            val collector = message.readShort()
            checkNotNull(outboxes[collector]) { "Collector $collector does not exist" }.ack(message)
        }

        /**
         * Sends what the collectors still hold.
         */
        suspend fun flush() = outboxes.values.forEach { it.flush() }

        // An element of builtin values only is encoded where it is sent, by any thread, like one
        // that the program waits for. Any other is encoded on the program thread, which alone
        // reads what the program holds, and sent later.
        private fun outbox(
            collector: Short,
            capacity: Int,
            table: LayoutTable,
            layout: Short
        ): Outbox<*> {
            val encoder = LayoutEncoder(table, resources)
            val resourceful = table.holdsResource(layout)

            if (capacity == 0 || table.isFlat(layout)) {
                return object : Outbox<List<RuntimeValue>>(collector, capacity) {

                    override fun element(leaves: List<RuntimeValue>): List<RuntimeValue> {
                        if (resourceful) {
                            leaves.forEach { it.keepResources(resources) }
                        }

                        return leaves
                    }

                    override fun Writer.write(element: List<RuntimeValue>) =
                        encoder.encodeElement(this, element, layout)
                }
            }

            return object : Outbox<ValueBuffer>(collector, capacity) {

                override fun element(leaves: List<RuntimeValue>): ValueBuffer {
                    if (resourceful) {
                        leaves.forEach { it.keepResources(resources) }
                    }

                    return ValueBuffer().also { encoder.encodeElement(it, leaves, layout) }
                }

                override fun Writer.write(element: ValueBuffer) = element.writeTo(this)
            }
        }

        // The elements the program emits to a client collector, sent in batches as it goes on.
        // Without capacity, an emit returns once the collector took its element, and fails with
        // it, like a Kotlin emit. With one, the program runs up to it ahead of the collector, like
        // a flow collected through buffer.
        private abstract inner class Outbox<E : Any>(
            private val collector: Short,
            capacity: Int
        ) {

            private val elements = SingleConsumerQueue<E>()

            // Without capacity, the emits waiting for their element to be taken, oldest first,
            // each completed with the failure of the collector, if any.
            private val waiting = SingleConsumerQueue<CompletableDeferred<RuntimeThrowable?>>()

            // With a capacity, the room the collector has left. An unlimited one always has some.
            private val room = when (capacity) {
                0, Channel.UNLIMITED -> null
                else -> Semaphore(capacity)
            }

            // Sends what the program emitted meanwhile in one message, on the server dispatcher,
            // apart from the program. Without capacity, the program waits for each element, so
            // each one leaves alone, at once.
            private val sender = if (capacity == 0) null else scope.launch(options.dispatcher) {
                do {
                    val batch = ArrayList<E>()
                    val ended = elements.drain(batch)

                    if (batch.isNotEmpty()) {
                        deliver(batch)
                    }
                } while (!ended)
            }

            /**
             * What the leaves of an emitted element are kept as until they are sent, made on the
             * program thread.
             */
            protected abstract fun element(leaves: List<RuntimeValue>): E

            /**
             * Writes an element when it is sent.
             */
            protected abstract fun Writer.write(element: E)

            // On the invocation dispatcher, like the program emitting.
            suspend fun emit(leaves: List<RuntimeValue>) {
                val element = element(leaves)

                if (sender != null) {
                    room?.acquire()
                    elements.add(element)
                    return
                }

                val taken = CompletableDeferred<RuntimeThrowable?>()

                waiting.add(taken)
                deliver(listOf(element))
                taken.await()?.let { throw ProgramException(it) }
            }

            /**
             * Takes the element at once when the collector has room for it. False when the
             * program has to wait for the collector, through [emit].
             */
            fun tryEmit(leaves: List<RuntimeValue>): Boolean {
                if (sender == null || room?.tryAcquire() == false) {
                    return false
                }

                elements.add(element(leaves))
                return true
            }

            /**
             * The count of elements, then whether the last one failed, with its fault.
             */
            fun ack(message: Reader) {
                val count = message.readInt()
                val failure = if (message.readBoolean()) message.decodeFault() else null

                repeat(count) { index ->
                    if (sender == null) {
                        val taken = checkNotNull(waiting.poll()) {
                            "Collector $collector took elements it was never sent"
                        }

                        val _ = taken.complete(failure.takeIf { index == count - 1 })
                    } else {
                        checkNotNull(room) { "Collector $collector never makes the program wait" }
                            .release()
                    }
                }
            }

            suspend fun flush() {
                elements.close()
                sender?.join()
            }

            private suspend fun deliver(batch: List<E>) = send(CollectorEmit, id) {
                writeShort(collector)
                encodeCollection(batch) { write(it) }
            }
        }

        // On the program thread, apart from what the session loop decodes meanwhile. The
        // resources that the leaf holds are checked at once.
        override fun value(leaf: Leaf?): RuntimeValue {
            val decoder = LayoutDecoder(layouts.table, resources)
            val value = decoder.value(leaf)

            decoder.take()?.check()
            return value
        }

        // A concrete fault the client knows, its typed leaves, then its cause, down to the root.
        // The model is built here, like the one of a fault a program creates, once the message is
        // read. A model that the client cannot give, like one with a field it does not know and
        // that has no default, fails like a Kotlin exception.
        private fun Reader.decodeFault(): RuntimeThrowable {
            val namespace = readShort()
            val identifier = readShort()

            val fault = fault(namespace, identifier) as? RegisteredFault.Concrete
                ?: invalid("Fault $identifier of service $namespace is abstract")

            val leaves = decodeList { decodeLeaf() }.map(::faultValue)
            val cause = if (readBoolean()) decodeFault() else null

            val model = try {
                fault.read(LeavesReader(leaves, tables))
            } catch (failure: IllegalArgumentException) {
                return RuntimeThrowable.Kotlin(failure, namespace)
            }

            return RuntimeThrowable.Fault(FaultMatch(fault, model, faults), cause)
        }

        // Faults hold no resources nor flows, which would outlive the call raising them. A flow is
        // refused like any flow outside a captured local.
        private fun faultValue(leaf: Leaf?): RuntimeValue {
            val value = decoder.value(leaf)

            if (decoder.take() != null) {
                invalid("A fault cannot hold a resource")
            }

            return value
        }

        private fun service(namespace: Short): ConnectedService =
            services.getOrNull(namespace.toInt()) ?: invalid("Service $namespace does not exist")

        private fun faultScope(namespace: Short): List<ConnectedService> =
            faultScopes.getOrNull(namespace.toInt())
                ?: invalid("Service $namespace does not exist")
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        // A service, then its dependencies and theirs, each right after the one that lists it.
        // A cycle stops at the service seen first.
        private fun faultScope(
            service: ConnectedService,
            byId: Map<String, ConnectedService>
        ): List<ConnectedService> {
            val scope = linkedSetOf<ConnectedService>()

            fun visit(connected: ConnectedService) {
                if (scope.add(connected)) {
                    connected.service.dependencies.forEach { byId[it]?.let(::visit) }
                }
            }

            visit(service)
            return scope.toList()
        }

        // The program of an invocation that runs none and only lays out a fault, see failRelease.
        private val EmptyProgram = InstalledProgram(
            RemexBinary(
                code = Bytecode(ByteArray(0)),
                constants = emptyList(),
                locals = emptyList(),
                layouts = ProgramLayouts(
                    table = LayoutTable(emptyList()),
                    inputs = emptyList(),
                    exports = emptyMap(),
                    streams = emptyList(),
                    collectors = emptyList(),
                    callbacks = emptyList()
                )
            )
        )

        /**
         * Answers the handshake. A refused client gets the reason and no session. The client
         * stamps its resource handles with the session id, which names the session too. It is
         * also told whether to send the binary of each program with its install, which a server
         * that holds no program asks for, since it would miss every hash.
         */
        suspend fun <M> open(
            connection: ServerConnection<M>,
            services: Map<String, EnvironmentService<M, *>>,
            counter: ResourceCounter,
            options: SessionOptions
        ): ServerSession? {
            val message = connection.receive()

            val session = try {
                message.handshake(connection, services, counter, options)
            } catch (refusal: HandshakeRefusal) {
                connection.send {
                    writeBoolean(false)
                    Refusal.encode(this, refusal.refusal)
                }

                return null
            }

            val binaries = options.programs.isEmpty()

            connection.send {
                writeBoolean(true)
                writeLong(session.resources.session)
                writeBoolean(binaries)
            }

            options.events?.opened(session.resources.session)
            return session
        }

        ///////////////////////////////////////////////////////////////////////////
        // Handshake
        ///////////////////////////////////////////////////////////////////////////

        private class HandshakeRefusal(val refusal: Refusal) : Exception()

        // A fault at its place in the lists of the client, and the ancestors the client knows, by
        // namespace and identifier.
        private class Ancestry(
            val fault: RegisteredFault<*>,
            val namespace: Short,
            val index: Int,
            val known: List<Pair<Short, Short>>
        ) {

            /**
             * Like Kotlin binary compatibility, a server may insert ancestors but never remove one.
             * So the ancestors the client knows appear in the same order among those of the server.
             * False while one of them is not read yet.
             */
            fun check(faultAt: (namespace: Int, identifier: Int) -> RegisteredFault<*>?): Boolean {
                val ancestors = generateSequence(fault.parent) { it.parent }
                    .map { it.service to it.name }
                    .iterator()

                val resolved = known.map { [namespace, identifier] ->
                    faultAt(namespace.toInt(), identifier.toInt()) ?: return false
                }

                val lost = resolved.indexOfFirst { ancestor ->
                    ancestors.asSequence().none { it == ancestor.service to ancestor.name }
                }

                if (lost >= 0) {
                    val [service, ancestor] = known[lost]
                    refuse(Refusal.Ancestor(namespace, index, service, ancestor))
                }

                return true
            }
        }

        // The protocol version comes first, so an incompatible client stops before the rest.
        // Every service, function and fault the client knows must exist here, unchanged.
        private fun <M> Reader.handshake(
            connection: ServerConnection<M>,
            services: Map<String, EnvironmentService<M, *>>,
            counter: ResourceCounter,
            options: SessionOptions
        ): ServerSession {
            val version = readShort()

            // A server serves the clients of every supported version, never of newer ones.
            if (version !in Protocol.MIN_SUPPORTED..Protocol.VERSION) {
                refuse(
                    "Protocol version $version is not supported, " +
                            "this server supports ${Protocol.MIN_SUPPORTED} to ${Protocol.VERSION}"
                )
            }

            val earlier = mutableListOf<ConnectedService>()
            val waiting = mutableListOf<Ancestry>()
            val cases = mutableMapOf<KClass<*>, CaseTable>()
            val models = mutableMapOf<KClass<*>, KnownFields>()

            val connected = decodeList {
                val id = readString()
                val offered = services[id] ?: refuse("Service $id is not offered")

                val connected = resolve(
                    offered,
                    connection.metadata,
                    earlier,
                    waiting,
                    cases,
                    models
                )

                connected.also { earlier += it }
            }

            waiting.forEach { ancestry ->
                val checked = ancestry.check { namespace, identifier ->
                    connected.getOrNull(namespace)?.faults?.getOrNull(identifier)
                }

                if (!checked) {
                    refuse("An ancestor of fault ${ancestry.fault.name} is unknown")
                }
            }

            val stdlib = connected.indexOfFirst { it.service === RegisteredStdlib }
                .takeIf { it >= 0 }
                ?: refuse("The client does not declare the stdlib service")

            val tables = SessionTables(cases, models)
            return ServerSession(connection, connected, stdlib.toShort(), tables, counter, options)
        }

        // The service as the client knows it, with only the entries it lists, bound to the
        // instance the session gets from the metadata of its connection.
        private fun <M, S> Reader.resolve(
            offered: EnvironmentService<M, S>,
            metadata: M,
            earlier: List<ConnectedService>,
            waiting: MutableList<Ancestry>,
            cases: MutableMap<KClass<*>, CaseTable>,
            models: MutableMap<KClass<*>, KnownFields>
        ): ConnectedService {
            val service = offered.service
            val namespace = earlier.size.toShort()
            val functions = functions(service, namespace)
            val faults = faults(service, namespace, earlier, waiting)

            cases(service, cases)
            models(service, namespace, models)
            composites(service, namespace)

            val instance = offered.instance(metadata)

            return ConnectedService(
                service = service,
                functions = functions.map { it.bind(instance) },
                faults = faults,
                bound = service.bindings.map { it.bind(instance) }
            )
        }

        // A fault is matched by its signature, which holds its name and its model, in any order
        // like a function. Removing one needs a new service, the new major. The ancestors of a
        // fault are checked with it when the client listed them before, else once every service
        // is read.
        private fun Reader.faults(
            service: RegisteredService<*>,
            namespace: Short,
            earlier: List<ConnectedService>,
            waiting: MutableList<Ancestry>
        ): List<RegisteredFault<*>> {
            val read = mutableListOf<RegisteredFault<*>>()

            return decodeList { index ->
                val fault = service.faultsBySignature[readLong()]
                    ?: refuse(Refusal.Fault(namespace, index))

                val known = decodeList { readShort() to readShort() }
                val ancestry = Ancestry(fault, namespace, index, known)

                val checked = ancestry.check { namespace, identifier ->
                    when (namespace) {
                        in earlier.indices -> earlier[namespace].faults.getOrNull(identifier)
                        earlier.size -> read.getOrNull(identifier)
                        else -> null
                    }
                }

                if (!checked) {
                    waiting += ancestry
                }

                read += fault
                fault
            }
        }

        // A function is matched by its signature, which holds its receiver, its name and its wire
        // types, like Kotlin binary compatibility where members have no order. Entries keep the
        // client order, the order its calls refer to.
        private fun <S> Reader.functions(
            service: RegisteredService<S>,
            namespace: Short
        ): List<RegisteredFunction<S>> = decodeList { index ->
            service.functionsByKey[readLong()] ?: refuse(Refusal.Function(namespace, index))
        }

        // The cases of the enums and sealed hierarchies of the service, matched by key with those
        // that the client lists in the order of its positions, like Kotlin binary compatibility
        // where adding a case breaks no caller. A hierarchy the client does not list has no case
        // it knows. The generated code names a hierarchy by its class, so one that several
        // services cross keeps the table of a service whose client lists it.
        private fun Reader.cases(
            service: RegisteredService<*>,
            tables: MutableMap<KClass<*>, CaseTable>
        ) {
            val client = decodeList { readLong() to decodeList { readLong() } }.toMap()

            service.cases.forEach { [key, cases] ->
                val listed = client[key]

                if (listed != null || cases.type !in tables) {
                    tables[cases.type] = cases.table(listed)
                }
            }
        }

        // The fields of the models of the service, matched by key with those that the client lists
        // in its order. The client may lack fields, which the server skips or fills with their
        // defaults, like Kotlin binary compatibility where adding a property breaks no reader. It
        // may not hold a field that the server lacks, nor hold them in another order, since their
        // leaves would not line up.
        private fun Reader.models(
            service: RegisteredService<*>,
            namespace: Short,
            known: MutableMap<KClass<*>, KnownFields>
        ) {
            val client = decodeList { readLong() to (it to decodeList { readLong() }) }
                .toMap()

            service.models.forEach { [key, model] ->
                val listed = client[key]

                // A model that the client does not list is never sent to it.
                val fields = if (listed == null) {
                    BooleanArray(model.size)
                } else {
                    model.known(listed.second) ?: refuse(Refusal.Model(namespace, listed.first))
                }

                // Like a hierarchy, a model that several services cross keeps the fields of a
                // service whose client lists it.
                if (listed != null || model.type !in known) {
                    known[model.type] = KnownFields(model, fields)
                }
            }
        }

        // The composites of the service that the client lists, by the key of their type, mapper and
        // transfer, so that a client whose composite changed is refused before a program asks for
        // its text or its order.
        private fun Reader.composites(service: RegisteredService<*>, namespace: Short) {
            val _ = decodeList { index ->
                if (readLong() !in service.composites) {
                    refuse(Refusal.Composite(namespace, index))
                }
            }
        }

        private fun refuse(reason: String): Nothing = refuse(Refusal.Reason(reason))

        private fun refuse(refusal: Refusal): Nothing = throw HandshakeRefusal(refusal)
    }
}
