package shuttle.client.reference

import shuttle.codec.Encoder

internal interface InputResolver<Input> {

    fun Encoder.Scope.encode(input: Input)
}

internal class StaticInputResolver<Input, T>(private val reference: InputReference<Input, T>):
    InputResolver<Input> {

    override fun Encoder.Scope.encode(input: Input) {
        with(reference.encoder) {
            encode(reference.property.get(input))
        }
    }
}