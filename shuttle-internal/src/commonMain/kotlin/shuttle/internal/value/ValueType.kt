package shuttle.internal.value

import shuttle.internal.codec.Codec
import shuttle.internal.codec.decode
import shuttle.internal.codec.decodeList
import shuttle.internal.codec.encode
import shuttle.internal.codec.encodeCollection
import shuttle.internal.session.Leaf
import shuttle.internal.session.decodeLeaf
import shuttle.internal.session.decodePresentLeaf
import shuttle.internal.session.encodeLeaf
import shuttle.internal.session.encodePresentLeaf
import shuttle.transport.Reader
import shuttle.transport.Writer

public sealed class ValueType<T>(internal val id: Byte) : Codec<T> {

    // The type without its nullability.
    public val nonNullable: NonNullable<*>
        get() = when (this) {
            is NonNullable<*> -> this
            is OfNullable<*> -> inner
        }

    ///////////////////////////////////////////////////////////////////////////
    // Builtins
    ///////////////////////////////////////////////////////////////////////////

    public sealed class Builtin<T : Any>(id: Byte) : NonNullable<T>(id) {

        public abstract fun decodeValue(reader: Reader): Value<T>

        public abstract fun toValue(value: T): Value<T>
    }

    public object OfBoolean : Builtin<Boolean>(BOOLEAN_ID) {

        override fun Writer.encode(value: Boolean): Unit = writeBoolean(value)

        override fun Reader.decode(): Boolean = readBoolean()

        override fun decodeValue(reader: Reader): Value.OfBoolean =
            Value.OfBoolean(reader.readBoolean())

        override fun toValue(value: Boolean): Value.OfBoolean =
            Value.OfBoolean(value)

        override fun toString(): String = "Boolean"
    }

    public object OfByte : Builtin<Byte>(BYTE_ID) {

        override fun Writer.encode(value: Byte): Unit = writeByte(value)

        override fun Reader.decode(): Byte = readByte()

        override fun decodeValue(reader: Reader): Value.OfByte = Value.OfByte(reader.readByte())

        override fun toValue(value: Byte): Value.OfByte =
            Value.OfByte(value)

        override fun toString(): String = "Byte"
    }

    public object OfShort : Builtin<Short>(SHORT_ID) {

        override fun Writer.encode(value: Short): Unit = writeShort(value)

        override fun Reader.decode(): Short = readShort()

        override fun decodeValue(reader: Reader): Value.OfShort = Value.OfShort(reader.readShort())

        override fun toValue(value: Short): Value.OfShort =
            Value.OfShort(value)

        override fun toString(): String = "Short"
    }

    public object OfInt : Builtin<Int>(INT_ID) {

        override fun Writer.encode(value: Int): Unit = writeInt(value)

        override fun Reader.decode(): Int = readInt()

        override fun decodeValue(reader: Reader): Value.OfInt = Value.OfInt(reader.readInt())

        override fun toValue(value: Int): Value.OfInt =
            Value.OfInt(value)

        override fun toString(): String = "Int"
    }

    public object OfLong : Builtin<Long>(LONG_ID) {

        override fun Writer.encode(value: Long): Unit = writeLong(value)

        override fun Reader.decode(): Long = readLong()

        override fun decodeValue(reader: Reader): Value.OfLong = Value.OfLong(reader.readLong())

        override fun toValue(value: Long): Value.OfLong =
            Value.OfLong(value)

        override fun toString(): String = "Long"
    }

    public object OfFloat : Builtin<Float>(FLOAT_ID) {

        override fun Writer.encode(value: Float): Unit = writeFloat(value)

        override fun Reader.decode(): Float = readFloat()

        override fun decodeValue(reader: Reader): Value.OfFloat = Value.OfFloat(reader.readFloat())

        override fun toValue(value: Float): Value.OfFloat =
            Value.OfFloat(value)

        override fun toString(): String = "Float"
    }

    public object OfDouble : Builtin<Double>(DOUBLE_ID) {

        override fun Writer.encode(value: Double): Unit = writeDouble(value)

        override fun Reader.decode(): Double = readDouble()

        override fun decodeValue(reader: Reader): Value.OfDouble =
            Value.OfDouble(reader.readDouble())

        override fun toValue(value: Double): Value.OfDouble =
            Value.OfDouble(value)

        override fun toString(): String = "Double"
    }

    public object OfChar : Builtin<Char>(CHAR_ID) {

        override fun Writer.encode(value: Char): Unit = writeChar(value)

        override fun Reader.decode(): Char = readChar()

        override fun decodeValue(reader: Reader): Value.OfChar = Value.OfChar(reader.readChar())

        override fun toValue(value: Char): Value.OfChar =
            Value.OfChar(value)

        override fun toString(): String = "Char"
    }

    public object OfString : Builtin<String>(STRING_ID) {

        override fun Writer.encode(value: String): Unit = writeString(value)

        override fun Reader.decode(): String = readString()

        override fun decodeValue(reader: Reader): Value.OfString =
            Value.OfString(reader.readString())

        override fun toValue(value: String): Value.OfString =
            Value.OfString(value)

        override fun toString(): String = "String"
    }

    public object OfByteArray : Builtin<ByteArray>(BYTEARRAY_ID) {

        override fun Writer.encode(value: ByteArray): Unit = writeByteArray(value)

        override fun Reader.decode(): ByteArray = readByteArray()

        override fun decodeValue(reader: Reader): Value.OfByteArray =
            Value.OfByteArray(reader.readByteArray())

        override fun toValue(value: ByteArray): Value.OfByteArray =
            Value.OfByteArray(value)

        override fun toString(): String = "ByteArray"
    }

    ///////////////////////////////////////////////////////////////////////////
    // Handles
    ///////////////////////////////////////////////////////////////////////////

    // A handle travels as the index the server gives it.
    public sealed class Handle(id: Byte) : NonNullable<Int>(id) {

        override fun Writer.encode(value: Int): Unit = writeInt(value)

        override fun Reader.decode(): Int = readInt()
    }

    public object OfThrowable : Handle(THROWABLE_ID) {

        override fun toString(): String = "Throwable"
    }

    public object OfFlowCollector : Handle(FLOW_COLLECTOR_ID) {

        override fun toString(): String = "FlowCollector"
    }

    public object OfFlowCollection : Handle(FLOW_COLLECTION_ID) {

        override fun toString(): String = "FlowCollection"
    }

    public object OfFlowElement : Handle(FLOW_ELEMENT_ID) {

        override fun toString(): String = "FlowElement"
    }

    public object OfMutex : Handle(MUTEX_ID) {

        override fun toString(): String = "Mutex"
    }

    public object OfTimeMark : Handle(TIME_MARK_ID) {

        override fun toString(): String = "TimeMark"
    }

    // An object the server owns, which never leaves it.
    public object OfServerHandle : Handle(SERVER_HANDLE_ID) {

        override fun toString(): String = "ServerHandle"
    }

    // A lambda a program passes to a service function, which never leaves the server.
    public object OfLambda : Handle(LAMBDA_ID) {

        override fun toString(): String = "Lambda"
    }

    public sealed class JobHandle(id: Byte): Handle(id)

    public object OfJob : JobHandle(JOB_ID) {

        override fun toString(): String = "Job"
    }

    public object OfDeferred : JobHandle(DEFERRED_ID) {

        override fun toString(): String = "Deferred"
    }

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    // A resource stays on the server. It travels as the id its session gives it.
    public object OfResource : NonNullable<ResourceId>(RESOURCE_ID) {

        override fun Writer.encode(value: ResourceId) {
            writeLong(value.session)
            writeLong(value.id)
        }

        override fun Reader.decode(): ResourceId = ResourceId(readLong(), readLong())

        override fun toString(): String = "Resource"
    }

    ///////////////////////////////////////////////////////////////////////////
    // Collections
    ///////////////////////////////////////////////////////////////////////////

    // A collection travels whole: the typed leaves of each element, in order. Its kind tells the
    // server how to hold it. On the server it is a handle, like any value too large for a leaf.
    public sealed class Elements(id: Byte) : NonNullable<List<List<Leaf?>>>(id) {

        override fun Writer.encode(value: List<List<Leaf?>>): Unit =
            encodeCollection(value) { element -> encodeLeaves(element) }

        override fun Reader.decode(): List<List<Leaf?>> = decodeList { decodeLeaves() }
    }

    // A list or an array.
    public object OfList : Elements(LIST_ID) {

        override fun toString(): String = "List"
    }

    // A set, whose elements are distinct.
    public object OfSet : Elements(SET_ID) {

        override fun toString(): String = "Set"
    }

    // A map travels as its entries, each the leaves of its key, then those of its value.
    public object OfMap : NonNullable<List<Pair<List<Leaf?>, List<Leaf?>>>>(MAP_ID) {

        override fun Writer.encode(value: List<Pair<List<Leaf?>, List<Leaf?>>>): Unit =
            encodeCollection(value) { (key, entryValue) ->
                encodeLeaves(key)
                encodeLeaves(entryValue)
            }

        override fun Reader.decode(): List<Pair<List<Leaf?>, List<Leaf?>>> =
            decodeList { decodeLeaves() to decodeLeaves() }

        override fun toString(): String = "Map"
    }

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    // A flow travels as a leaf: the closure of its producer, or the collection it reads.
    public object OfFlow : NonNullable<Leaf>(FLOW_ID) {

        override fun Writer.encode(value: Leaf): Unit = encodePresentLeaf(value)

        override fun Reader.decode(): Leaf = decodePresentLeaf()

        override fun toString(): String = "Flow"
    }

    ///////////////////////////////////////////////////////////////////////////
    // Sealed
    ///////////////////////////////////////////////////////////////////////////

    // A value of a sealed hierarchy travels as its case, then the typed leaves of that case only.
    public object OfSealed : NonNullable<Leaf.OfSealed>(SEALED_ID) {

        override fun Writer.encode(value: Leaf.OfSealed) {
            writeShort(value.case)
            encodeLeaves(value.leaves)
        }

        override fun Reader.decode(): Leaf.OfSealed = Leaf.OfSealed(readShort(), decodeLeaves())

        override fun toString(): String = "Sealed"
    }

    ///////////////////////////////////////////////////////////////////////////
    // Nullable
    ///////////////////////////////////////////////////////////////////////////

    public sealed class NonNullable<T: Any>(id: Byte): ValueType<T>(id) {

        // Made once, since programs and leaves ask for it at each use.
        internal val nullable: OfNullable<T> = OfNullable(this)
    }

    public class OfNullable<T : Any> internal constructor(public val inner: NonNullable<T>) :
        ValueType<T?>((inner.id.toInt() or NULLABLE_FLAG).toByte()) {

        override fun Writer.encode(value: T?) {
            writeBoolean(value != null)

            if (value != null) {
                inner.encode(this, value)
            }
        }

        override fun Reader.decode(): T? =
            if (readBoolean()) inner.decode(this) else null

        override fun equals(other: Any?): Boolean = other is OfNullable<*> && other.inner == inner

        override fun hashCode(): Int = inner.hashCode() + 1

        override fun toString(): String = "$inner?"
    }

    ///////////////////////////////////////////////////////////////////////////
    // Codec
    ///////////////////////////////////////////////////////////////////////////

    public companion object {

        // The high bit of a type id marks a nullable type, so nullable types cannot be nested.
        private const val NULLABLE_FLAG = 0x80

        private const val BOOLEAN_ID: Byte = 0
        private const val BYTE_ID: Byte = 1
        private const val SHORT_ID: Byte = 2
        private const val INT_ID: Byte = 3
        private const val LONG_ID: Byte = 4
        private const val FLOAT_ID: Byte = 5
        private const val DOUBLE_ID: Byte = 6
        private const val CHAR_ID: Byte = 7
        private const val STRING_ID: Byte = 8
        private const val BYTEARRAY_ID: Byte = 9
        private const val THROWABLE_ID: Byte = 10
        private const val FLOW_ID: Byte = 11
        private const val MUTEX_ID: Byte = 12
        private const val JOB_ID: Byte = 13
        private const val DEFERRED_ID: Byte = 14
        private const val FLOW_COLLECTOR_ID: Byte = 15
        private const val FLOW_COLLECTION_ID: Byte = 16
        private const val FLOW_ELEMENT_ID: Byte = 17
        private const val RESOURCE_ID: Byte = 18
        private const val TIME_MARK_ID: Byte = 19
        private const val LIST_ID: Byte = 20
        private const val SET_ID: Byte = 21
        private const val MAP_ID: Byte = 22
        private const val SERVER_HANDLE_ID: Byte = 23
        private const val SEALED_ID: Byte = 24
        private const val LAMBDA_ID: Byte = 25

        private val BuiltinTypes: Map<Byte, Builtin<*>> by lazy {
            listOf(
                OfBoolean,
                OfByte,
                OfShort,
                OfInt,
                OfLong,
                OfFloat,
                OfDouble,
                OfChar,
                OfString,
                OfByteArray,
            ).associateBy(ValueType<*>::id)
        }

        private val ValueTypes: Map<Byte, NonNullable<*>> by lazy {
            BuiltinTypes + listOf(
                OfThrowable,
                OfFlow,
                OfFlowCollector,
                OfFlowCollection,
                OfFlowElement,
                OfMutex,
                OfJob,
                OfDeferred,
                OfResource,
                OfTimeMark,
                OfServerHandle,
                OfList,
                OfSet,
                OfMap,
                OfSealed,
                OfLambda
            ).associateBy(ValueType<*>::id)
        }

        public val BuiltinCodec: Codec<Builtin<*>> = object : Codec<Builtin<*>> {

            override fun Writer.encode(value: Builtin<*>): Unit = writeByte(value.id)

            override fun Reader.decode(): Builtin<*> {
                val id = readByte()

                return checkNotNull(BuiltinTypes[id]) {
                    "Unknown value type: $id"
                }
            }
        }

        public val Codec: Codec<ValueType<*>> = object : Codec<ValueType<*>> {

            override fun Writer.encode(value: ValueType<*>): Unit = writeByte(value.id)

            override fun Reader.decode(): ValueType<*> {
                val id = readByte()
                val innerId = (id.toInt() and NULLABLE_FLAG.inv()).toByte()

                val inner = checkNotNull(ValueTypes[innerId]) {
                    "Unknown value type: $id"
                }

                return if (id == innerId) inner else inner.nullable
            }
        }

        public fun <T : Any> nullable(inner: NonNullable<T>): ValueType<T?> = inner.nullable
    }
}

private fun Writer.encodeLeaves(leaves: List<Leaf?>): Unit =
    encodeCollection(leaves) { encodeLeaf(it) }

private fun Reader.decodeLeaves(): List<Leaf?> = decodeList { decodeLeaf() }
