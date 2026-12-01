package remex.client.stream

import remex.adapter.ClientCallbackAdapter
import remex.client.compiler.reference.operand.resultEncoders
import remex.client.field.FieldEncoder
import remex.client.field.FieldGetter

/**
 * A callback of the client the input of a program holds, by its index among them.
 */
internal class InputCallback<Input, F : Function<*>>(
    private val getter: FieldGetter<Input, F>,
    val adapter: ClientCallbackAdapter<F>
) {

    /**
     * The encoders of the leaves of its result, none for Unit.
     */
    val results: List<FieldEncoder<Any?>> by lazy {
        adapter.result?.let(::resultEncoders).orEmpty()
    }

    fun callback(input: Input): F = getter.get(input)
}
