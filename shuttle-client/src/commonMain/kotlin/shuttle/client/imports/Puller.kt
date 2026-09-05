package shuttle.client.imports

import shuttle.codec.Encoder
import shuttle.codec.encode
import shuttle.value.ValueType

internal class Puller<Input, T>(
    val resolver: PullResolver<Input, T>,
    val type: ValueType<T>
) {

    fun encode(scope: Encoder.Scope, input: Input) {
        type.encode(scope, resolver.resolve(input))
    }
}

