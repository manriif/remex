package shuttle.server.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import shuttle.ShuttleBinary
import shuttle.bytecode.Bytecode
import shuttle.codec.Decoder
import shuttle.codec.Encoder
import shuttle.codec.decode
import shuttle.codec.decodeList
import shuttle.codec.encode
import shuttle.message.MessageKind
import shuttle.message.asDecoderScope
import shuttle.message.asEncoderScope
import shuttle.server.ServerEnvironment
import shuttle.server.function.ServerFunction
import shuttle.server.interpreter.Export
import shuttle.server.interpreter.InstalledProgram
import shuttle.server.interpreter.Interpreter
import shuttle.server.interpreter.InvocationHost
import shuttle.server.interpreter.RuntimeValue
import shuttle.server.interpreter.ServiceFailure
import shuttle.server.service.BuiltinCoreService
import shuttle.transport.Connection
import kotlin.coroutines.cancellation.CancellationException

// One connection after its handshake: installs programs and runs their invocations.
internal class ServerSession private constructor(
    private val connection: Connection,
    private val services: List<ConnectedService>,
    private val core: Short
) {

    private val programs = mutableMapOf<Short, InstalledProgram>()
    private val invocations = mutableMapOf<Int, Job>()
    private val mutex = Mutex()

    // Serves the client until the connection is lost or the client breaks the protocol.
    // Running invocations are cancelled then.
    suspend fun run() = coroutineScope {
        while (true) {
            val message = connection.receive().asDecoderScope()

            when (val kind = MessageKind.decode(message)) {
                MessageKind.Install -> install(message)
                MessageKind.Invoke -> invoke(message)
                MessageKind.Cancel -> cancel(message)
                else -> error("Unexpected $kind message from the client")
            }
        }
    }

    private fun install(message: Decoder.Scope) {
        val identifier = message.decodeShort()
        val program = InstalledProgram(ShuttleBinary.decode(message))

        check(programs.put(identifier, program) == null) {
            "Program $identifier is installed twice"
        }
    }

    // Each import comes with the index of its local, and is decoded with the local's type.
    private suspend fun CoroutineScope.invoke(message: Decoder.Scope) {
        val id = message.decodeInt()
        val identifier = message.decodeShort()

        val program = checkNotNull(programs[identifier]) {
            "Program $identifier is not installed"
        }

        val imports = message.decodeList {
            val index = decodeShort()
            val type = program.locals[index.toInt()]

            index to RuntimeValue.of(type, type.decode(this))
        }.toMap()

        val job = launch(start = CoroutineStart.LAZY) {
            execute(id, program, imports)
        }

        mutex.withLock {
            check(invocations.put(id, job) == null) {
                "Invocation $id is already running"
            }
        }

        job.start()
    }

    // Best effort, the invocation may have ended meanwhile.
    private suspend fun cancel(message: Decoder.Scope) {
        val id = message.decodeInt()
        mutex.withLock { invocations[id] }?.cancel()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Invocations
    ///////////////////////////////////////////////////////////////////////////

    // A cancelled invocation replies nothing, the client no longer listens.
    private suspend fun execute(
        id: Int,
        program: InstalledProgram,
        imports: Map<Short, RuntimeValue>
    ) {
        try {
            val exports = Interpreter(program, Host(id, imports)).run()
            send(MessageKind.Executed, id) { exports.forEach { it.encode(this) } }
        } catch (cause: CancellationException) {
            currentCoroutineContext().ensureActive()
            crash(id, cause)
        } catch (failure: ServiceFailure) {
            send(MessageKind.Failed, id) { encodeFault(failure.cause, failure.namespace) }
        } catch (cause: Throwable) {
            crash(id, cause)
        } finally {
            withContext(NonCancellable) {
                mutex.withLock { invocations.remove(id) }
            }
        }
    }

    private suspend fun crash(id: Int, cause: Throwable) =
        send(MessageKind.Crashed, id) { encodeString(cause.toString()) }

    // The first fault of the called service that fits, else of the core service.
    // The core throwable fault fits any throwable. The causes follow, down to the root cause.
    private fun Encoder.Scope.encodeFault(throwable: Throwable, namespace: Short) {
        val match = services[namespace.toInt()].fault(throwable, namespace)
            ?: services[core.toInt()].fault(throwable, core)
            ?: error("No fault fits $throwable")

        match.encode(this)

        val cause = throwable.cause
        encodeBoolean(cause != null)

        if (cause != null) {
            encodeFault(cause, namespace)
        }
    }

    // Every server message starts with its kind and its invocation id.
    private suspend fun send(kind: MessageKind, id: Int, body: Encoder.Scope.() -> Unit = {}) =
        connection.send {
            asEncoderScope().apply {
                MessageKind.encode(kind)
                encodeInt(id)
                body()
            }
        }

    private inner class Host(
        private val id: Int,
        private val imports: Map<Short, RuntimeValue>
    ) : InvocationHost {

        override fun import(index: Short): RuntimeValue =
            checkNotNull(imports[index]) { "Local $index was not imported" }

        override suspend fun echo(message: String) =
            send(MessageKind.Echo, id) { encodeString(message) }

        override fun function(namespace: Short, identifier: Short): ServerFunction {
            val service = services.getOrNull(namespace.toInt())

            return checkNotNull(service?.functions?.getOrNull(identifier.toInt())) {
                "Function $identifier of service $namespace does not exist"
            }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        // Answers the handshake. A refused client gets the reason and no session.
        suspend fun open(connection: Connection, environment: ServerEnvironment): ServerSession? {
            val message = connection.receive().asDecoderScope()

            val services = try {
                message.handshake(environment)
            } catch (refusal: HandshakeRefusal) {
                connection.send {
                    asEncoderScope().apply {
                        encodeBoolean(false)
                        encodeString(refusal.reason)
                    }
                }

                return null
            }

            connection.send { asEncoderScope().encodeBoolean(true) }

            val core = services.indexOfFirst { it.service === BuiltinCoreService }
            return ServerSession(connection, services, core.toShort())
        }

        // The bytecode version comes first, so an incompatible client stops before the rest.
        // Every service, function and fault the client knows must exist here, unchanged.
        private fun Decoder.Scope.handshake(
            environment: ServerEnvironment
        ): List<ConnectedService> {
            val version = decodeShort()

            if (version != Bytecode.Version) {
                refuse("Bytecode version $version is not supported, expected ${Bytecode.Version}")
            }

            val services = decodeList { connect(environment) }

            if (services.none { it.service === BuiltinCoreService }) {
                refuse("The client does not declare the core service")
            }

            return services
        }

        private fun Decoder.Scope.connect(environment: ServerEnvironment): ConnectedService {
            val id = decodeString()

            val service = environment.services.firstOrNull { it.id == id }
                ?: refuse("Service $id is not offered")

            val functions = decodeList {
                val name = decodeString()
                val signature = decodeLong()

                service.functions.firstOrNull { it.name == name && it.signature == signature }
                    ?: refuse("Function $name of service $id does not match the server")
            }

            val faults = decodeList {
                val name = decodeString()
                val signature = decodeLong()

                service.faults.firstOrNull { it.name == name && it.signature == signature }
                    ?: refuse("Fault $name of service $id does not match the server")
            }

            return ConnectedService(service, functions, faults)
        }

        private fun refuse(reason: String): Nothing = throw HandshakeRefusal(reason)
    }

    private class HandshakeRefusal(val reason: String) : Exception(reason)
}
