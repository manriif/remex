package shuttle.client.field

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

// A list travels whole: the typed leaves of each element, in the order of its layout.
// A nullable one is null for a nullable list, or below an absent model.
internal class ListEncoder<Input, T>(
    private val getter: FieldGetter<Input, List<T>?>,
    private val encoders: List<FieldEncoder<T>>,
    nullable: Boolean
) : FieldEncoder<Input> {

    @Suppress("UNCHECKED_CAST")
    private val type = if (nullable) {
        ValueType.nullable(ValueType.OfList)
    } else {
        ValueType.OfList as ValueType<List<List<Leaf?>>?>
    }

    override fun encode(input: Input, writer: Writer, session: ClientSession) {
        type.encode(writer, elements(input, session))
    }

    // A list held by an element is one of its leaves.
    override fun leaf(input: Input, session: ClientSession): Leaf? =
        elements(input, session)?.let(Leaf::OfList)

    private fun elements(input: Input, session: ClientSession): List<List<Leaf?>>? =
        getter.get(input)?.map { element ->
            encoders.map { it.leaf(element, session) }
        }
}

// The type of a resource leaf, which a nullable one widens.
@Suppress("UNCHECKED_CAST")
internal fun resourceType(nullable: Boolean): ValueType<ResourceId?> = if (nullable) {
    ValueType.nullable(ValueType.OfResource)
} else {
    ValueType.OfResource as ValueType<ResourceId?>
}
