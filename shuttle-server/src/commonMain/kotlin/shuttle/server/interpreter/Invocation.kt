package shuttle.server.interpreter

import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.cancellation.CancellationException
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
import shuttle.server.resource.ResourceKey
import shuttle.session.Leaf
import shuttle.server.resource.SessionResources
import shuttle.transport.Writer
import shuttle.value.ValueType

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

    // The resources functions returned during this run, by identity.
    private val owned = mutableSetOf<ResourceKey>()

    val resources: List<AutoCloseable>
        get() = owned.map { it.resource }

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
        exports += Export(program.locals[index.toInt()], value.value)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Resources
    ///////////////////////////////////////////////////////////////////////////

    // A resource a function returned. The run owns it until an export takes it.
    fun own(resource: AutoCloseable) {
        owned += ResourceKey(resource)
    }

    // A resource the program closed. Shuttle no longer keeps it.
    suspend fun close(resource: AutoCloseable) {
        owned -= ResourceKey(resource)
        host.forget(resource)
        resource.close()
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
        is Client -> {
            val id = nextCollection++
            host.open(id, source)
            Collection.Client(id)
        }

        is Produced -> Collection.Produced(source.channel)
        is FlowSource.Listed -> Collection.Listed(source.elements.iterator())
    }

    // The next element, or null at the end.
    // A failed client flow fails here with its fault, a failed producer rethrows its failure.
    suspend fun next(collection: Collection): Element? = when (collection) {
        is Client -> when (val reply = host.next(collection.id)) {
            is Next -> {
                val parent = FlowSource.Parent(collection.id, collection.sequence++)
                Element(reply.leaves.map { host.value(it) }, parent)
            }

            End -> null
            is Failed -> throw ProgramException(reply.throwable)
        }

        is Produced -> {
            val received = collection.channel.receiveCatching()
            received.exceptionOrNull()?.let { throw it }
            received.getOrNull()
        }

        is Collection.Listed -> collection.elements.takeIf { it.hasNext() }?.next()
    }

    // Closing a channel before its end cancels its producer.
    suspend fun close(collection: Collection) = when (collection) {
        is Client -> host.close(collection.id)
        is Produced -> collection.channel.cancel()
        is Collection.Listed -> Unit
    }

    suspend fun emit(target: CollectorTarget, leaves: List<RuntimeValue>) = when (target) {
        is Client -> host.emit(target.collector, leaves)
        is Produced -> target.channel.send(Element(leaves))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Handles
    ///////////////////////////////////////////////////////////////////////////

    fun handle(value: Any): RuntimeValue = RuntimeValue.OfHandle(value)

    inline fun <reified T> resolve(handle: RuntimeValue): T =
        handle.asHandle() as? T ?: invalid("The handle is not a ${T::class.simpleName}")

    // Every collection of a program holds elements, every map key and value elements.
    // A program may change an array, or a mutable list, set or map.

    @Suppress("UNCHECKED_CAST")
    fun list(handle: RuntimeValue): List<Element> = resolve<List<*>>(handle) as List<Element>

    @Suppress("UNCHECKED_CAST")
    fun mutableList(handle: RuntimeValue): MutableList<Element> =
        resolve<MutableList<*>>(handle) as MutableList<Element>

    @Suppress("UNCHECKED_CAST")
    fun mutableCollection(handle: RuntimeValue): MutableCollection<Element> =
        resolve<MutableCollection<*>>(handle) as MutableCollection<Element>

    @Suppress("UNCHECKED_CAST")
    fun map(handle: RuntimeValue): Map<Element, Element> =
        resolve<Map<*, *>>(handle) as Map<Element, Element>

    @Suppress("UNCHECKED_CAST")
    fun mutableMap(handle: RuntimeValue): MutableMap<Element, Element> =
        resolve<MutableMap<*, *>>(handle) as MutableMap<Element, Element>

    // The elements of a list or set, or the entries of a map.
    @Suppress("UNCHECKED_CAST")
    fun elements(handle: RuntimeValue): Elements = when (val value = handle.asHandle()) {
        is kotlin.collections.Collection<*> -> value as Elements
        is Map<*, *> -> EntryElements(value as Map<Element, Element>)
        else -> invalid("The handle is not a collection")
    }

    // What a flow handle reads. A collection or a map reads as a flow too.
    fun source(handle: RuntimeValue): FlowSource = when (val value = handle.asHandle()) {
        is FlowSource -> value
        is kotlin.collections.Collection<*>, is Map<*, *> -> FlowSource.Listed(elements(handle))
        else -> invalid("The handle is not a flow")
    }

    @Suppress("UNCHECKED_CAST")
    fun task(handle: RuntimeValue): Deferred<RuntimeValue?> =
        resolve<Deferred<*>>(handle) as Deferred<RuntimeValue?>
}

///////////////////////////////////////////////////////////////////////////
// Host
///////////////////////////////////////////////////////////////////////////

// What an invocation reaches outside its program.
internal interface InvocationHost {

    // The input of the local, which the client sent with the invocation.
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

    // The session keeps a resource an element holds, the client receives its id.
    // A failing client collector fails here with its fault.
    suspend fun emit(collector: Short, leaves: List<RuntimeValue>)

    // The value of a leaf the client sent, a resource by its id included.
    suspend fun value(leaf: Leaf?): RuntimeValue

    // A resource closed by the program, which the session may keep.
    suspend fun forget(resource: AutoCloseable)
}

// A pushed export, encoded with the type of its local.
internal class Export(private val type: ValueType<*>, private val value: Any?) {

    // A resource leaves the invocation by the id the session keeps it under.
    // An absent nullable one leaves as null.
    // A collection leaves as the typed leaves of its elements, a map of its entries.
    suspend fun kept(resources: SessionResources): Export {
        val inner = (type as? ValueType.OfNullable<*>)?.inner ?: type

        return when {
            value == null -> this
            inner == ValueType.OfServerHandle -> invalid("A handle never leaves the server")
            inner == ValueType.OfResource -> Export(type, resources.keep(value as AutoCloseable))

            inner is ValueType.Elements -> {
                @Suppress("UNCHECKED_CAST")
                Export(type, (value as Elements).leaves(resources))
            }

            inner == ValueType.OfMap -> {
                @Suppress("UNCHECKED_CAST")
                Export(type, (value as Map<Element, Element>).leaves(resources))
            }

            else -> this
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun encode(writer: Writer) {
        (type as ValueType<Any?>).encode(writer, value)
    }
}

// A leaf leaving the invocation. A resource leaves by the id the session keeps it under, a
// collection as the leaves of its elements.
@Suppress("UNCHECKED_CAST")
internal suspend fun RuntimeValue.leaf(resources: SessionResources): Leaf? = when (this) {
    is RuntimeValue.OfHandle -> when (val handle = value) {
        is HeldObject -> invalid("A handle never leaves the server")
        is AutoCloseable -> Leaf.OfResource(resources.keep(handle))
        is Set<*> -> Leaf.OfSet((handle as Elements).leaves(resources))
        is Map<*, *> -> Leaf.OfMap((handle as Map<Element, Element>).leaves(resources))

        // A list, an array, or a view like the values of a map.
        is kotlin.collections.Collection<*> -> Leaf.OfList((handle as Elements).leaves(resources))
        else -> invalid("A handle cannot leave the server")
    }

    else -> asLeafValue().leaf?.let(Leaf::OfValue)
}

private suspend fun Elements.leaves(resources: SessionResources): List<List<Leaf?>> =
    map { element -> element.leaves(resources) }

private suspend fun Map<Element, Element>.leaves(
    resources: SessionResources
): List<Pair<List<Leaf?>, List<Leaf?>>> = entries.map { (key, value) ->
    key.leaves(resources) to value.leaves(resources)
}

private suspend fun Element.leaves(resources: SessionResources): List<Leaf?> =
    leaves.map { it.leaf(resources) }

// Whether the client sends a local whole, as the leaves of its elements or entries.
internal val ValueType<*>.isCollection: Boolean
    get() = when ((this as? ValueType.OfNullable<*>)?.inner ?: this) {
        is ValueType.Elements, ValueType.OfMap -> true
        else -> false
    }

// A collection of the kind, each element given by its leaves. A program may change it.
internal fun collectionHandle(
    type: ValueType<*>,
    elements: List<List<RuntimeValue>>
): RuntimeValue = RuntimeValue.OfHandle(
    when ((type as? ValueType.OfNullable<*>)?.inner ?: type) {
        ValueType.OfSet -> elements.mapTo(LinkedHashSet(elements.size), ::Element)
        else -> elements.mapTo(ArrayList(elements.size), ::Element)
    }
)

// A map of the entries, each given by the leaves of its key and of its value.
internal fun mapHandle(
    entries: List<Pair<List<RuntimeValue>, List<RuntimeValue>>>
): RuntimeValue = RuntimeValue.OfHandle(
    entries.associateTo(LinkedHashMap(entries.size)) { (key, value) ->
        Element(key) to Element(value)
    }
)
