package shuttle.server.interpreter

import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.server.adapter.ArgumentReader
import shuttle.server.adapter.FunctionArgumentReader
import shuttle.server.adapter.FunctionResultWriter
import shuttle.server.adapter.ResourceArgumentReader
import shuttle.server.adapter.ResultWriter

// Pops the arguments of a call. The client pushes them in reverse, so the first one is on top.
internal open class StackArgumentReader(private val stack: ArrayDeque<RuntimeValue>) :
    ArgumentReader {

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

    protected fun pop(): RuntimeValue = stack.removeLast()
}

// Pops the arguments of a service function, whose streams live as long as the call.
internal class StackFunctionArgumentReader(
    stack: ArrayDeque<RuntimeValue>,
    private val streams: CallStreams
) : StackResourceArgumentReader(stack),
    FunctionArgumentReader {

    override fun <T> readFlow(element: (elements: ResourceArgumentReader) -> T): Flow<T> =
        streams.flow(pop(), element)

    override fun <T> readFlowCollector(
        element: (value: T, results: FunctionResultWriter) -> Unit
    ): FlowCollector<T> = streams.collector(pop(), element)

    override fun <T> readNullableFlow(
        element: (elements: ResourceArgumentReader) -> T
    ): Flow<T>? = pop().orNull { streams.flow(this, element) }

    override fun <T> readNullableFlowCollector(
        element: (value: T, results: FunctionResultWriter) -> Unit
    ): FlowCollector<T>? = pop().orNull { streams.collector(this, element) }
}

// Pops a value that may hold resources: a function input or a flow element.
internal open class StackResourceArgumentReader(stack: ArrayDeque<RuntimeValue>) :
    StackArgumentReader(stack),
    ResourceArgumentReader {

    override fun <T : AutoCloseable> readResource(type: KClass<T>): T = pop().resource(type)

    override fun <T : AutoCloseable> readNullableResource(type: KClass<T>): T? =
        pop().orNull { resource(type) }

    override fun <T> readList(element: (elements: ResourceArgumentReader) -> T): List<T> =
        list(pop(), element)

    override fun <T> readNullableList(element: (elements: ResourceArgumentReader) -> T): List<T>? =
        pop().orNull { list(this, element) }

    override fun <T> readSet(element: (elements: ResourceArgumentReader) -> T): Set<T> =
        list(pop(), element).toSet()

    override fun <T> readNullableSet(element: (elements: ResourceArgumentReader) -> T): Set<T>? =
        pop().orNull { list(this, element).toSet() }

    // The key, then the value, read in order from the leaves of the entry.
    override fun <K, V> readMap(
        key: (entries: ResourceArgumentReader) -> K,
        value: (entries: ResourceArgumentReader) -> V
    ): Map<K, V> = list(pop()) { entry -> key(entry) to value(entry) }.toMap()

    private fun <T> list(handle: RuntimeValue, element: (ResourceArgumentReader) -> T): List<T> =
        list(handle).map { item ->
            element(StackResourceArgumentReader(ArrayDeque(item.leaves.asReversed())))
        }

    @Suppress("UNCHECKED_CAST")
    private fun list(handle: RuntimeValue): List<Element> = handle.asHandle() as List<Element>

    @Suppress("UNCHECKED_CAST")
    private fun <T : AutoCloseable> RuntimeValue.resource(type: KClass<T>): T {
        val resource = asHandle()

        require(type.isInstance(resource)) {
            "The resource is not a ${type.simpleName}"
        }

        return resource as T
    }
}

// Pushes the results of a call in order. The client stores them in reverse.
// Writes leaves only, so what it writes may leave the server.
internal class StackResultWriter(private val stack: MutableList<in RuntimeValue.LeafValue>) :
    ResultWriter {

    override fun writeBoolean(value: Boolean) = push(RuntimeValue.OfBoolean(value))

    override fun writeByte(value: Byte) = push(RuntimeValue.OfByte(value))

    override fun writeShort(value: Short) = push(RuntimeValue.OfShort(value))

    override fun writeInt(value: Int) = push(RuntimeValue.OfInt(value))

    override fun writeLong(value: Long) = push(RuntimeValue.OfLong(value))

    override fun writeFloat(value: Float) = push(RuntimeValue.OfFloat(value))

    override fun writeDouble(value: Double) = push(RuntimeValue.OfDouble(value))

    override fun writeChar(value: Char) = push(RuntimeValue.OfChar(value))

    override fun writeString(value: String) = push(RuntimeValue.OfString(value))

    override fun writeByteArray(value: ByteArray) = push(RuntimeValue.OfByteArray(value))

    override fun writeNullableBoolean(value: Boolean?) = push(value, RuntimeValue::OfBoolean)

    override fun writeNullableByte(value: Byte?) = push(value, RuntimeValue::OfByte)

    override fun writeNullableShort(value: Short?) = push(value, RuntimeValue::OfShort)

    override fun writeNullableInt(value: Int?) = push(value, RuntimeValue::OfInt)

    override fun writeNullableLong(value: Long?) = push(value, RuntimeValue::OfLong)

    override fun writeNullableFloat(value: Float?) = push(value, RuntimeValue::OfFloat)

    override fun writeNullableDouble(value: Double?) = push(value, RuntimeValue::OfDouble)

    override fun writeNullableChar(value: Char?) = push(value, RuntimeValue::OfChar)

    override fun writeNullableString(value: String?) = push(value, RuntimeValue::OfString)

    override fun writeNullableByteArray(value: ByteArray?) = push(value, RuntimeValue::OfByteArray)

    private fun push(value: RuntimeValue.LeafValue) {
        stack += value
    }

    private fun <T : Any> push(value: T?, wrap: (T) -> RuntimeValue.LeafValue) =
        push(value?.let(wrap) ?: RuntimeValue.Null)
}

// Pushes the results of a service function. The invocation owns a resource it returns.
internal class StackFunctionResultWriter(
    private val stack: MutableList<RuntimeValue>,
    private val invocation: Invocation
) : FunctionResultWriter,
    ResultWriter by StackResultWriter(stack) {

    override fun writeResource(value: AutoCloseable) {
        invocation.own(value)
        stack += RuntimeValue.OfHandle(value)
    }

    override fun writeNullableResource(value: AutoCloseable?) {
        if (value == null) {
            stack += RuntimeValue.Null
        } else {
            writeResource(value)
        }
    }

    override fun <T> writeList(
        value: List<T>,
        element: (value: T, results: FunctionResultWriter) -> Unit
    ) {
        stack += RuntimeValue.OfHandle(ReturnedElements(value) { leaves(it, element) })
    }

    override fun <K, V> writeMap(
        map: Map<K, V>,
        key: (key: K, results: FunctionResultWriter) -> Unit,
        value: (value: V, results: FunctionResultWriter) -> Unit
    ) = writeList(map.entries.toList()) { entry, results ->
        key(entry.key, results)
        value(entry.value, results)
    }

    override fun <T> writeSet(
        value: Set<T>,
        element: (value: T, results: FunctionResultWriter) -> Unit
    ) = writeList(value.toList(), element)

    override fun <T> writeNullableSet(
        value: Set<T>?,
        element: (value: T, results: FunctionResultWriter) -> Unit
    ) = writeNullableList(value?.toList(), element)

    override fun <T> writeArray(
        value: Array<T>,
        element: (value: T, results: FunctionResultWriter) -> Unit
    ) {
        val elements = value.mapTo(ArrayList(value.size)) { item ->
            Element({ leaves(item, element) })
        }

        stack += RuntimeValue.OfHandle(elements)
    }

    override fun <T> writeNullableArray(
        value: Array<T>?,
        element: (value: T, results: FunctionResultWriter) -> Unit
    ) {
        if (value == null) {
            stack += RuntimeValue.Null
        } else {
            writeArray(value, element)
        }
    }

    // The leaves an element writes, which the invocation owns.
    private fun <T> leaves(
        item: T,
        element: (value: T, results: FunctionResultWriter) -> Unit
    ): List<RuntimeValue> {
        val leaves = mutableListOf<RuntimeValue>()
        element(item, StackFunctionResultWriter(leaves, invocation))
        return leaves
    }

    override fun <T> writeNullableList(
        value: List<T>?,
        element: (value: T, results: FunctionResultWriter) -> Unit
    ) {
        if (value == null) {
            stack += RuntimeValue.Null
        } else {
            writeList(value, element)
        }
    }
}

// The elements of a list a function returned, each converted to leaves when first read.
// The list is kept as it is, so it is never copied. Its size is the one it had when returned.
private class ReturnedElements<T>(
    private val list: List<T>,
    private val leaves: (T) -> List<RuntimeValue>
) : AbstractList<Element>() {

    private val elements = arrayOfNulls<Element>(list.size)

    override val size: Int
        get() = elements.size

    override fun get(index: Int): Element =
        elements[index] ?: Element({ leaves(list[index]) }).also { elements[index] = it }
}
