package shuttle.client.exports

import shuttle.client.compiler.reference.PrimitiveInternal
import shuttle.codec.Decoder
import shuttle.value.Value

internal class Pusher<T>(val primitive: PrimitiveInternal<T, *>) : Decoder<Value<T>> {

    override fun Decoder.Scope.decode(): Value<T> = primitive.metadata.type.decodeValue(this)
}