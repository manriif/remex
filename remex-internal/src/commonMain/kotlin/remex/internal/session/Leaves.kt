package remex.internal.session

import kotlin.jvm.JvmInline
import remex.internal.codec.decode
import remex.internal.codec.encode
import remex.internal.value.ResourceId
import remex.internal.value.Value
import remex.internal.value.ValueType
import remex.transport.Reader
import remex.transport.Writer

// A leaf carries its type, for receivers that cannot type it themselves.
// The server does not know whether a fault or element leaf is nullable.
// Neither does it know the client element types.

/**
 * A builtin value, a resource by the id its session gives it, or a collection as the leaves of its
 * elements, so an element may hold collections too. A map is the leaves of its entries.
 * A flow leaves the server as the closure of its producer, a sealed value as its case and the
 * leaves of its fields.
 */
public sealed interface Leaf {

    /**
     * The builtin value.
     */
    public val value: Any

    /**
     * A builtin value.
     */
    @JvmInline
    public value class OfValue(public val builtin: Value<*>) : Leaf {

        override val value: Any
            get() = builtin.value
    }

    /**
     * A resource, by the id that its session gives it.
     */
    @JvmInline
    public value class OfResource(public val id: ResourceId) : Leaf {

        override val value: Any
            get() = id
    }

    /**
     * A list, as the leaves of its elements.
     */
    @JvmInline
    public value class OfList(public val elements: List<List<Leaf?>>) : Leaf {

        override val value: Any
            get() = elements
    }

    /**
     * A set, as the leaves of its elements.
     */
    @JvmInline
    public value class OfSet(public val elements: List<List<Leaf?>>) : Leaf {

        override val value: Any
            get() = elements
    }

    /**
     * A map, as the leaves of its keys and its values.
     */
    @JvmInline
    public value class OfMap(public val entries: List<Pair<List<Leaf?>, List<Leaf?>>>) : Leaf {

        override val value: Any
            get() = entries
    }

    /**
     * The flow type decodes to its leaf, so the leaf is its own value.
     */
    @JvmInline
    public value class OfFlow(public val closure: FlowClosure) : Leaf {

        override val value: Any
            get() = this
    }

    /**
     * Like a flow, the sealed type decodes to its leaf.
     */
    public class OfSealed(public val case: Short, public val leaves: List<Leaf?>) : Leaf {

        override val value: Any
            get() = this
    }
}

/**
 * Whether a resource is among the leaves, nested ones included.
 */
public fun Leaf?.holdsResource(): Boolean = when (this) {
    null, is Leaf.OfValue -> false
    is Leaf.OfResource -> true
    is Leaf.OfList -> elements.any { leaves -> leaves.any { it.holdsResource() } }
    is Leaf.OfSet -> elements.any { leaves -> leaves.any { it.holdsResource() } }
    is Leaf.OfMap -> entries.any { (keys, values) ->
        keys.any { it.holdsResource() } || values.any { it.holdsResource() }
    }
    is Leaf.OfFlow -> closure.holdsResource()
    is Leaf.OfSealed -> leaves.any { it.holdsResource() }
}

/**
 * Encodes a leaf: a presence flag, then its type and its value when present.
 */
public fun Writer.encodeLeaf(leaf: Leaf?) {
    writeBoolean(leaf != null)

    if (leaf != null) {
        encodePresentLeaf(leaf)
    }
}

internal fun Writer.encodePresentLeaf(leaf: Leaf) {
    when (leaf) {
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

        is Leaf.OfSet -> {
            ValueType.Codec.encode(this, ValueType.OfSet)
            ValueType.OfSet.encode(this, leaf.elements)
        }

        is Leaf.OfMap -> {
            ValueType.Codec.encode(this, ValueType.OfMap)
            ValueType.OfMap.encode(this, leaf.entries)
        }

        is Leaf.OfFlow -> {
            ValueType.Codec.encode(this, ValueType.OfFlow)
            encodeClosure(leaf.closure)
        }

        is Leaf.OfSealed -> {
            ValueType.Codec.encode(this, ValueType.OfSealed)
            ValueType.OfSealed.encode(this, leaf)
        }
    }
}

/**
 * Decodes a leaf: a presence flag, then its type and its value when present.
 */
public fun Reader.decodeLeaf(): Leaf? = if (readBoolean()) decodePresentLeaf() else null

internal fun Reader.decodePresentLeaf(): Leaf =
    when (val type = ValueType.Codec.decode(this)) {
        is ValueType.Builtin<*> -> Leaf.OfValue(type.decodeValue(this))
        ValueType.OfResource -> Leaf.OfResource(ValueType.OfResource.decode(this))
        ValueType.OfList -> Leaf.OfList(ValueType.OfList.decode(this))
        ValueType.OfSet -> Leaf.OfSet(ValueType.OfSet.decode(this))
        ValueType.OfMap -> Leaf.OfMap(ValueType.OfMap.decode(this))
        ValueType.OfFlow -> Leaf.OfFlow(decodeClosure())
        ValueType.OfSealed -> ValueType.OfSealed.decode(this)
        else -> error("A $type value is not a leaf")
    }

/**
 * Returns the leaf of a value typed with a builtin, resource, collection, flow or sealed type,
 * nullable or not.
 */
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

        ValueType.OfSet -> {
            @Suppress("UNCHECKED_CAST")
            Leaf.OfSet(value as List<List<Leaf?>>)
        }

        ValueType.OfMap -> {
            @Suppress("UNCHECKED_CAST")
            Leaf.OfMap(value as List<Pair<List<Leaf?>, List<Leaf?>>>)
        }

        ValueType.OfFlow, ValueType.OfSealed -> value as Leaf

        is ValueType.Builtin<*> -> {
            @Suppress("UNCHECKED_CAST")
            Leaf.OfValue((type as ValueType.Builtin<Any>).toValue(value))
        }

        else -> error("A $type value is not a leaf")
    }
}
