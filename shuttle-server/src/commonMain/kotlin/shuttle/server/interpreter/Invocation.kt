package shuttle.server.interpreter

import kotlinx.coroutines.CompletableJob
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import shuttle.codec.encode
import shuttle.server.fault.ServerFault
import shuttle.server.function.ServerFunction
import shuttle.transport.Writer
import shuttle.value.ValueType
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.cancellation.CancellationException

// One run of an installed program: its tasks, the handles they share and the exports.
// Tasks run concurrently on a single thread, so they share their state without locks.
internal class Invocation(
    val program: InstalledProgram,
    val host: InvocationHost
) {

    // Tasks run on it, and so do the streams a service function reads or writes.
    val dispatcher = Dispatchers.Default.limitedParallelism(1)

    private val exports = mutableListOf<Export>()
    private var nextCollection = 0L

    private lateinit var scope: CoroutineScope
    private lateinit var supervisor: CompletableJob

    // The exports, in push order. Remaining tasks are awaited first.
    // An unsupervised failure cancels every task and fails the invocation.
    suspend fun run(): List<Export> {
        withContext(dispatcher) {
            scope = this
            supervisor = SupervisorJob(coroutineContext.job)

            val root = Task(this@Invocation, 0, arrayOfNulls(program.locals.size))
            val _ = root.run()

            supervisor.complete()
            supervisor.join()
        }

        return exports
    }

    fun export(index: Short, value: RuntimeValue) {
        exports += Export(program.locals[index.toInt()], value)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Tasks
    ///////////////////////////////////////////////////////////////////////////

    // A supervised task only affects itself. Its failure reaches only who awaits it.
    fun launch(task: Task, supervised: Boolean): RuntimeValue {
        val context = if (supervised) supervisor else EmptyCoroutineContext
        val deferred = scope.async(context) { task.run() }

        return handle(deferred)
    }

    // The producer closes the channel when it ends, with its failure if it failed.
    fun produce(task: Task, channel: Channel<Element>) {
        val deferred = scope.async { task.run() }

        deferred.invokeOnCompletion { cause ->
            val _ = channel.close(cause?.takeUnless { it is CancellationException })
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Streams
    ///////////////////////////////////////////////////////////////////////////

    suspend fun open(source: FlowSource): Collection = when (source) {
        is FlowSource.Client -> {
            val id = nextCollection++
            host.open(id, source)
            Collection.Client(id)
        }

        is FlowSource.Produced -> Collection.Produced(source.channel)
    }

    // The next element, or null at the end.
    // A failed client flow fails here, a failed producer rethrows its failure.
    suspend fun next(collection: Collection): Element? = when (collection) {
        is Collection.Client -> when (val reply = host.next(collection.id)) {
            is StreamReply.Next -> {
                val parent = FlowSource.Parent(collection.id, collection.sequence++)
                Element(reply.leaves, parent)
            }

            StreamReply.End -> null
            is StreamReply.Failed -> throw IllegalStateException(reply.message)
        }

        is Collection.Produced -> {
            val received = collection.channel.receiveCatching()
            received.exceptionOrNull()?.let { throw it }
            received.getOrNull()
        }
    }

    // Closing a channel before its end cancels its producer.
    suspend fun close(collection: Collection) = when (collection) {
        is Collection.Client -> host.close(collection.id)
        is Collection.Produced -> collection.channel.cancel()
    }

    suspend fun emit(target: CollectorTarget, leaves: List<RuntimeValue>) = when (target) {
        is CollectorTarget.Client -> host.emit(target.collector, leaves.map { it.asLeafValue() })
        is CollectorTarget.Produced -> target.channel.send(Element(leaves))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Handles
    ///////////////////////////////////////////////////////////////////////////

    fun handle(value: Any): RuntimeValue = RuntimeValue.OfHandle(value)

    inline fun <reified T> resolve(handle: RuntimeValue): T =
        handle.asHandle() as? T ?: invalid("The handle is not a ${T::class.simpleName}")

    @Suppress("UNCHECKED_CAST")
    fun task(handle: RuntimeValue): Deferred<RuntimeValue?> =
        resolve<Deferred<*>>(handle) as Deferred<RuntimeValue?>
}

///////////////////////////////////////////////////////////////////////////
// Host
///////////////////////////////////////////////////////////////////////////

// What an invocation reaches outside its program.
internal interface InvocationHost {

    // Asks the client for the value of the local, on every read.
    suspend fun import(index: Short): RuntimeValue

    suspend fun echo(message: String)

    fun function(namespace: Short, identifier: Short): ServerFunction

    fun fault(namespace: Short, identifier: Short): ServerFault<*>

    // The most specific fault that fits, among those of the namespace and of the core service.
    fun match(throwable: Throwable, namespace: Short?): FaultMatch

    // The nearest concrete fault the client knows, from the matched one up, with its leaves.
    fun encode(writer: Writer, match: FaultMatch)

    suspend fun open(collection: Long, source: FlowSource.Client)

    suspend fun next(collection: Long): StreamReply

    suspend fun close(collection: Long)

    suspend fun emit(collector: Short, leaves: List<RuntimeValue.LeafValue>)
}

// A pushed export, encoded with the type of its local.
internal class Export(private val type: ValueType<*>, private val value: RuntimeValue) {

    @Suppress("UNCHECKED_CAST")
    fun encode(writer: Writer) {
        (type as ValueType<Any?>).encode(writer, value.value)
    }
}
