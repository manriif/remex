package shuttle.client.field

import shuttle.codec.encode
import shuttle.session.encodeLeaf
import shuttle.session.leaf
import shuttle.transport.Writer
import shuttle.value.ValueType

internal class FieldEncoder<Input, T>(
    private val getter: FieldGetter<Input, T>,
    private val type: ValueType<T>
) {

    fun encode(input: Input, writer: Writer) {
        type.encode(writer, getter.get(input))
    }

    // With its type, for the elements of a flow, which the server cannot type.
    fun encodeLeaf(input: Input, writer: Writer) {
        writer.encodeLeaf(type.leaf(getter.get(input)))
    }
}