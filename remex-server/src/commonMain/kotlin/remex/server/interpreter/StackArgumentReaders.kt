package remex.server.interpreter

import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.server.adapter.ArgumentReader
import remex.server.adapter.CallArgumentReader
import remex.server.adapter.FunctionArgumentReader
import remex.server.adapter.FunctionResultWriter
import remex.server.adapter.ResourceArgumentReader
import remex.server.adapter.ServiceLambdaCall

/**
 * Pops values in field order: the arguments of a call from the operand stack, or the leaves of an
 * element. The position of a case comes as the client numbers it, so the session translates it.
 */
internal abstract class StackArgumentReader(protected val tables: SessionTables) : ArgumentReader {

    override fun readBoolean(): Boolean = pop().asBoolean()

    override fun readByte(): Byte = pop().asByte()

    override fun readShort(): Short = pop().asShort()

    override fun readInt(): Int = pop().asInt()

    override fun readLong(): Long = pop().asLong()

    override fun readFloat(): Float = pop().asFloat()

    override fun readDouble(): Double = pop().asDouble()

    override fun readChar(): Char = pop().asChar()

    override fun readString(): String = pop().asString()

    override fun readByteArray(): ByteArray = pop().asByteArray()

    override fun readNullableBoolean(): Boolean? = pop().orNull { asBoolean() }

    override fun readNullableByte(): Byte? = pop().orNull { asByte() }

    override fun readNullableShort(): Short? = pop().orNull { asShort() }

    override fun readNullableInt(): Int? = pop().orNull { asInt() }

    override fun readNullableLong(): Long? = pop().orNull { asLong() }

    override fun readNullableFloat(): Float? = pop().orNull { asFloat() }

    override fun readNullableDouble(): Double? = pop().orNull { asDouble() }

    override fun readNullableChar(): Char? = pop().orNull { asChar() }

    override fun readNullableString(): String? = pop().orNull { asString() }

    override fun readNullableByteArray(): ByteArray? = pop().orNull { asByteArray() }

    override fun readCase(key: Long): Int = tables.serverCase(key, readInt())

    override fun readNullableCase(key: Long): Int? =
        readNullableInt()?.let { tables.serverCase(key, it) }

    override fun knownFields(key: Long): BooleanArray = tables.knownFields(key)

    override fun missingField(key: Long, position: Int): Nothing =
        tables.missingField(key, position)

    protected abstract fun pop(): RuntimeValue
}

/**
 * Pops the arguments of a service function, whose streams live as long as the call.
 */
internal class StackFunctionArgumentReader(
    stack: ArrayDeque<RuntimeValue>,
    private val streams: CallStreams,
    private val unknownInputs: Int = 0
) : OperandArgumentReader(stack, streams.tables),
    CallArgumentReader {

    override fun knowsInput(index: Int, inputs: Int): Boolean = index < inputs - unknownInputs

    override fun <T> readFlow(element: (elements: FunctionArgumentReader) -> T): Flow<T> =
        streams.flow(pop(), element)

    override fun <T> readFlowCollector(
        element: (value: T, results: FunctionResultWriter) -> Unit
    ): FlowCollector<T> = streams.collector(pop(), element)

    override fun <T> readNullableFlow(
        element: (elements: FunctionArgumentReader) -> T
    ): Flow<T>? = pop().orNull { streams.flow(this, element) }

    override fun <T> readNullableFlowCollector(
        element: (value: T, results: FunctionResultWriter) -> Unit
    ): FlowCollector<T>? = pop().orNull { streams.collector(this, element) }

    override fun absent(): CallArgumentReader = tables.absent

    ///////////////////////////////////////////////////////////////////////////
    // Lambdas
    ///////////////////////////////////////////////////////////////////////////

    override fun <F : Function<*>> readNullableLambda(read: () -> F): F? {
        if (peek() !is RuntimeValue.Null) {
            return read()
        }

        val _ = pop()
        return null
    }

    override fun <F : Function<*>> readLambda(
        type: String,
        function: (call: ServiceLambdaCall) -> F
    ): F {
        val lambda = resolve<Lambda>(pop())
        return lambda.functions.of(type) { function(lambda) }
    }

    override fun <F : Function<*>> readCallback(
        type: String,
        function: (call: ServiceLambdaCall) -> F
    ): F {
        val callback = resolve<ClientCallback>(pop())
        return callback.functions.of(type) { function(callback) }
    }
}

/**
 * Pops the leaves of an element of a flow a service function reads.
 * A flow of the element has no leaf. The client lays it out after the others, in field order, and
 * the server opens it from the element. A nullable one is read whatever its presence, which
 * decides whether it is used.
 */
internal class ElementArgumentReader(
    leaves: List<RuntimeValue>,
    private val parent: FlowSource.Parent?,
    private val streams: CallStreams
) : LeavesArgumentReader(leaves, streams.tables),
    FunctionArgumentReader {

    private var nextStream = 0

    override fun <T> readFlow(element: (elements: FunctionArgumentReader) -> T): Flow<T> {
        val parent = parent ?: invalid("Only an element of a client flow holds flows")
        val stream = (nextStream++).toShort()

        return streams.flow(FlowSource.Client(stream, parent), element)
    }

    override fun <T> readNullableFlow(element: (elements: FunctionArgumentReader) -> T): Flow<T> =
        readFlow(element)

    override fun <T> readFlowCollector(
        element: (value: T, results: FunctionResultWriter) -> Unit
    ): FlowCollector<T> = invalid("An element of a flow holds no collector")

    override fun <T> readNullableFlowCollector(
        element: (value: T, results: FunctionResultWriter) -> Unit
    ): FlowCollector<T> = invalid("An element of a flow holds no collector")

    override fun absent(): FunctionArgumentReader = tables.absent
}

/**
 * Pops a value that may hold resources: a function input or a flow element.
 */
internal abstract class StackResourceArgumentReader(tables: SessionTables) :
    StackArgumentReader(tables),
    ResourceArgumentReader {

    override fun <T : AutoCloseable> readResource(type: KClass<T>): T = pop().resource(type)

    override fun <T : AutoCloseable> readNullableResource(type: KClass<T>): T? =
        pop().orNull { resource(type) }

    override fun <T : Any> readHandle(type: KClass<T>): T = pop().handled(type)

    override fun <T : Any> readNullableHandle(type: KClass<T>): T? = pop().orNull { handled(type) }

    override fun <T> readList(element: (elements: ResourceArgumentReader) -> T): List<T> =
        list(pop(), element)

    override fun <T> readNullableList(element: (elements: ResourceArgumentReader) -> T): List<T>? =
        pop().orNull { list(this, element) }

    override fun <T> readSet(element: (elements: ResourceArgumentReader) -> T): Set<T> =
        set(pop(), element)

    override fun <T> readNullableSet(element: (elements: ResourceArgumentReader) -> T): Set<T>? =
        pop().orNull { set(this, element) }

    override fun <K, V> readMap(
        key: (entries: ResourceArgumentReader) -> K,
        value: (entries: ResourceArgumentReader) -> V
    ): Map<K, V> = map(pop(), key, value)

    override fun <K, V> readNullableMap(
        key: (entries: ResourceArgumentReader) -> K,
        value: (entries: ResourceArgumentReader) -> V
    ): Map<K, V>? = pop().orNull { map(this, key, value) }

    override fun <T> readSealed(
        key: Long,
        first: Short,
        cases: Int,
        read: (index: Int, fields: ResourceArgumentReader) -> T
    ): T = sealed(pop(), key, first, cases, read)

    override fun <T> readNullableSealed(
        key: Long,
        first: Short,
        cases: Int,
        read: (index: Int, fields: ResourceArgumentReader) -> T
    ): T? = pop().orNull { sealed(this, key, first, cases, read) }

    // The sealed value holding it, which the client made of the leaves of its type argument.
    override fun readGeneric(): Any? = pop().orNull { resolve<SealedValue>(this) }

    override fun absent(): ResourceArgumentReader = tables.absent

    private fun <T> sealed(
        handle: RuntimeValue,
        key: Long,
        first: Short,
        count: Int,
        read: (index: Int, fields: ResourceArgumentReader) -> T
    ): T {
        val value = resolve<SealedValue>(handle)
        val index = tables.serverCase(key, value.case.toInt()) - first

        if (index !in 0..<count) {
            invalid("Case ${value.case} is not one of the sealed class")
        }

        return value.fields.read { fields -> read(index, fields) }
    }

    private fun <T> list(handle: RuntimeValue, element: (ResourceArgumentReader) -> T): List<T> =
        resolve<List<Element>>(handle).map { item -> item.read(element) }

    private fun <T> set(handle: RuntimeValue, element: (ResourceArgumentReader) -> T): Set<T> =
        resolve<Set<Element>>(handle).mapTo(LinkedHashSet()) { item -> item.read(element) }

    private fun <K, V> map(
        handle: RuntimeValue,
        key: (ResourceArgumentReader) -> K,
        value: (ResourceArgumentReader) -> V
    ): Map<K, V> {
        val entries = resolve<Map<Element, Element>>(handle).entries

        return entries.associateTo(LinkedHashMap(entries.size)) { (entryKey, entryValue) ->
            entryKey.read(key) to entryValue.read(value)
        }
    }

    private inline fun <T> Element.read(element: (ResourceArgumentReader) -> T): T =
        element(LeavesArgumentReader(leaves, tables))

    // A resource is a handle of every marker it extends, held as itself.
    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> RuntimeValue.handled(type: KClass<T>): T {
        val held = asHandle()
        val value = (held as? HeldObject)?.value ?: held.takeIf { it is AutoCloseable }
            ?: invalid("The value is not a handle")

        require(type.isInstance(value)) {
            "The handle does not hold a ${type.simpleName}"
        }

        return value as T
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T : AutoCloseable> RuntimeValue.resource(type: KClass<T>): T {
        val resource = asHandle()

        require(type.isInstance(resource)) {
            "The resource is not a ${type.simpleName}"
        }

        return resource as T
    }
}

/**
 * Pops values from the operand stack, the first one on top. The client pushes them in reverse.
 */
internal open class OperandArgumentReader(
    private val stack: ArrayDeque<RuntimeValue>,
    tables: SessionTables
) : StackResourceArgumentReader(tables) {

    override fun pop(): RuntimeValue = stack.removeLast()

    protected fun peek(): RuntimeValue = stack.last()
}

/**
 * Reads the leaves of an element in field order, without copying them.
 */
internal open class LeavesArgumentReader(
    private val leaves: List<RuntimeValue>,
    tables: SessionTables
) : StackResourceArgumentReader(tables) {

    private var next = 0

    override fun pop(): RuntimeValue = leaves[next++]
}
