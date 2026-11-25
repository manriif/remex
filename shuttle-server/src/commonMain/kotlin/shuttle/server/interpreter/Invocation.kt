package shuttle.server.interpreter

import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CompletableJob
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Deferred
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
import shuttle.internal.session.Leaf
import shuttle.internal.value.ValueType
import shuttle.server.ExpiredLambdaException
import shuttle.server.ServerLimits
import shuttle.server.adapter.FunctionArgumentReader
import shuttle.server.adapter.FunctionResultWriter
import shuttle.server.resource.ResourceKey

// One run of an installed program: its tasks, the handles they share and the exports.
// Tasks run concurrently on its dispatcher, a single thread, so they share their state without
// locks. So do the streams a service function reads or writes.
internal class Invocation(
    val program: InstalledProgram,
    val host: InvocationHost,
    val dispatcher: CoroutineDispatcher,
    val blockingDispatcher: CoroutineDispatcher,
    val limits: ServerLimits
) {

    // The instructions left before the invocation fails. Each flow element it exchanges with the
    // client gives them back, and so does each event of its lambdas. They are spent from an Int
    // slice, since Kotlin/JS emulates the arithmetic of a Long.
    private var slice = 0
    private var budget = limits.instructions

    fun spend() {
        if (--slice < 0) {
            nextSlice()
        }
    }

    private fun nextSlice() {
        if (budget <= 0) {
            throw LimitExceededException(ServerLimits::instructions.name)
        }

        val taken = minOf(budget, Int.MAX_VALUE.toLong()).toInt()
        budget -= taken
        slice = taken - 1
    }

    private fun refill() {
        slice = 0
        budget = limits.instructions
    }

    private val exports = mutableListOf<Export>()
    private var nextCollection = 0L

    // The open collections of client flows, whose current elements open nested flows.
    private val clientCollections = mutableMapOf<Long, FlowCollection.Client>()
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
        val task = Task(this, flow.entry, flow.locals.copyOf(), ArrayDeque(listOf(collector)))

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
        val layout = program.layouts.exports[index] ?: invalid("Local $index is not an export")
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
    fun close(resource: AutoCloseable) {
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
    internal val callers = mutableListOf<Task>()

    // The task of the call running alone, one that never suspends.
    internal var aloneTask: Task? = null

    // The call a lambda that is not suspend comes from: the one running alone, else the only one
    // in progress. Unknown while several tasks are in calls that suspend.
    val callingTask: Task?
        get() = aloneTask ?: callers.singleOrNull()

    // The program throwables lambdas failed with, as service functions saw them.
    private val lambdaFailures = mutableListOf<RuntimeThrowable>()

    inline fun <T> calling(task: Task, alone: Boolean, call: () -> T): T {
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
    private fun closeCreated(before: Set<ResourceKey>) {
        val created = owned.filter { it !in before }
        owned.removeAll(created.toSet())

        host.closeUnkept(created.map { it.resource })
    }

    // The throwable the service function sees, rebuilt here once. Kept while a call may rethrow
    // it.
    fun lambdaFailed(throwable: RuntimeThrowable): Throwable {
        if (callers.isNotEmpty()) {
            lambdaFailures += throwable
        }

        return throwable.throwable
    }

    // A call ended. Once none is in progress, no function rethrows a lambda failure.
    fun leftCall() {
        if (callers.isEmpty()) {
            lambdaFailures.clear()
        }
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
                result(CallbackResultReader(reply.leaves))
            }

            is CallbackReply.Failed -> throw lambdaFailed(reply.throwable)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Flows
    ///////////////////////////////////////////////////////////////////////////

    // The producer starts with the collector on its stack, called from what opens it like a Kotlin
    // flow. It ends the handoff when it ends, with its failure if it failed.
    private fun produce(source: FlowSource.Produced, opener: Task?): FlowCollection.Produced {
        source.capacity?.let(limits::checkBuffer)

        val handoff = Handoff(source.capacity)
        val collector = handle(CollectorTarget.Produced(handoff))
        val caller = opener?.frames.orEmpty()

        val task = Task(
            invocation = this,
            next = source.entry,
            locals = source.locals.copyOf(),
            stack = ArrayDeque(listOf(collector)),
            caller = caller
        )

        val producer = scope.async(task) { task.run() }

        producer.invokeOnCompletion { cause ->
            handoff.close(cause?.takeUnless { it is CancellationException })
        }

        return FlowCollection.Produced(handoff, producer)
    }

    // A producer emitting only from its own task runs inside its collection, one element at a
    // time, like a Kotlin flow inside the collection of its collector.
    private fun stepped(source: FlowSource.Produced, opener: Task?): FlowCollection.Stepped {
        val stack = ArrayDeque<RuntimeValue>()
        val caller = opener?.frames.orEmpty()
        val producer = Task(this, source.entry, source.locals.copyOf(), stack, caller)

        stack += handle(CollectorTarget.Stepped(producer))
        return FlowCollection.Stepped(producer)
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
        return FlowSource.Produced(
            invocation = this,
            entry = closure.entry,
            end = end,
            locals = locals,
            stepped = produce.stepped,
            capacity = closure.capacity
        )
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
    suspend fun open(source: FlowSource, opener: Task?): FlowCollection = when (source) {
        is Client -> {
            source.parent?.let { parent ->
                val collection = clientCollections[parent.collection]

                check(collection?.sequence == parent.element + 1) {
                    "A nested flow is read only while its element is the current one"
                }
            }

            val id = nextCollection++
            FlowCollection.Client(id, host.open(id, source)).also { clientCollections[id] = it }
        }

        is Produced -> if (source.stepped && source.capacity == null) {
            stepped(source, opener)
        } else {
            produce(source, opener)
        }
        is FlowSource.Listed -> FlowCollection.Listed(source.elements.iterator())
    }

    // The next element, or null at the end.
    // A failed client flow fails here with its fault, a failed producer rethrows its failure.
    suspend fun next(collection: FlowCollection, consumer: Task?): Element? = when (collection) {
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
        is FlowCollection.Stepped -> collection.next(consumer)
        is FlowCollection.Listed -> collection.next()
    }

    // Closing a channel before its end cancels its producer.
    suspend fun close(collection: FlowCollection, consumer: Task?) = when (collection) {
        is Client -> {
            clientCollections -= collection.id
            host.close(collection.id)
        }

        is Produced -> {
            collection.handoff.cancel()
            collection.producer.cancel()
        }

        is FlowCollection.Stepped -> collection.close(consumer)

        is FlowCollection.Listed -> Unit
    }

    suspend fun emit(target: CollectorTarget, leaves: List<RuntimeValue>) = when (target) {
        is Client -> {
            host.emit(target.collector, leaves)
            refill()
        }

        is Produced -> target.handoff.emit(Element(leaves))

        is CollectorTarget.Stepped -> {
            invalid("A flow its collection runs in place emits only from its own task")
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Handles
    ///////////////////////////////////////////////////////////////////////////

    // A collection gets a handle when the program builds it, so its size is checked here.
    fun handle(value: Any): RuntimeValue {
        when (value) {
            is Collection<*> -> limits.checkSize(value.size)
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
        is Collection<*> -> value as Elements
        is Map<*, *> -> EntryElements(value as Map<Element, Element>)
        else -> invalid("The handle is not a collection")
    }

    // What a flow handle reads. A collection or a map reads as a flow too.
    fun source(handle: RuntimeValue): FlowSource = when (val value = handle.asHandle()) {
        is FlowSource -> value
        is Collection<*>, is Map<*, *> -> FlowSource.Listed(elements(handle))
        else -> invalid("The handle is not a flow")
    }

    @Suppress("UNCHECKED_CAST")
    fun task(handle: RuntimeValue): Deferred<RuntimeValue?> =
        resolve<Deferred<*>>(handle) as Deferred<RuntimeValue?>
}
