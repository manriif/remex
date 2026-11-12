package shuttle.client.field

import shuttle.client.compiler.reference.operand.caseEncoders
import shuttle.adapter.SealedType
import shuttle.session.Leaf
import shuttle.client.resource.idIn
import shuttle.client.session.ClientSession
import shuttle.codec.encode
import shuttle.resource.ResourceHandle
import shuttle.session.encodeLeaf
import shuttle.session.leaf
import shuttle.transport.Writer
import shuttle.value.ResourceId
import shuttle.value.ValueType

// Encodes one field of an input, a leaf or a list, for the session that sends it.
// The leaf carries its type when it is the field of a flow element, which the server cannot type.
internal sealed interface FieldEncoder<Input> {

    fun encode(input: Input, writer: Writer, session: ClientSession)

    fun leaf(input: Input, session: ClientSession): Leaf?

    fun encodeLeaf(input: Input, writer: Writer, session: ClientSession) {
        writer.encodeLeaf(leaf(input, session))
    }
}

internal class ValueEncoder<Input, T>(
    private val getter: FieldGetter<Input, T>,
    private val type: ValueType<T>
) : FieldEncoder<Input> {

    override fun encode(input: Input, writer: Writer, session: ClientSession) {
        type.encode(writer, getter.get(input))
    }

    override fun leaf(input: Input, session: ClientSession): Leaf? = type.leaf(getter.get(input))
}

// A handle travels as its id, only through the session that received it.
// A nullable one is null for a nullable handle, or below an absent model.
internal class ResourceEncoder<Input>(
    private val getter: FieldGetter<Input, ResourceHandle<*>?>,
    nullable: Boolean
) : FieldEncoder<Input> {

    private val type = resourceType(nullable)

    override fun encode(input: Input, writer: Writer, session: ClientSession) {
        type.encode(writer, id(input, session))
    }

    override fun leaf(input: Input, session: ClientSession): Leaf? = type.leaf(id(input, session))

    private fun id(input: Input, session: ClientSession): ResourceId? =
        getter.get(input)?.idIn(session)
}

// A list, a set or an array travels whole: the typed leaves of each element, in the order of its
// layout. Its kind tells the server which collection to make.
// A nullable one is null for a nullable collection, or below an absent model.
internal class CollectionEncoder<Input, T>(
    private val getter: FieldGetter<Input, List<T>?>,
    private val kind: ValueType.Elements,
    private val encoders: List<FieldEncoder<T>>,
    nullable: Boolean
) : FieldEncoder<Input> {

    private val type = nullableType(kind, nullable)

    override fun encode(input: Input, writer: Writer, session: ClientSession) {
        type.encode(writer, elements(input, session))
    }

    // A collection held by an element is one of its leaves.
    override fun leaf(input: Input, session: ClientSession): Leaf? =
        type.leaf(elements(input, session))

    private fun elements(input: Input, session: ClientSession): List<List<Leaf?>>? =
        getter.get(input)?.map { element -> encoders.leaves(element, session) }
}

// A map travels whole: the typed leaves of the key, then of the value, of each entry.
internal class MapEncoder<Input, K, V>(
    private val getter: FieldGetter<Input, Map<K, V>?>,
    private val keys: List<FieldEncoder<K>>,
    private val values: List<FieldEncoder<V>>,
    nullable: Boolean
) : FieldEncoder<Input> {

    private val type = nullableType(ValueType.OfMap, nullable)

    override fun encode(input: Input, writer: Writer, session: ClientSession) {
        type.encode(writer, entries(input, session))
    }

    override fun leaf(input: Input, session: ClientSession): Leaf? =
        type.leaf(entries(input, session))

    private fun entries(
        input: Input,
        session: ClientSession
    ): List<Pair<List<Leaf?>, List<Leaf?>>>? = getter.get(input)?.map { (key, value) ->
        keys.leaves(key, session) to values.leaves(value, session)
    }
}

// A sealed value travels as its case, then the typed leaves of that case only. The encoders of a
// case are found once, when a value of it is first sent.
internal class SealedEncoder<Input, T>(
    private val getter: FieldGetter<Input, T?>,
    type: SealedType<*>,
    nullable: Boolean
) : FieldEncoder<Input> {

    private val type = nullableType(ValueType.OfSealed, nullable)
    private val cases = type.cases.map { case -> case to lazy { caseEncoders(case.adapter) } }

    override fun encode(input: Input, writer: Writer, session: ClientSession) {
        type.encode(writer, sealed(input, session))
    }

    override fun leaf(input: Input, session: ClientSession): Leaf? =
        type.leaf(sealed(input, session))

    private fun sealed(input: Input, session: ClientSession): Leaf.OfSealed? {
        val value = getter.get(input) ?: return null

        val (case, encoders) = cases.firstOrNull { (case, _) -> case.type.isInstance(value) }
            ?: error("${value::class.simpleName} is not a case of its sealed class")

        return Leaf.OfSealed(case.index, encoders.value.leaves(value, session))
    }
}

private fun <T> List<FieldEncoder<T>>.leaves(value: T, session: ClientSession): List<Leaf?> =
    map { it.leaf(value, session) }

@Suppress("UNCHECKED_CAST")
private fun <T : Any> nullableType(
    type: ValueType.NonNullable<T>,
    nullable: Boolean
): ValueType<T?> = if (nullable) ValueType.nullable(type) else type as ValueType<T?>

// The type of a resource leaf, which a nullable one widens.
@Suppress("UNCHECKED_CAST")
internal fun resourceType(nullable: Boolean): ValueType<ResourceId?> = if (nullable) {
    ValueType.nullable(ValueType.OfResource)
} else {
    ValueType.OfResource as ValueType<ResourceId?>
}
