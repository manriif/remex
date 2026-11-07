package shuttle.client.field

import shuttle.client.resource.idIn
import shuttle.client.session.ClientSession
import shuttle.codec.encode
import shuttle.resource.ResourceHandle
import shuttle.session.encodeLeaf
import shuttle.session.leaf
import shuttle.transport.Writer
import shuttle.value.ResourceId
import shuttle.value.ValueType

// Encodes one leaf of an input, for the session that sends it.
// The leaf carries its type when it is the field of a flow element, which the server cannot type.
internal sealed interface FieldEncoder<Input> {

    fun encode(input: Input, writer: Writer, session: ClientSession)

    fun encodeLeaf(input: Input, writer: Writer, session: ClientSession)
}

internal class ValueEncoder<Input, T>(
    private val getter: FieldGetter<Input, T>,
    private val type: ValueType<T>
) : FieldEncoder<Input> {

    override fun encode(input: Input, writer: Writer, session: ClientSession) {
        type.encode(writer, getter.get(input))
    }

    override fun encodeLeaf(input: Input, writer: Writer, session: ClientSession) {
        writer.encodeLeaf(type.leaf(getter.get(input)))
    }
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

    override fun encodeLeaf(input: Input, writer: Writer, session: ClientSession) {
        writer.encodeLeaf(type.leaf(id(input, session)))
    }

    private fun id(input: Input, session: ClientSession): ResourceId? =
        getter.get(input)?.idIn(session)
}

// The type of a resource leaf, which a nullable one widens.
@Suppress("UNCHECKED_CAST")
internal fun resourceType(nullable: Boolean): ValueType<ResourceId?> = if (nullable) {
    ValueType.nullable(ValueType.OfResource)
} else {
    ValueType.OfResource as ValueType<ResourceId?>
}
