package shuttle.server.session

import kotlin.concurrent.Volatile
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import shuttle.Protocol
import shuttle.ShuttleBinary
import shuttle.codec.decode
import shuttle.codec.decodeList
import shuttle.codec.encode
import shuttle.codec.encodeCollection
import shuttle.server.ServerOptions
import shuttle.server.fault.ServerFault
import shuttle.server.function.ServerFunction
import shuttle.server.interpreter.AbortException
import shuttle.server.interpreter.Export
import shuttle.server.interpreter.FaultMatch
import shuttle.server.interpreter.FlowSource
import shuttle.server.interpreter.InstalledProgram
import shuttle.server.interpreter.InvalidBytecode
import shuttle.server.interpreter.Invocation
import shuttle.server.interpreter.InvocationHost
import shuttle.server.interpreter.ProgramException
import shuttle.server.interpreter.RuntimeThrowable
import shuttle.server.interpreter.RuntimeValue
import shuttle.server.interpreter.sealedHandle
import shuttle.server.interpreter.StackArgumentReader
import shuttle.server.interpreter.collectionHandle
import shuttle.server.interpreter.isWhole
import shuttle.server.interpreter.mapHandle
import shuttle.server.interpreter.leaf
import shuttle.server.interpreter.asLeafValue
import shuttle.server.interpreter.StreamReply
import shuttle.server.interpreter.invalid
import shuttle.server.interpreter.match
import shuttle.server.resource.ResourceCounter
import shuttle.server.resource.SessionResources
import shuttle.server.stdlib.BuiltinStdlibService
import shuttle.server.service.FunctionKey
import shuttle.server.service.ServerService
import shuttle.session.FlowClosure
import shuttle.session.Leaf
import shuttle.session.MessageKind
import shuttle.session.decodeClosure
import shuttle.session.StreamStatus
import shuttle.session.decodeLeaf
import shuttle.session.encodeLeaf
import shuttle.session.leaf
import shuttle.transport.Connection
import shuttle.transport.Reader
import shuttle.transport.Writer
import shuttle.value.ResourceId
import shuttle.value.ValueType

// One connection after its handshake: installs programs and runs their invocations.
internal class ServerSession private constructor(
    private val connection: Connection,
    private val services: List<ConnectedService>,
    private val stdlib: Short,
    counter: ResourceCounter,
    private val options: ServerOptions
) {

    // Where the client numbers each fault it knows, by namespace and identifier.
    private val positions = buildMap {
        services.forEachIndexed { namespace, service ->
            service.faults.forEachIndexed { identifier, fault ->
                put(fault, namespace.toShort() to identifier.toShort())
            }
        }
    }

    private val programs = mutableMapOf<Short, InstalledProgram>()
    private val invocations = mutableMapOf<Long, Job>()
    private val mutex = Mutex()

    // Set once the connection is gone, which expires the lambdas programs left behind.
    @Volatile
    private var ended = false

    // The resources exported to the client, closed when the connection ends.
    private val resources = SessionResources(counter, options.onCloseFailure)

    // The requests waiting for their reply, by invocation id and request id.
    private val requests = mutableMapOf<RequestIds, PendingRequest<*>>()

    ///////////////////////////////////////////////////////////////////////////
    // Requests
    ///////////////////////////////////////////////////////////////////////////

    private data class RequestIds(
        val invocationId: Long,
        val requestId: Int,
    )

    // Decodes the reply in the session loop, which owns the message.
    private class PendingRequest<T>(private val decode: Reader.() -> T) {

        val value = CompletableDeferred<T>()

        fun complete(message: Reader) {
            val _ = value.complete(message.decode())
        }
    }

    // Serves the client until the connection is lost or the client breaks the protocol.
    // Running invocations are cancelled then, and the resources the client held are closed.
    suspend fun run() {
        try {
            serve()
        } finally {
            ended = true
            withContext(NonCancellable) { resources.closeAll() }
        }
    }

    private suspend fun serve() = coroutineScope {
        while (true) {
            val message = connection.receive()

            when (val kind = MessageKind.decode(message)) {
                Install -> install(message)
                Invoke -> invoke(message)
                Collect -> collect(message)
                Cancel -> cancel(message)
                Release -> resources.release(message.readLong())
                Reply -> reply(message)
                else -> error("Unexpected $kind message from the client")
            }
        }
    }

    private fun install(message: Reader) {
        val identifier = message.readShort()
        val program = InstalledProgram(ShuttleBinary.decode(message))

        check(programs.put(identifier, program) == null) {
            "Program $identifier is installed twice"
        }
    }

    // The inputs come with the invocation, each decoded with the type of its local.
    // They are read once, when the client starts the invocation.
    private suspend fun CoroutineScope.invoke(message: Reader) {
        val id = message.readLong()
        val program = program(message.readShort())

        val inputs = message.decodeList {
            val index = readShort()

            val type = program.locals.getOrNull(index.toInt())
                ?: invalid("Local $index does not exist")

            index to type.decode(this)
        }.toMap()

        start(id) {
            execute(id, program, inputs) { run() }
        }
    }

    // A flow a program returned, run again from its closure. The inputs it read come with it.
    private suspend fun CoroutineScope.collect(message: Reader) {
        val id = message.readLong()
        val program = program(message.readShort())
        val closure = message.decodeClosure()

        start(id) {
            execute(id, program, closure.inputs()) {
                collect(closure)
                emptyList()
            }
        }
    }

    private suspend fun CoroutineScope.start(id: Long, block: suspend () -> Unit) {
        val job = launch(start = LAZY) { block() }

        mutex.withLock {
            check(invocations.put(id, job) == null) {
                "Invocation $id is already running"
            }
        }

        job.start()
    }

    private fun program(identifier: Short): InstalledProgram = checkNotNull(programs[identifier]) {
        "Program $identifier is not installed"
    }

    // Best effort, the invocation may have ended meanwhile.
    private suspend fun cancel(message: Reader) {
        val id = message.readLong()

        mutex.withLock { invocations[id] }
            ?.cancel()
    }

    // The request decodes its own reply. A reply for an invocation that ended is dropped.
    private suspend fun reply(message: Reader) {
        val id = message.readLong()
        val request = message.readInt()

        mutex.withLock { requests.remove(RequestIds(id, request)) }
            ?.complete(message)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Invocations
    ///////////////////////////////////////////////////////////////////////////

    // A cancelled invocation replies nothing, the client no longer listens.
    // The resources it created and did not export are closed when it ends.
    private suspend fun execute(
        id: Long,
        program: InstalledProgram,
        inputs: Map<Short, Any?>,
        execution: suspend Invocation.() -> List<Export>
    ) {
        val host = Host(id, program, inputs)
        val invocation = Invocation(program, host, options.blockingDispatcher)

        try {
            val exports = invocation.execution().toMutableList()

            // Flows last, so a resource the output returns is kept before a flow captures it.
            exports.indices.sortedBy { exports[it].isFlow }.forEach { index ->
                exports[index] = exports[index].kept(resources)
            }

            send(Executed, id) { exports.forEach { it.encode(this) } }
        } catch (cause: CancellationException) {
            currentCoroutineContext().ensureActive()
            crash(id, cause)
        } catch (failure: ProgramException) {
            send(Failed, id) { failure.throwable.encode(this, host) }
        } catch (abort: AbortException) {
            send(Aborted, id) { writeInt(abort.code) }
        } catch (invalid: InvalidBytecode) {
            crash(id, invalid, invalid.frames)
        } catch (cause: Throwable) {
            crash(id, cause)
        } finally {
            host.end()

            withContext(NonCancellable) {
                resources.closeUnkept(invocation.resources)

                mutex.withLock {
                    invocations.remove(id)
                    requests.keys.removeAll { it.invocationId == id }
                }
            }
        }
    }

    // The inputs the closure and the flows it reads pulled, decoded like those of an invocation.
    private fun FlowClosure.inputs(): Map<Short, Any?> = buildMap {
        fun add(closure: FlowClosure) {
            closure.inputs.forEach { put(it.index, it.leaf?.value) }
            closure.locals.forEach { (it.leaf as? Leaf.OfFlow)?.let { flow -> add(flow.closure) } }
        }

        add(this@inputs)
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

    private inner class Host(
        private val id: Long,
        private val program: InstalledProgram,
        private val inputs: Map<Short, Any?>
    ) : InvocationHost {

        private var nextRequest = 0

        @Volatile
        override var ended = false
            private set

        override val expired: Boolean
            get() = this@ServerSession.ended

        fun end() {
            ended = true
        }

        override suspend fun closeUnkept(resources: List<AutoCloseable>) =
            this@ServerSession.resources.closeUnkept(resources)

        // Sends the request with its id, then suspends until the client replied.
        private suspend fun <T> request(
            kind: MessageKind,
            decode: Reader.() -> T,
            body: Writer.() -> Unit
        ): T {
            // The client no longer answers an invocation that ended, like one a lambda runs in.
            check(!ended) { "The program of this lambda ended, its client is gone" }

            val request = nextRequest++
            val pending = PendingRequest(decode)

            mutex.withLock { requests[RequestIds(id, request)] = pending }

            send(kind, id) {
                writeInt(request)
                body()
            }

            return pending.value.await()
        }

        // A resource is resolved when read, so a handle closed meanwhile fails the program.
        override suspend fun import(index: Short): RuntimeValue {
            if (index !in inputs) {
                invalid("Local $index is not an input")
            }

            val value = inputs[index]

            // A resource stays on the server, the client only sends its id.
            if (value is ResourceId) {
                return RuntimeValue.OfHandle(resources.resolve(value))
            }

            val type = program.locals[index.toInt()]

            // A collection comes whole, as the typed leaves of its elements or entries, a sealed
            // value as those of its case.
            if (value != null && type.isWhole) {
                return value(type.leaf(value))
            }

            return RuntimeValue.of(type, value)
        }

        override suspend fun forget(resource: AutoCloseable) = resources.forget(resource)

        override suspend fun echo(message: String) =
            send(Echo, id) { writeString(message) }

        override fun function(namespace: Short, identifier: Short): ServerFunction =
            service(namespace).functions.getOrNull(identifier.toInt())
                ?: invalid("Function $identifier of service $namespace does not exist")

        override fun fault(namespace: Short, identifier: Short): ServerFault<*> =
            service(namespace).faults.getOrNull(identifier.toInt())
                ?: invalid("Fault $identifier of service $namespace does not exist")

        // Every fault of the server is tried, even those the client does not know.
        // A fault of the service beats every stdlib fault, as a descendant or declared first.
        // So the stdlib faults are tried only when none of the service fits.
        // The stdlib throwable fault fits any throwable.
        override fun match(throwable: Throwable, namespace: Short?): FaultMatch {
            val own = namespace?.takeIf { it != stdlib }?.let { service(it).service.faults }
            val builtins = services[stdlib.toInt()].service.faults

            return own?.match(throwable)
                ?: builtins.match(throwable)
                ?: error("No fault fits $throwable")
        }

        // An older client may not know the fault, so its nearest known ancestor is sent.
        // The model is an instance of every ancestor, and every client knows the root.
        override fun encode(writer: Writer, match: FaultMatch) {
            val fault = generateSequence(match.fault) { it.parent }
                .first { it is Concrete && it in positions }

            val (namespace, identifier) = positions.getValue(fault)

            writer.writeShort(namespace)
            writer.writeShort(identifier)
            fault.leaves(match.model).forEach { writer.encodeLeaf(it.leaf?.let(Leaf::OfValue)) }
        }

        // A root flow, or a flow field of an element of an open collection.
        override suspend fun open(collection: Long, source: FlowSource.Client) =
            send(StreamOpen, id) {
                writeLong(collection)
                writeShort(source.stream)
                writeBoolean(source.parent != null)

                source.parent?.let { parent ->
                    writeLong(parent.collection)
                    writeInt(parent.element)
                }
            }

        override suspend fun next(collection: Long): StreamReply = request(
            kind = StreamNext,
            decode = { decodeStreamReply() }
        ) {
            writeLong(collection)
        }

        override suspend fun close(collection: Long) =
            send(StreamClose, id) { writeLong(collection) }

        // Suspends until the client collector took the element.
        override suspend fun emit(collector: Short, leaves: List<RuntimeValue>) {
            val encoded = leaves.map { it.leaf(resources) }

            val failure = request(kind = CollectorEmit, decode = { decodeFailure() }) {
                writeShort(collector)
                encoded.forEach { encodeLeaf(it) }
            }

            failure?.let { throw ProgramException(it) }
        }

        override suspend fun value(leaf: Leaf?): RuntimeValue = when (leaf) {
            null -> RuntimeValue.Null
            is Leaf.OfValue -> RuntimeValue.of(leaf.builtin)
            is Leaf.OfResource -> RuntimeValue.OfHandle(resources.resolve(leaf.id))
            is Leaf.OfList -> collectionHandle(ValueType.OfList, elements(leaf.elements))
            is Leaf.OfSet -> collectionHandle(ValueType.OfSet, elements(leaf.elements))

            is Leaf.OfMap -> mapHandle(
                leaf.entries.map { (key, entryValue) -> values(key) to values(entryValue) }
            )

            is Leaf.OfFlow -> invalid("A flow comes from the client only as a captured local")
            is Leaf.OfSealed -> sealedHandle(leaf.case, values(leaf.leaves))
        }

        private suspend fun elements(elements: List<List<Leaf?>>): List<List<RuntimeValue>> =
            elements.map { values(it) }

        private suspend fun values(leaves: List<Leaf?>): List<RuntimeValue> =
            leaves.map { value(it) }

        // The status, then the typed leaves of an element or the fault of the failure.
        private fun Reader.decodeStreamReply(): StreamReply =
            when (StreamStatus.decode(this)) {
                Element -> StreamReply.Next(decodeList { decodeLeaf() })
                End -> StreamReply.End
                Failed -> StreamReply.Failed(decodeFault())
            }

        // Whether the client collector failed, then its fault.
        private fun Reader.decodeFailure(): RuntimeThrowable? =
            if (readBoolean()) decodeFault() else null

        // A concrete fault the client knows, its typed leaves, then its cause, down to the root.
        // The model is built here, like the one of a fault a program creates.
        private fun Reader.decodeFault(): RuntimeThrowable {
            val namespace = readShort()
            val identifier = readShort()

            val fault = fault(namespace, identifier) as? ServerFault.Concrete
                ?: invalid("Fault $identifier of service $namespace is abstract")

            val leaves = decodeList { decodeLeaf() }.map(::faultValue)
            val model = fault.read(StackArgumentReader(ArrayDeque(leaves.asReversed())))
            val cause = if (readBoolean()) decodeFault() else null

            return RuntimeThrowable.Fault(FaultMatch(fault, model), cause)
        }

        // Faults hold no resources nor collections.
        private fun faultValue(leaf: Leaf?): RuntimeValue = when (leaf) {
            null -> RuntimeValue.Null
            is Leaf.OfValue -> RuntimeValue.of(leaf.builtin)
            is Leaf.OfResource -> invalid("A fault cannot hold a resource")

            is Leaf.OfList, is Leaf.OfSet, is Leaf.OfMap ->
                invalid("A fault cannot hold a collection")

            is Leaf.OfFlow -> invalid("A fault cannot hold a flow")
            is Leaf.OfSealed -> invalid("A fault cannot hold a sealed value")
        }

        private fun service(namespace: Short): ConnectedService =
            services.getOrNull(namespace.toInt()) ?: invalid("Service $namespace does not exist")
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        // Answers the handshake. A refused client gets the reason and no session.
        suspend fun open(
            connection: Connection,
            services: Map<String, ServerService>,
            counter: ResourceCounter,
            options: ServerOptions
        ): ServerSession? {
            val message = connection.receive()

            val session = try {
                message.handshake(connection, services, counter, options)
            } catch (refusal: HandshakeRefusal) {
                connection.send {
                    writeBoolean(false)
                    writeString(refusal.reason)
                }

                return null
            }

            // The client stamps its resource handles with the session id.
            connection.send {
                writeBoolean(true)
                writeLong(session.resources.session)
            }

            return session
        }

        ///////////////////////////////////////////////////////////////////////////
        // Handshake
        ///////////////////////////////////////////////////////////////////////////

        private class HandshakeRefusal(val reason: String) : Exception(reason)

        // The protocol version comes first, so an incompatible client stops before the rest.
        // Every service, function and fault the client knows must exist here, unchanged.
        private fun Reader.handshake(
            connection: Connection,
            services: Map<String, ServerService>,
            counter: ResourceCounter,
            options: ServerOptions
        ): ServerSession {
            val version = readShort()

            // A server serves the clients of every supported version, never of newer ones.
            if (version !in Protocol.MIN_SUPPORTED..Protocol.VERSION) {
                refuse(
                    "Protocol version $version is not supported, " +
                            "this server supports ${Protocol.MIN_SUPPORTED} to ${Protocol.VERSION}"
                )
            }

            val services = decodeList { resolve(services) }

            val stdlib = services.indexOfFirst { it.service === BuiltinStdlibService }
                .takeIf { it >= 0 }
                ?: refuse("The client does not declare the stdlib service")

            return ServerSession(connection, services, stdlib.toShort(), counter, options)
        }

        // The service as the client knows it, with only the entries it lists.
        private fun Reader.resolve(services: Map<String, ServerService>): ConnectedService {
            val id = readString()
            val service = services[id] ?: refuse("Service $id is not offered")
            val functions = functions(service)
            val faults = faults(service)

            return ConnectedService(service, functions, faults)
        }

        // Faults only grow by appending, so the client lists a prefix of the server faults.
        // Removing or reordering one needs a new service, the new major.
        private fun Reader.faults(
            service: ServerService
        ): List<ServerFault<*>> = decodeList { index ->
            val name = readString()
            val signature = readLong()
            val fault = service.faults.getOrNull(index)
            val known = "Fault $name at $index of service ${service.id}"

            when {
                fault == null -> refuse("$known is not offered")
                fault.name != name -> refuse("$known is ${fault.name} on the server")
                fault.signature != signature -> refuse("$known has other fields on the server")
            }

            ancestors(fault)
            fault
        }

        // A function is matched by receiver, name and signature, like Kotlin binary compatibility
        // where members have no order. Entries keep the client order, the order its calls refer
        // to.
        private fun Reader.functions(service: ServerService): List<ServerFunction> = decodeList {
            val receiver = if (readBoolean()) readString() else null
            val name = readString()
            val signature = readLong()

            service.functionsByKey[FunctionKey(receiver, name, signature)]
                ?: refuse(service.unmatched(receiver, name))
        }

        // Tells a function the server lacks from one it offers with other types.
        private fun ServerService.unmatched(receiver: String?, name: String): String {
            val qualified = receiver?.let { "$it.$name" } ?: name
            val retyped = functions.any { it.receiver == receiver && it.name == name }

            return if (retyped) {
                "Function $qualified of service $id has another signature on the server, " +
                        "its parameter types, defaults or return type differ"
            } else {
                "Function $qualified of service $id is not offered"
            }
        }

        // Like Kotlin binary compatibility, a server may insert ancestors but never remove one.
        // So the ancestors the client knows appear in the same order among those of the server.
        private fun Reader.ancestors(fault: ServerFault<*>) {
            val known = decodeList { readString() to readString() }

            val ancestors = generateSequence(fault.parent) { it.parent }
                .map { it.service to it.name }
                .iterator()

            val lost = known.firstOrNull { ancestor ->
                ancestors.asSequence().none { it == ancestor }
            }

            if (lost != null) {
                val (service, name) = lost

                refuse(
                    "The ancestors of fault ${fault.name} of service ${fault.service} changed, " +
                            "$name of service $service is missing or out of order"
                )
            }
        }

        private fun refuse(reason: String): Nothing = throw HandshakeRefusal(reason)
    }
}
