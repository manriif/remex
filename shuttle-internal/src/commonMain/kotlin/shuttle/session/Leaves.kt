package shuttle.session

import shuttle.codec.decode
import shuttle.codec.encode
import shuttle.transport.Reader
import shuttle.transport.Writer
import shuttle.value.Value
import shuttle.value.ValueType

// A leaf carries its builtin type, for receivers that cannot type it themselves.
// The server does not know whether a fault or element leaf is nullable.
// Neither does it know the client element types.

// A presence flag, then the type and the value when present.
public fun Writer.encodeLeaf(leaf: Value<*>?) {
    writeBoolean(leaf != null)

    if (leaf != null) {
        ValueType.BuiltinCodec.encode(this, leaf.type)

        @Suppress("UNCHECKED_CAST")
        (leaf.type as ValueType<Any>).encode(this, leaf.value)
    }
}

public fun Reader.decodeLeaf(): Value<*>? =
    if (readBoolean()) ValueType.BuiltinCodec.decode(this).decodeValue(this) else null

// The leaf of a value typed with a builtin type, nullable or not.
// Only builtin values travel as leaves, a handle never does.
public fun ValueType<*>.leaf(value: Any?): Value<*>? {
    if (value == null) {
        return null
    }

    val type = when (this) {
        is ValueType.OfNullable<*> -> inner
        is ValueType.NonNullable<*> -> this
    }

    @Suppress("UNCHECKED_CAST")
    val builtin = type as? ValueType.Builtin<Any> ?: error("A $type value is not a leaf")

    return builtin.toValue(value)
}
