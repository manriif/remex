package shuttle.client.exports

import shuttle.client.compiler.reference.PrimitiveReference
import shuttle.codec.Decoder
import shuttle.value.Value

internal class Pusher<T>(val primitive: PrimitiveReference<T, *>) : Decoder<Value<T>> {

    override fun Decoder.Scope.decode(): Value<T> = primitive.metadata.type.decodeValue(this)
}