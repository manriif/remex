package shuttle.server.interpreter

import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.server.adapter.ArgumentReader
import shuttle.server.adapter.CallArgumentReader
import shuttle.server.adapter.FunctionArgumentReader
import shuttle.server.adapter.FunctionResultWriter
import shuttle.server.adapter.ResourceArgumentReader
import shuttle.server.adapter.ServiceLambdaCall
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

    protected fun peek(): RuntimeValue = stack.last()
}

// Pops the arguments of a service function, whose streams live as long as the call.
internal class StackFunctionArgumentReader(
    stack: ArrayDeque<RuntimeValue>,
    private val streams: CallStreams,
    private val invocation: Invocation
) : StackResourceArgumentReader(stack),
    CallArgumentReader {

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

    ///////////////////////////////////////////////////////////////////////////
    // Lambdas
    ///////////////////////////////////////////////////////////////////////////

    override fun <F : Function<*>> readNullableLambda(read: () -> F): F? {
        if (peek() != RuntimeValue.Null) {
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

// Pops the leaves of an element of a flow a service function reads.
// A flow of the element has no leaf. The client lays it out after the others, in field order, and
// the server opens it from the element. A nullable one is read whatever its presence, which
// decides whether it is used.
internal class ElementArgumentReader(
    leaves: List<RuntimeValue>,
    private val parent: FlowSource.Parent?,
    private val streams: CallStreams
) : StackResourceArgumentReader(ArrayDeque(leaves.asReversed())),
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
}

// Pops a value that may hold resources: a function input or a flow element.
internal open class StackResourceArgumentReader(stack: ArrayDeque<RuntimeValue>) :
    StackArgumentReader(stack),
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
        first: Short,
        cases: List<(fields: ResourceArgumentReader) -> T>
    ): T = sealed(pop(), first, cases)

    override fun <T> readNullableSealed(
        first: Short,
        cases: List<(fields: ResourceArgumentReader) -> T>
    ): T? = pop().orNull { sealed(this, first, cases) }

    // The sealed value holding it, which the client made of the leaves of its type argument.
    override fun readGeneric(): Any? = pop().orNull { resolve<SealedValue>(this) }

    private fun <T> sealed(
        handle: RuntimeValue,
        first: Short,
        cases: List<(ResourceArgumentReader) -> T>
    ): T {
        val value = resolve<SealedValue>(handle)

        val case = cases.getOrNull(value.case - first)
            ?: invalid("Case ${value.case} is not one of the sealed class")

        return value.fields.read(case)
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

    private fun <T> Element.read(element: (ResourceArgumentReader) -> T): T =
        element(StackResourceArgumentReader(ArrayDeque(leaves.asReversed())))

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

    // A string a function returns is checked like one the program builds.
    override fun writeString(value: String) {
        invocation.limits.checkLength(value.length.toLong())
        stack += RuntimeValue.OfString(value)
    }

    override fun writeNullableString(value: String?) {
        if (value == null) {
            stack += RuntimeValue.Null
        } else {
            writeString(value)
        }
    }

    override fun writeResource(value: AutoCloseable) {
        invocation.own(value)
        stack += RuntimeValue.OfHandle(value)
    }

    override fun writeHandle(value: Any) {
        stack += RuntimeValue.OfHandle(HeldObject(value))
    }

    override fun writeNullableHandle(value: Any?) = writeOrNull(value, ::writeHandle)

    override fun writeNullableResource(value: AutoCloseable?) = writeOrNull(value, ::writeResource)

    override fun <T> writeList(
        value: List<T>,
        element: (value: T, results: FunctionResultWriter) -> Unit
    ) {
        stack += RuntimeValue.OfHandle(ReturnedElements(value) { leaves(it, element) })
    }

    override fun <T> writeNullableList(
        value: List<T>?,
        element: (value: T, results: FunctionResultWriter) -> Unit
    ) = writeOrNull(value) { writeList(it, element) }

    override fun <K, V> writeMap(
        map: Map<K, V>,
        key: (key: K, results: FunctionResultWriter) -> Unit,
        value: (value: V, results: FunctionResultWriter) -> Unit
    ) {
        stack += RuntimeValue.OfHandle(
            ReturnedMap(map, key = { leaves(it, key) }, value = { leaves(it, value) })
        )
    }

    override fun <K, V> writeNullableMap(
        map: Map<K, V>?,
        key: (key: K, results: FunctionResultWriter) -> Unit,
        value: (value: V, results: FunctionResultWriter) -> Unit
    ) = writeOrNull(map) { writeMap(it, key, value) }

    override fun <T> writeSet(
        value: Set<T>,
        element: (value: T, results: FunctionResultWriter) -> Unit
    ) {
        stack += RuntimeValue.OfHandle(ReturnedSet(value) { leaves(it, element) })
    }

    override fun <T> writeNullableSet(
        value: Set<T>?,
        element: (value: T, results: FunctionResultWriter) -> Unit
    ) = writeOrNull(value) { writeSet(it, element) }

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
    ) = writeOrNull(value) { writeArray(it, element) }

    override fun <T> writeSealed(
        case: Short,
        value: T,
        fields: (value: T, results: FunctionResultWriter) -> Unit
    ) {
        stack += RuntimeValue.OfHandle(SealedValue(case, Element({ leaves(value, fields) })))
    }

    override fun writeNullSealed() {
        stack += RuntimeValue.Null
    }

    // Only a value the program gave has the shape its type argument reads.
    override fun writeGeneric(value: Any?) = writeOrNull(value) { generic ->
        check(generic is SealedValue) {
            "A value of a type parameter of a function comes from the program"
        }

        stack += RuntimeValue.OfHandle(generic)
    }

    // Null for an absent value, or what the write pushes.
    private inline fun <T : Any> writeOrNull(value: T?, write: (T) -> Unit) {
        if (value == null) {
            stack += RuntimeValue.Null
        } else {
            write(value)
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
}
