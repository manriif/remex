package shuttle.session

import kotlin.jvm.JvmInline
import shuttle.codec.decode
import shuttle.codec.encode
import shuttle.transport.Reader
import shuttle.transport.Writer
import shuttle.value.ResourceId
import shuttle.value.Value
import shuttle.value.ValueType

// A leaf carries its type, for receivers that cannot type it themselves.
// The server does not know whether a fault or element leaf is nullable.
// Neither does it know the client element types.

// A builtin value, a resource by the id its session gives it, or a collection as the leaves of its
// elements, so an element may hold collections too.
public sealed interface Leaf {

    public val value: Any

    @JvmInline
    public value class OfValue(public val builtin: Value<*>) : Leaf {

        override val value: Any
            get() = builtin.value
    }

    @JvmInline
    public value class OfResource(public val id: ResourceId) : Leaf {

        override val value: Any
            get() = id
    }

    @JvmInline
    public value class OfList(public val elements: List<List<Leaf?>>) : Leaf {

        override val value: Any
            get() = elements
    }
}

// A presence flag, then the type and the value when present.
public fun Writer.encodeLeaf(leaf: Leaf?) {
    writeBoolean(leaf != null)

    when (leaf) {
        null -> Unit

        is Leaf.OfValue -> {
            ValueType.Codec.encode(this, leaf.builtin.type)

            @Suppress("UNCHECKED_CAST")
            (leaf.builtin.type as ValueType<Any>).encode(this, leaf.builtin.value)
        }

        is Leaf.OfResource -> {
            ValueType.Codec.encode(this, ValueType.OfResource)
            ValueType.OfResource.encode(this, leaf.id)
        }

        is Leaf.OfList -> {
            ValueType.Codec.encode(this, ValueType.OfList)
            ValueType.OfList.encode(this, leaf.elements)
        }
    }
}

public fun Reader.decodeLeaf(): Leaf? {
    if (!readBoolean()) {
        return null
    }

    return when (val type = ValueType.Codec.decode(this)) {
        is ValueType.Builtin<*> -> Leaf.OfValue(type.decodeValue(this))
        ValueType.OfResource -> Leaf.OfResource(ValueType.OfResource.decode(this))
        ValueType.OfList -> Leaf.OfList(ValueType.OfList.decode(this))
        else -> error("A $type value is not a leaf")
    }
}

// The leaf of a value typed with a builtin or resource type, nullable or not.
public fun ValueType<*>.leaf(value: Any?): Leaf? {
    if (value == null) {
        return null
    }

    val type = when (this) {
        is ValueType.OfNullable<*> -> inner
        is ValueType.NonNullable<*> -> this
    }

    return when (type) {
        ValueType.OfResource -> Leaf.OfResource(value as ResourceId)

        ValueType.OfList -> {
            @Suppress("UNCHECKED_CAST")
            Leaf.OfList(value as List<List<Leaf?>>)
        }

        is ValueType.Builtin<*> -> {
            @Suppress("UNCHECKED_CAST")
            Leaf.OfValue((type as ValueType.Builtin<Any>).toValue(value))
        }

        else -> error("A $type value is not a leaf")
    }
}
