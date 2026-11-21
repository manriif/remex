package shuttle.server.interpreter

import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CompletableJob
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import shuttle.LimitExceededException
import shuttle.internal.instruction.ProduceStreamInstruction
import shuttle.internal.session.FlowClosure
import shuttle.internal.session.Layout
import shuttle.internal.session.Leaf
import shuttle.internal.value.ValueType
import shuttle.server.ExpiredLambdaException
import shuttle.server.ServerLimits
import shuttle.server.adapter.FunctionArgumentReader
import shuttle.server.adapter.FunctionResultWriter
import shuttle.server.adapter.ResourceArgumentReader
import shuttle.server.composite.CompositeOrder
import shuttle.server.fault.BoundFaults
import shuttle.server.fault.ServerFault
import shuttle.server.function.ServerFunction
import shuttle.server.resource.ResourceKey
import shuttle.server.resource.SessionResources
import shuttle.transport.Writer

// One run of an installed program: its tasks, the handles they share and the exports.
// Tasks run concurrently on a single thread, so they share their state without locks.
internal class Invocation(
    val program: InstalledProgram,
    val host: InvocationHost,
    val blockingDispatcher: CoroutineDispatcher,
    val limits: ServerLimits
) {

    // Tasks run on it, and so do the streams a service function reads or writes.
    val dispatcher = Dispatchers.Default.limitedParallelism(1)

    // The instructions left before the invocation fails. Each flow element it exchanges with the
    // client gives them back, and so does each event of its lambdas.
    private var budget = limits.instructions

    fun spend() {
        if (--budget < 0) {
            throw LimitExceededException(ServerLimits::instructions.name)
        }
    }

    private fun refill() {
        budget = limits.instructions
    }

    private val exports = mutableListOf<Export>()
    private var nextCollection = 0L

    // The open collections of client flows, whose current elements open nested flows.
    private val clientCollections = mutableMapOf<Long, Collection.Client>()
    private var nextVariable = 0

    // The variables a collected closure restored, by the id they had when it was captured.
    private val restored = mutableMapOf<Int, Task.Cell>()

    // The resources functions returned during this run, by identity.
    private val owned = mutableSetOf<ResourceKey>()

    // The callbacks of the input, by index, each passed as the same one.
    private val clientCallbacks = mutableMapOf<Short, ClientCallback>()

    val resources: List<AutoCloseable>
        get() = owned.map { it.resource }

    private lateinit var scope: CoroutineScope
    private lateinit var supervisor: CompletableJob

    // The exports, in push order.
    suspend fun run(): List<Export> {
        val task = Task(this, 0, arrayOfNulls(program.locals.size))

        val _ = execute(task) { task.run() }
        return exports
    }

    // Runs a flow the program returned, from its closure, like a collection of it.
    // Its elements go to the collector of the closure on the client.
    suspend fun collect(closure: FlowClosure) {
        val flow = produced(closure)
        val collector = handle(CollectorTarget.Client(FlowClosure.COLLECTOR))
        val task = Task(this, flow.entry, flow.locals.copyOf(), listOf(collector))

        val _ = execute(task) { task.run() }
    }

    // Runs the block on the program dispatcher. The tasks it launched are awaited after it.
    // An unsupervised failure cancels every task and fails the run.
    private suspend fun <T> execute(
        context: CoroutineContext = EmptyCoroutineContext,
        block: suspend () -> T
    ): T = withContext(dispatcher + context) {
        scope = this
        supervisor = SupervisorJob(coroutineContext.job)

        val value = block()

        supervisor.complete()
        supervisor.join()
        value
    }

    fun variable(value: RuntimeValue): Task.Cell = Task.Cell(nextVariable++, value)

    fun export(index: Short, value: RuntimeValue) {
        val layout = program.layouts.locals[index] ?: invalid("Local $index is not an export")
        exports += Export(layout, value)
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
        val deferred = scope.async(context + task) { task.run() }

        return handle(deferred)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Lambdas
    ///////////////////////////////////////////////////////////////////////////

    // The tasks whose service function calls are in progress. A lambda runs only during one of
    // them, so never once the program left its functions.
    private val callers = mutableListOf<Task>()

    // The task of the call running alone, one that never suspends.
    private var aloneTask: Task? = null

    // The call a lambda that is not suspend comes from: the one running alone, else the only one
    // in progress. Unknown while several tasks are in calls that suspend.
    val callingTask: Task?
        get() = aloneTask ?: callers.singleOrNull()

    // The program throwables lambdas failed with, as service functions saw them.
    private val lambdaFailures = mutableListOf<RuntimeThrowable>()

    suspend fun <T> calling(task: Task, alone: Boolean, call: suspend () -> T): T {
        val previous = aloneTask
        callers += task

        if (alone) {
            aloneTask = task
        }

        try {
            return call()
        } finally {
            callers -= task

            if (alone) {
                aloneTask = previous
            }
        }
    }

    fun calledLambda() {
        check(callers.isNotEmpty()) {
            "A lambda can only be called while its program calls a service function"
        }
    }

    // One event at a time, so the variables lambdas share never race.
    private val events = Mutex()

    // A lambda called once its program ended runs as an event: alone, in a scope of its own on
    // the program dispatcher. The resources functions return during it are closed after it,
    // since nothing exports them. Once the session ended, the lambda expired.
    suspend fun <T> event(run: suspend () -> T): T = events.withLock {
        if (host.expired) {
            throw ExpiredLambdaException()
        }

        refill()
        val before = owned.toSet()

        try {
            execute(block = run)
        } finally {
            closeCreated(before)
        }
    }

    // On a platform without threads nothing may wait, so an event of a lambda that never
    // suspends runs in place, alone since the thread is. Its tasks run on afterwards below the
    // session, then the resources it created and nothing kept are closed, even once the session
    // ended meanwhile.
    @Suppress("UnnecessaryOptInAnnotation")
    @OptIn(DelicateCoroutinesApi::class)
    fun <T> eventInPlace(run: () -> T): T {
        if (host.expired) {
            throw ExpiredLambdaException()
        }

        refill()
        val before = owned.toSet()
        val job = SupervisorJob(host.session)

        scope = CoroutineScope(dispatcher + job)
        supervisor = SupervisorJob(job)

        try {
            return run()
        } finally {
            scope.launch(start = ATOMIC) {
                withContext(NonCancellable) {
                    supervisor.complete()
                    supervisor.join()

                    closeCreated(before)
                    job.complete()
                }
            }
        }
    }

    // Closes the resources functions returned during an event, which nothing exports.
    private suspend fun closeCreated(before: Set<ResourceKey>) {
        val created = owned.filter { it !in before }
        owned.removeAll(created.toSet())

        withContext(NonCancellable) { host.closeUnkept(created.map { it.resource }) }
    }

    // The throwable the service function sees, rebuilt here once.
    fun lambdaFailed(throwable: RuntimeThrowable): Throwable {
        lambdaFailures += throwable
        return throwable.throwable
    }

    // The program throwable a lambda failed with, when the function rethrows its throwable.
    fun lambdaFailure(throwable: Throwable): RuntimeThrowable? =
        lambdaFailures.standingFor(throwable)

    fun clientCallback(index: Short): ClientCallback =
        clientCallbacks.getOrPut(index) { ClientCallback(this, index) }

    // Calls back a callback of the client, on the program thread. Its values leave like results,
    // and the client answers with its result, read like arguments, or with the fault it failed
    // with, which the function sees like the failure of a lambda.
    suspend fun <R> callback(
        callback: ClientCallback,
        values: (results: FunctionResultWriter) -> Unit,
        result: (arguments: FunctionArgumentReader) -> R
    ): R = withContext(dispatcher) {
        val leaves = mutableListOf<RuntimeValue>()
        values(StackFunctionResultWriter(leaves, this@Invocation))

        when (val reply = host.callback(callback.index, leaves)) {
            is CallbackReply.Result -> {
                result(CallbackResultReader(ArrayDeque(reply.leaves.asReversed())))
            }

            is CallbackReply.Failed -> throw lambdaFailed(reply.throwable)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Flows
    ///////////////////////////////////////////////////////////////////////////

    // The producer starts with the collector on its stack, called from what opens it like a Kotlin
    // flow. It ends the handoff when it ends, with its failure if it failed.
    private fun produce(source: FlowSource.Produced, opener: Task?): Collection.Produced {
        source.capacity?.let(limits::checkBuffer)

        val handoff = Handoff(source.capacity)
        val collector = handle(CollectorTarget.Produced(handoff))
        val caller = opener?.frames.orEmpty()
        val task = Task(this, source.entry, source.locals.copyOf(), listOf(collector), caller)
        val producer = scope.async(task) { task.run() }

        producer.invokeOnCompletion { cause ->
            handoff.close(cause?.takeUnless { it is CancellationException })
        }

        return Collection.Produced(handoff, producer)
    }

    // The flow of a closure, with its captured locals. A flow among them is a closure too.
    // The closures sharing a variable share it again.
    private suspend fun produced(closure: FlowClosure): FlowSource.Produced {
        val produce = program.instructions.getOrNull(closure.entry - 1)
            as? ProduceStreamInstruction
            ?: invalid("Instruction ${closure.entry} does not start a flow")

        val locals = arrayOfNulls<Any?>(program.locals.size)

        closure.locals.forEach { capture ->
            val index = capture.index.toInt()

            if (index !in locals.indices) {
                invalid("Local $index does not exist")
            }

            val id = capture.variable

            locals[index] = if (id == null) {
                restore(capture.leaf)
            } else {
                restored.getOrPut(id) { variable(restore(capture.leaf)) }
            }
        }

        val end = produce.endIndex.toInt()
        return FlowSource.Produced(this, closure.entry, end, locals, closure.capacity)
    }

    // A captured value. A flow becomes a producer again, inside a collection too.
    private suspend fun restore(leaf: Leaf?): RuntimeValue = when (leaf) {
        is Leaf.OfFlow -> handle(produced(leaf.closure))
        is Leaf.OfSealed -> sealedHandle(leaf.case, restore(leaf.leaves))
        is Leaf.OfList -> collectionHandle(ValueType.OfList, leaf.elements.map { restore(it) })
        is Leaf.OfSet -> collectionHandle(ValueType.OfSet, leaf.elements.map { restore(it) })

        is Leaf.OfMap -> mapHandle(
            leaf.entries.map { (key, value) -> restore(key) to restore(value) }
        )

        else -> host.value(leaf)
    }

    private suspend fun restore(leaves: List<Leaf?>): List<RuntimeValue> =
        leaves.map { restore(it) }

    ///////////////////////////////////////////////////////////////////////////
    // Streams
    ///////////////////////////////////////////////////////////////////////////

    // A nested flow opens from the current element of its collection only, like the client keeps
    // only that element.
    suspend fun open(source: FlowSource, opener: Task?): Collection = when (source) {
        is Client -> {
            source.parent?.let { parent ->
                val collection = clientCollections[parent.collection]

                check(collection?.sequence == parent.element + 1) {
                    "A nested flow is read only while its element is the current one"
                }
            }

            val id = nextCollection++
            Collection.Client(id, host.open(id, source)).also { clientCollections[id] = it }
        }

        is Produced -> produce(source, opener)
        is FlowSource.Listed -> Collection.Listed(source.elements.iterator())
    }

    // The next element, or null at the end.
    // A failed client flow fails here with its fault, a failed producer rethrows its failure.
    suspend fun next(collection: Collection): Element? = when (collection) {
        is Client -> when (val reply = collection.elements.next()) {
            is Next -> {
                val parent = FlowSource.Parent(collection.id, collection.sequence++)

                refill()
                Element(reply.leaves.map { host.value(it) }, parent)
            }

            End -> null
            is Failed -> throw ProgramException(reply.throwable)
        }

        is Produced -> collection.handoff.next()
        is Collection.Listed -> collection.elements.takeIf { it.hasNext() }?.next()
    }

    // Closing a channel before its end cancels its producer.
    suspend fun close(collection: Collection) = when (collection) {
        is Client -> {
            clientCollections -= collection.id
            host.close(collection.id)
        }

        is Produced -> {
            collection.handoff.cancel()
            collection.producer.cancel()
        }

        is Collection.Listed -> Unit
    }

    suspend fun emit(target: CollectorTarget, leaves: List<RuntimeValue>) = when (target) {
        is Client -> {
            host.emit(target.collector, leaves)
            refill()
        }

        is Produced -> target.handoff.emit(Element(leaves))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Handles
    ///////////////////////////////////////////////////////////////////////////

    // A collection gets a handle when the program builds it, so its size is checked here.
    fun handle(value: Any): RuntimeValue {
        when (value) {
            is kotlin.collections.Collection<*> -> limits.checkSize(value.size)
            is Map<*, *> -> limits.checkSize(value.size)
        }

        return RuntimeValue.OfHandle(value)
    }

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

    // The concrete faults the session bound to its instances of the services.
    val faults: BoundFaults

    // The text of a composite one of the services declares, read from its transfer.
    fun compositeText(key: Long): (ResourceArgumentReader) -> String

    // The order of a composite of a comparable type one of the services declares.
    fun compositeOrder(key: Long): CompositeOrder<*>

    // The most specific fault that fits, among those of the namespace and of the stdlib service.
    fun match(throwable: Throwable, namespace: Short?): FaultMatch

    // The nearest concrete fault the client knows, from the matched one up, with its leaves.
    fun encode(writer: Writer, match: FaultMatch, invocation: Invocation)

    // A flow of the client, whose elements the collection reads.
    suspend fun open(collection: Long, source: FlowSource.Client): ClientElements

    suspend fun close(collection: Long)

    // The session keeps a resource an element holds, the client receives its id.
    // A failing client collector fails here with its fault.
    suspend fun emit(collector: Short, leaves: List<RuntimeValue>)

    // The value of a leaf the client sent, a resource by its id included.
    suspend fun value(leaf: Leaf?): RuntimeValue

    // A resource closed by the program, which the session may keep.
    suspend fun forget(resource: AutoCloseable)

    // Whether the invocation ended. A lambda it passed then runs as an event, and the client no
    // longer answers its requests.
    val ended: Boolean

    // Whether the session ended, which expires the lambdas of its programs.
    val expired: Boolean

    // Sends a call of a callback of the client with its values, then waits for its reply.
    suspend fun callback(index: Short, values: List<RuntimeValue>): CallbackReply

    // The job of the session, below which an event run in place leaves its tasks. The end of the
    // session cancels and awaits them.
    val session: Job

    // Closes the resources an event created and nothing kept.
    suspend fun closeUnkept(resources: List<AutoCloseable>)
}

// A pushed export, encoded by the layout of its local.
internal class Export(val layout: Layout, private val value: RuntimeValue) {

    val isFlow: Boolean
        get() = layout is Layout.Flow

    // A resource leaves the invocation by the id the session keeps it under, a collection as the
    // leaves of its elements, a flow as its closure or the collection it reads.
    suspend fun leaf(resources: SessionResources): Leaf? = value.leaf(resources)
}

// The leaf of a value a fault holds, which is never a resource, a handle nor a flow, since a fault
// outlives the call raising it.
@Suppress("UNCHECKED_CAST")
internal fun RuntimeValue.faultLeaf(): Leaf? = when (this) {
    is RuntimeValue.OfHandle -> when (val handle = value) {
        is SealedValue -> Leaf.OfSealed(handle.case, handle.fields.faultLeaves())
        is Set<*> -> Leaf.OfSet((handle as Elements).map { it.faultLeaves() })

        is Map<*, *> -> Leaf.OfMap(
            (handle as Map<Element, Element>).entries.map { (key, value) ->
                key.faultLeaves() to value.faultLeaves()
            }
        )

        is kotlin.collections.Collection<*> -> Leaf.OfList((handle as Elements).map {
            it.faultLeaves()
        })

        else -> invalid("A fault cannot hold a resource, a handle or a flow")
    }

    else -> asLeafValue().leaf?.let(Leaf::OfValue)
}

private fun Element.faultLeaves(): List<Leaf?> = leaves.map { it.faultLeaf() }

// A leaf leaving the invocation. A resource leaves by the id the session keeps it under, a
// collection as the leaves of its elements, a flow as its closure, a sealed value as its case and
// the leaves of its fields.
internal suspend fun RuntimeValue.leaf(resources: SessionResources): Leaf? =
    if (this is RuntimeValue.OfHandle) handleLeaf(this, resources) else valueLeaf()

// The resources a handle holds are kept first, then its flows closed over, so a flow finds the
// resources it reads kept. The leaves are built after, without suspending for each of them.
private suspend fun handleLeaf(handle: RuntimeValue.OfHandle, resources: SessionResources): Leaf? {
    val held = mutableListOf<Any>()
    handle.collectHeld(held)

    val kept = HashMap<Any, Leaf>()

    held.forEach { value ->
        if (value is AutoCloseable) {
            kept[ResourceKey(value)] = Leaf.OfResource(resources.keep(value))
        }
    }

    held.forEach { value ->
        if (value is FlowSource.Produced) {
            kept[value] = Leaf.OfFlow(value.closure(resources))
        }
    }

    return handle.leafOf(kept)
}

private fun RuntimeValue.valueLeaf(): Leaf? = asLeafValue().leaf?.let(Leaf::OfValue)

// The resources and flows a value holds, in its elements too.
@Suppress("UNCHECKED_CAST")
private fun RuntimeValue.collectHeld(held: MutableList<Any>) {
    if (this !is RuntimeValue.OfHandle) {
        return
    }

    when (val handle = value) {
        is HeldObject -> invalid("A handle never leaves the server")
        is FlowSource.Produced -> held += handle
        is SealedValue -> handle.fields.collectHeld(held)
        is FlowSource.Client -> invalid("A flow of the client cannot leave the server")
        is AutoCloseable -> held += handle

        is Map<*, *> -> (handle as Map<Element, Element>).forEach { (key, value) ->
            key.collectHeld(held)
            value.collectHeld(held)
        }

        is kotlin.collections.Collection<*> -> (handle as Elements).forEach { it.collectHeld(held) }
        else -> invalid("A handle cannot leave the server")
    }
}

private fun Element.collectHeld(held: MutableList<Any>) = leaves.forEach { it.collectHeld(held) }

// The leaf of a value whose resources and flows have theirs already.
@Suppress("UNCHECKED_CAST")
private fun RuntimeValue.leafOf(kept: Map<Any, Leaf>): Leaf? = when (this) {
    is RuntimeValue.OfHandle -> when (val handle = value) {
        is FlowSource.Produced -> kept.getValue(handle)
        is SealedValue -> Leaf.OfSealed(handle.case, handle.fields.leafOf(kept))
        is AutoCloseable -> kept.getValue(ResourceKey(handle))
        is Set<*> -> Leaf.OfSet((handle as Elements).map { it.leafOf(kept) })

        is Map<*, *> -> Leaf.OfMap(
            (handle as Map<Element, Element>).entries.map { (key, value) ->
                key.leafOf(kept) to value.leafOf(kept)
            }
        )

        // A list, an array, or a view like the values of a map.
        is kotlin.collections.Collection<*> -> {
            Leaf.OfList((handle as Elements).map { it.leafOf(kept) })
        }

        else -> invalid("A handle cannot leave the server")
    }

    else -> valueLeaf()
}

private fun Element.leafOf(kept: Map<Any, Leaf>): List<Leaf?> = leaves.map { it.leafOf(kept) }

// A collection of the kind, each element given by its leaves. A program may change it.
internal fun collectionHandle(
    type: ValueType<*>,
    elements: List<List<RuntimeValue>>
): RuntimeValue = RuntimeValue.OfHandle(
    when (type.nonNullable) {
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

// A value of a sealed hierarchy, its case given by the leaves of its fields.
internal fun sealedHandle(case: Short, fields: List<RuntimeValue>): RuntimeValue =
    RuntimeValue.OfHandle(SealedValue(case, Element(fields)))

// The object a handle holds. The client types every handle, so another type is invalid bytecode.
internal inline fun <reified T> resolve(handle: RuntimeValue): T =
    handle.asHandle() as? T ?: invalid("The handle is not a ${T::class.simpleName}")
