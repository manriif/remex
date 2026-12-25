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
package remex.server.interpreter

import kotlinx.coroutines.CompletableJob
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import remex.LimitExceededException
import remex.adapter.LeafReader
import remex.adapter.LeafWriter
import remex.internal.instruction.ProduceStreamInstruction
import remex.internal.instruction.Widening
import remex.internal.session.FlowClosure
import remex.internal.session.Leaf
import remex.server.ExpiredLambdaException
import remex.server.ServerLimits
import remex.server.resource.ResourceKey
import kotlin.concurrent.Volatile
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.cancellation.CancellationException

/**
 * One run of an installed program: its tasks, the handles they share and the exports.
 * Tasks run concurrently on its dispatcher, a single thread, so they share their state without
 * locks. So do the streams a service function reads or writes.
 */
internal class Invocation(
    val program: InstalledProgram,
    val host: InvocationHost,
    dispatcher: CoroutineDispatcher,
    val blockingDispatcher: CoroutineDispatcher,
    val limits: ServerLimits
) {

    private val programDispatcher = dispatcher

    // The dispatcher of the events, from the first one. The thread of a blocking function that
    // an event calls reads it too.
    @Volatile
    private var eventDispatcher: CoroutineDispatcher? = null

    /**
     * The dispatcher of the program, a single thread at a time. Once the program ended and a
     * lambda it left runs, it is the one of its events.
     */
    val dispatcher: CoroutineDispatcher
        get() = eventDispatcher ?: programDispatcher

    // The instructions left before the invocation fails. Each flow element it exchanges with the
    // client gives them back, and so does each event of its lambdas. They are spent from an Int
    // slice, since Kotlin/JS emulates the arithmetic of a Long.
    private var slice = 0
    private var budget = limits.instructions

    private val exports = mutableListOf<Export>()
    private var nextCollection = 0L
    private var nextVariable = 0

    // The variables a collected closure restored, by the id they had when it was captured.
    private val restored = mutableMapOf<Int, Task.Cell>()

    // The resources functions returned during this run, by identity.
    private val owned = mutableSetOf<ResourceKey>()

    // The callbacks of the input, by index, each passed as the same one.
    private val clientCallbacks = mutableMapOf<Short, ClientCallback>()

    val resources: List<Any>
        get() = owned.map { it.resource }

    private lateinit var scope: CoroutineScope

    // The job of the supervised tasks of the run, made when the first one is launched, since
    // most programs launch none.
    private var supervisor: CompletableJob? = null

    /**
     * Whether the instructions are limited, so a long step spends them as it goes.
     */
    val limited: Boolean = limits.instructions != Long.MAX_VALUE

    /**
     * Whether the memory is limited, so the invocation measures what it holds.
     */
    val measured: Boolean = limits.memory != Long.MAX_VALUE

    /**
     * Whether new values count, which a server without limits skips.
     */
    val counted: Boolean = limited || measured

    fun spend() {
        if (--slice < 0) {
            nextSlice()
        }
    }

    /**
     * Spends the instructions of a step through [count] elements, one each.
     */
    fun spend(count: Int) {
        slice -= count

        while (slice < 0) {
            nextSlice()
        }
    }

    private fun nextSlice() {
        if (budget <= 0) {
            throw LimitExceededException(ServerLimits::instructions.name)
        }

        val taken = minOf(budget, Int.MAX_VALUE.toLong()).toInt()
        budget -= taken
        slice += taken
    }

    private fun refill() {
        slice = 0
        budget = limits.instructions
    }

    /**
     * The exports, in push order. A direct call starts at its call, whose function reads the
     * message that the host kept, see [InstalledProgram.directCall].
     */
    suspend fun run(direct: Boolean = false): List<Export> {
        val start = if (direct) program.directCall else 0
        val task = Task(this, start, arrayOfNulls(program.locals.size), direct = direct)
        val _ = execute(task) { running(task) { task.run() } }

        return exports
    }

    /**
     * Runs a flow the program returned, from its closure, like a collection of it.
     * Its elements go to the collector of the closure on the client.
     */
    suspend fun collect(closure: FlowClosure) {
        val flow = produced(closure)
        val collector = handle(CollectorTarget.Client(FlowClosure.COLLECTOR, closure.widening))
        val task = Task(this, flow.entry, flow.locals, ArrayDeque(listOf(collector)))

        // Counted on the program thread, like every value of the invocation.
        val _ = execute(task) {
            allocate { TASK_BYTES + frameBytes(flow.locals.size) }
            running(task) { task.run() }
        }
    }

    // Runs the block on the program dispatcher. The tasks it launched are awaited after it.
    // An unsupervised failure cancels every task and fails the run.
    private suspend fun <T> execute(
        context: CoroutineContext = EmptyCoroutineContext,
        block: suspend () -> T
    ): T = withContext(dispatcher + context) {
        scope = this
        supervisor = null

        val value = block()

        supervisor?.let { supervised ->
            supervised.complete()
            supervised.join()
        }

        value
    }

    fun variable(value: RuntimeValue): Task.Cell = Task.Cell(nextVariable++, value)

    fun export(index: Short, value: RuntimeValue) {
        val layout = program.exportLayout(index) ?: invalid("Local $index is not an export")

        allocate { OBJECT_BYTES }
        exports += Export(layout, value)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Memory
    ///////////////////////////////////////////////////////////////////////////

    // The newest task running, linked to the older ones, whose frames and stacks hold the values
    // of the program.
    private var newest: Task? = null

    // The bytes left to count before the invocation measures what it holds. An Int, like the
    // instruction slice.
    private var room = room(held = 0)

    /**
     * Runs a task, whose values count meanwhile.
     */
    inline fun <T> running(task: Task, run: () -> T): T {
        if (!measured) {
            return run()
        }

        started(task)

        try {
            return run()
        } finally {
            ended(task)
        }
    }

    /**
     * Links a task that starts running.
     */
    fun started(task: Task) {
        task.older = newest
        newest?.newer = task
        newest = task
    }

    /**
     * Unlinks a task that ended.
     */
    fun ended(task: Task) {
        task.older?.newer = task.newer
        task.newer?.older = task.older

        if (newest === task) {
            newest = task.older
        }

        task.older = null
        task.newer = null
    }

    /**
     * Counts the bytes of a new value, as an estimate, which a server without limits never
     * computes. Building the value also spends an instruction per 64 bytes, since its time grows
     * with its size. Once the count passes the room left, the invocation measures what it still
     * holds, which fails past the budget.
     */
    inline fun allocate(bytes: () -> Int) {
        if (counted) {
            count(bytes())
        }
    }

    /**
     * Counts the bytes of a new value, for [allocate].
     */
    fun count(bytes: Int) {
        if (bytes >= 64) {
            spend(bytes ushr 6)
        }

        room -= bytes

        if (room < 0) {
            measure()
        }
    }

    // Without a budget, nothing is measured. A measure spends an instruction per 16 values it
    // visits, so measuring often costs like running.
    private fun measure() {
        if (!measured) {
            room = Int.MAX_VALUE
            return
        }

        val measure = MemoryMeasure(limits.memory)
        val held = measure.measure(newest, exports)

        room = room(held)
        spend(measure.visits ushr 4)
    }

    // A quarter of the budget at least, so an invocation near it does not measure at each value.
    private fun room(held: Long): Int {
        val room = maxOf(limits.memory - held, limits.memory / 4)
        return minOf(room, Int.MAX_VALUE.toLong()).toInt()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Resources
    ///////////////////////////////////////////////////////////////////////////

    /**
     * A resource a function returned. The run owns it until an export takes it.
     */
    fun own(resource: Any) {
        owned += ResourceKey(resource)
    }

    /**
     * A resource the program closes. The run no longer owns it. The failure of its close goes to
     * the program.
     */
    suspend fun close(resource: Any) {
        owned -= ResourceKey(resource)
        host.close(resource)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Tasks
    ///////////////////////////////////////////////////////////////////////////

    /**
     * A supervised task only affects itself. Its failure reaches only who awaits it.
     */
    fun launch(task: Task, supervised: Boolean): RuntimeValue {
        val context = if (supervised) supervisor() else EmptyCoroutineContext
        val deferred = scope.async(context + task) { running(task) { task.run() } }

        return handle(deferred)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Lambdas
    ///////////////////////////////////////////////////////////////////////////

    /**
     * The tasks whose service function calls are in progress. A lambda runs only during one of
     * them, so never once the program left its functions.
     */
    internal val callers = mutableListOf<Task>()

    /**
     * The task of the call running alone, one that never suspends.
     */
    internal var aloneTask: Task? = null

    /**
     * The call a lambda that is not suspend comes from: the one running alone, else the only one
     * in progress. Unknown while several tasks are in calls that suspend.
     */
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

    /**
     * A lambda called once its program ended runs as an event: alone, in a scope of its own on
     * the program dispatcher. The resources functions return during it are closed after it,
     * since nothing exports them. Once the session ended, the lambda expired.
     */
    suspend fun <T> event(run: suspend () -> T): T = events.withLock {
        if (host.expired) {
            throw ExpiredLambdaException()
        }

        eventDispatcher = eventDispatcher ?: EventDispatcher(this, programDispatcher)
        refill()
        val before = owned.toSet()

        try {
            execute(block = run)
        } finally {
            closeCreated(before)
        }
    }

    private fun supervisor(): CompletableJob =
        supervisor ?: SupervisorJob(scope.coroutineContext.job).also { supervisor = it }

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

        eventDispatcher = eventDispatcher ?: EventDispatcher(this, programDispatcher)
        refill()
        val before = owned.toSet()
        val job = SupervisorJob(host.session)

        scope = CoroutineScope(dispatcher + job)
        supervisor = null

        try {
            return run()
        } finally {
            val supervised = supervisor

            scope.launch(start = ATOMIC) {
                withContext(NonCancellable) {
                    supervised?.complete()
                    supervised?.join()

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

        host.closeUnkept(created.map { it.resource })
    }

    /**
     * The throwable the service function sees, rebuilt here once. Kept while a call may rethrow
     * it.
     */
    fun lambdaFailed(throwable: RuntimeThrowable): Throwable {
        if (callers.isNotEmpty()) {
            lambdaFailures += throwable
        }

        return throwable.throwable
    }

    /**
     * A call ended. Once none is in progress, no function rethrows a lambda failure.
     */
    fun leftCall() {
        if (callers.isEmpty()) {
            lambdaFailures.clear()
        }
    }

    /**
     * The program throwable a lambda failed with, when the function rethrows its throwable.
     */
    fun lambdaFailure(throwable: Throwable): RuntimeThrowable? =
        lambdaFailures.standingFor(throwable)

    fun clientCallback(index: Short): ClientCallback =
        clientCallbacks.getOrPut(index) { ClientCallback(this, index) }

    /**
     * Calls back a callback of the client, on the program thread. Its values leave like results,
     * and the client answers with its result, read like arguments, or with the fault it failed
     * with, which the function sees like the failure of a lambda.
     */
    suspend fun <R> callback(
        callback: ClientCallback,
        values: (results: LeafWriter) -> Unit,
        result: (arguments: LeafReader) -> R
    ): R = withContext(dispatcher) {
        val leaves = mutableListOf<RuntimeValue>()
        values(StackLeafWriter(leaves, this@Invocation))

        when (val reply = host.callback(callback.index, leaves)) {
            is CallbackReply.Result -> {
                reply.resources?.check()
                result(LeavesReader(reply.leaves, host.tables))
            }

            is CallbackReply.Failed -> throw lambdaFailed(reply.throwable)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Flows
    ///////////////////////////////////////////////////////////////////////////

    // The producer starts with the collector on its stack, called from what opens it like a Kotlin
    // flow. It ends the handoff when it ends, with its failure if it failed.
    private fun produce(source: FlowSource.Produced, opener: Task): FlowCollection.Produced {
        source.capacity?.let(limits::checkBuffer)

        val handoff = Handoff(source.capacity)
        val collector = handle(CollectorTarget.Produced(handoff))

        allocate { TASK_BYTES + frameBytes(source.locals.size) }

        val task = Task(
            invocation = this,
            next = source.entry,
            locals = source.locals.copyOf(),
            stack = ArrayDeque(listOf(collector)),
            caller = opener.frames
        )

        val producer = scope.async(task) { running(task) { task.run() } }

        producer.invokeOnCompletion { cause ->
            handoff.close(cause?.takeUnless { it is CancellationException })
        }

        return FlowCollection.Produced(handoff, producer)
    }

    // A producer emitting only from its own task runs inside its collection, one element at a
    // time, like a Kotlin flow inside the collection of its collector.
    private fun stepped(source: FlowSource.Produced, opener: Task): FlowCollection.Stepped {
        allocate { TASK_BYTES + frameBytes(source.locals.size) }

        val stack = ArrayDeque<RuntimeValue>()
        val producer = Task(this, source.entry, source.locals.copyOf(), stack, opener.frames)

        stack += handle(CollectorTarget.Stepped(producer))
        return FlowCollection.Stepped(producer)
    }

    // The flow of a closure, with its captured locals. A flow among them is a closure too.
    // The closures sharing a variable share it again.
    private fun produced(closure: FlowClosure): FlowSource.Produced {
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
    private fun restore(leaf: Leaf?): RuntimeValue = when (leaf) {
        is OfFlow -> {
            val flow = produced(leaf.closure)
            handle(leaf.closure.widening?.let { FlowSource.Widened(flow, it) } ?: flow)
        }

        is OfSealed -> sealedHandle(leaf.case, restore(leaf.leaves))
        is OfList -> collectionHandle(OfList, leaf.elements.map { restore(it) })
        is OfSet -> collectionHandle(OfSet, leaf.elements.map { restore(it) })

        is OfMap ->
            mapHandle(leaf.entries.map { [key, value] -> restore(key) to restore(value) })

        else -> host.value(leaf)
    }

    private fun restore(leaves: List<Leaf?>): List<RuntimeValue> =
        leaves.map { restore(it) }

    ///////////////////////////////////////////////////////////////////////////
    // Streams
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Opens a collection of the flow. A function that reads a flow of the client reads its
     * elements [straight] from what came.
     */
    suspend fun open(
        source: FlowSource,
        opener: Task,
        straight: Boolean = false
    ): FlowCollection = when (source) {
        is Client -> {
            val id = nextCollection++
            FlowCollection.Client(id, host.open(id, source, straight))
        }

        is Produced -> if (source.stepped && source.capacity == null) {
            stepped(source, opener)
        } else {
            produce(source, opener)
        }

        is Listed -> FlowCollection.Listed(source.elements.iterator())
        is Widened -> FlowCollection.Widened(open(source.source, opener), source.steps)
    }

    /**
     * The next element, or null at the end.
     * A failed client flow fails here with its fault, a failed producer rethrows its failure.
     */
    suspend fun next(collection: FlowCollection, consumer: Task): Element? = when (collection) {
        is Client -> when (val reply = collection.elements.next()) {
            is Next -> {
                val parent = FlowSource.Parent(collection.id, collection.elements.taken - 1)

                refill()
                allocate { reply.bytes }
                reply.resources?.check()
                Element(reply.leaves, parent)
            }

            End -> null
            is Failed -> throw ProgramException(reply.throwable)
            Exceeded -> throw LimitExceededException(ServerLimits::memory.name)
            is Kept -> error("Only a function reads elements kept as they came")
        }

        is Produced -> collection.handoff.next()
        is Stepped -> collection.next(consumer)
        is Listed -> collection.next()

        is Widened -> {
            next(collection.source, consumer)?.let { widened(it, collection.steps) }
        }
    }

    /**
     * The next elements of a flow of the client that a function reads straight from what came,
     * or null at the end. Each exchange refills the instructions, like an element.
     */
    suspend fun kept(collection: FlowCollection.Client): StreamReply.Kept? =
        collection.kept().also { refill() }

    /**
     * Closing a channel before its end cancels its producer.
     */
    suspend fun close(collection: FlowCollection, consumer: Task): Unit = when (collection) {
        is Client -> host.close(collection.id)

        is Produced -> {
            collection.handoff.cancel()
            collection.producer.cancel()
        }

        is Stepped -> collection.close(consumer)
        is Listed -> Unit
        is Widened -> close(collection.source, consumer)
    }

    /**
     * Emits the element at once when its target is a collector of the client that has room for
     * it, which suspends nothing. False when the emit has to wait or to go another way, through
     * [emit].
     */
    fun tryEmit(target: CollectorTarget, leaves: List<RuntimeValue>): Boolean {
        val emitted = target is Client && target.widening == null &&
                host.tryEmit(target.collector, leaves)

        if (emitted) {
            refill()
        }

        return emitted
    }

    suspend fun emit(target: CollectorTarget, leaves: List<RuntimeValue>) = when (target) {
        is Client -> {
            val widening = target.widening
            val emitted = widening?.let { widened(Element(leaves), it).leaves } ?: leaves

            host.emit(target.collector, emitted)
            refill()
        }

        is Produced -> {
            allocate { elementBytes(leaves.size) }
            target.handoff.emit(Element(leaves))
        }

        is Stepped -> invalid("A flow its collection runs in place emits only from its own task")
    }

    ///////////////////////////////////////////////////////////////////////////
    // Widening
    ///////////////////////////////////////////////////////////////////////////

    /**
     * A new collection or map of the same kind, each element rebuilt by the widening, or a flow
     * that rebuilds each element as it comes. Null, which a nullable collection in an element may
     * be, stays null.
     */
    fun widened(value: RuntimeValue, widening: Widening): RuntimeValue {
        if (value === RuntimeValue.Null) {
            return value
        }

        val source = (value as? RuntimeValue.OfHandle)?.value as? FlowSource

        return when (widening) {
            is Widening.Elements if source != null -> {
                handle(FlowSource.Widened(source, widening.element))
            }

            is Widening.Elements -> {
                val elements = elements(value)
                val steps = widening.element

                spend(elements.size)
                allocate { bytes(elements.size, elementBytes(steps.size)) }

                val widened = elements.map { widened(it, steps) }
                handle(if (elements is Set<*>) LinkedHashSet(widened) else widened)
            }

            is Widening.Entries -> {
                val entries = map(value)
                val fields = widening.key.size + widening.value.size

                spend(entries.size)
                allocate { bytes(entries.size, 2 * ELEMENT_BYTES + fields * LEAF_BYTES) }

                val widened = LinkedHashMap<Element, Element>(entries.size)

                entries.forEach { [key, entry] ->
                    widened[widened(key, widening.key)] = widened(entry, widening.value)
                }

                handle(widened)
            }

            else -> invalid("Only a collection, a map or a flow widens its elements")
        }
    }

    /**
     * The element with its leaves rebuilt by the steps, in order.
     */
    fun widened(element: Element, steps: List<Widening>): Element {
        val leaves = element.leaves
        val widened = ArrayList<RuntimeValue>(steps.size)
        var next = 0

        steps.forEach { step ->
            widened += when (step) {
                Keep -> leaves[next++]
                Present -> RuntimeValue.OfBoolean(true)
                is Widening.Elements, is Widening.Entries -> widened(leaves[next++], step)
            }
        }

        if (next != leaves.size) {
            invalid("A widening reads $next leaves of an element of ${leaves.size}")
        }

        return Element(widened, element.parent)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Handles
    ///////////////////////////////////////////////////////////////////////////

    // A collection gets a handle when the program builds it, so its size is checked and its slots
    // counted here. Its elements count where they are made, since a copy shares them.
    fun handle(value: Any): RuntimeValue {
        when (value) {
            is List<*> -> created(value.size, SLOT_BYTES)
            is Collection<*> -> created(value.size, ENTRY_BYTES)
            is Map<*, *> -> created(value.size, ENTRY_BYTES)
        }

        return RuntimeValue.OfHandle(value)
    }

    /**
     * A view of a collection that the program holds, like the keys of a map, which costs nothing
     * more.
     */
    fun view(value: Any): RuntimeValue = RuntimeValue.OfHandle(value)

    private fun created(size: Int, each: Int) {
        limits.checkSize(size)
        allocate { bytes(size, each, OBJECT_BYTES) }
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

    /**
     * The elements of a list or set, or the entries of a map.
     */
    @Suppress("UNCHECKED_CAST")
    fun elements(handle: RuntimeValue): Elements = when (val value = handle.asHandle()) {
        is Collection<*> -> value as Elements
        is Map<*, *> -> EntryElements(value as Map<Element, Element>)
        else -> invalid("The handle is not a collection")
    }

    /**
     * What a flow handle reads. A collection or a map reads as a flow too.
     */
    fun source(handle: RuntimeValue): FlowSource = when (val value = handle.asHandle()) {
        is FlowSource -> value
        is Collection<*>, is Map<*, *> -> FlowSource.Listed(elements(handle))
        else -> invalid("The handle is not a flow")
    }

    @Suppress("UNCHECKED_CAST")
    fun task(handle: RuntimeValue): Deferred<RuntimeValue?> =
        resolve<Deferred<*>>(handle) as Deferred<RuntimeValue?>
}
