package remex.server.interpreter

import remex.server.adapter.FunctionResultWriter

/**
 * Pushes the results of a service function in order, which the client stores in reverse. The
 * invocation owns a resource it returns. The position of a case leaves as the client numbers it.
 */
internal class StackFunctionResultWriter(
    private val stack: MutableList<RuntimeValue>,
    private val invocation: Invocation
) : FunctionResultWriter {

    override fun writeBoolean(value: Boolean) = push(RuntimeValue.OfBoolean(value))

    override fun writeByte(value: Byte) = push(RuntimeValue.OfByte(value))

    override fun writeShort(value: Short) = push(RuntimeValue.OfShort(value))

    override fun writeInt(value: Int) = push(RuntimeValue.OfInt(value))

    override fun writeLong(value: Long) = push(RuntimeValue.OfLong(value))

    override fun writeFloat(value: Float) = push(RuntimeValue.OfFloat(value))

    override fun writeDouble(value: Double) = push(RuntimeValue.OfDouble(value))

    override fun writeChar(value: Char) = push(RuntimeValue.OfChar(value))

    // A byte array a function returns is checked like one the program builds.
    override fun writeByteArray(value: ByteArray) {
        invocation.limits.checkSize(value.size)
        invocation.allocate { arrayBytes(value.size) }
        push(RuntimeValue.OfByteArray(value))
    }

    override fun writeNullableBoolean(value: Boolean?) = writeOrNull(value, ::writeBoolean)

    override fun writeNullableByte(value: Byte?) = writeOrNull(value, ::writeByte)

    override fun writeNullableShort(value: Short?) = writeOrNull(value, ::writeShort)

    override fun writeNullableInt(value: Int?) = writeOrNull(value, ::writeInt)

    override fun writeNullableLong(value: Long?) = writeOrNull(value, ::writeLong)

    override fun writeNullableFloat(value: Float?) = writeOrNull(value, ::writeFloat)

    override fun writeNullableDouble(value: Double?) = writeOrNull(value, ::writeDouble)

    override fun writeNullableChar(value: Char?) = writeOrNull(value, ::writeChar)

    override fun writeNullableByteArray(value: ByteArray?) = writeOrNull(value, ::writeByteArray)

    // A string a function returns is checked like one the program builds.
    override fun writeString(value: String) {
        invocation.limits.checkLength(value.length.toLong())
        invocation.allocate { textBytes(value.length) }
        stack += RuntimeValue.OfString(value)
    }

    override fun writeNullableString(value: String?) = writeOrNull(value, ::writeString)

    override fun writeCase(key: Long, case: Int) =
        writeInt(invocation.host.tables.clientCase(key, case))

    override fun writeNullableCase(key: Long, case: Int?) = writeOrNull(case) { writeCase(key, it) }

    override fun knownFields(key: Long): BooleanArray = invocation.host.tables.knownFields(key)

    override fun writeResource(value: AutoCloseable) {
        invocation.own(value)
        stack += RuntimeValue.OfHandle(value)
    }

    override fun writeHandle(value: Any) {
        stack += RuntimeValue.OfHandle(HeldObject(value))
    }

    override fun writeNullableHandle(value: Any?) = writeOrNull(value, ::writeHandle)

    override fun writeNullableResource(value: AutoCloseable?) = writeOrNull(value, ::writeResource)

    // The elements of a returned collection count once made, what they hold once read.
    override fun <T> writeList(
        value: List<T>,
        element: (value: T, results: FunctionResultWriter) -> Unit
    ) {
        invocation.allocate { bytes(value.size, SLOT_BYTES + ELEMENT_BYTES, OBJECT_BYTES) }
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
        invocation.allocate { bytes(map.size, ENTRY_BYTES + 2 * ELEMENT_BYTES, OBJECT_BYTES) }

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
        invocation.allocate { bytes(value.size, ENTRY_BYTES + ELEMENT_BYTES, OBJECT_BYTES) }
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
        invocation.allocate { bytes(value.size, SLOT_BYTES + ELEMENT_BYTES, OBJECT_BYTES) }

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
        key: Long,
        case: Short,
        value: T,
        fields: (value: T, results: FunctionResultWriter) -> Unit
    ) {
        val client = invocation.host.tables.clientCase(key, case.toInt()).toShort()

        invocation.allocate { OBJECT_BYTES + ELEMENT_BYTES }
        stack += RuntimeValue.OfHandle(SealedValue(client, Element({ leaves(value, fields) })))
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

    private fun push(value: RuntimeValue) {
        stack += value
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
