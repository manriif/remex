package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.internal.value.ValueType
import shuttle.reference.ClientCallbackReference

// A callback of the client the input holds, a handle on the server like a lambda, which programs
// pass on to the functions taking it.
internal class ClientCallbackReferenceImpl<F>(
    override val operand: Operand
) : ClientCallbackReference<F>,
    ReferenceInternal<ClientCallbackReference<F>> {

    override val valueType: ValueType<*>
        get() = ValueType.OfLambda

    override fun withOperand(operand: Operand): ClientCallbackReference<F> =
        ClientCallbackReferenceImpl(operand)

    override fun toString(): String = referenceToString()
}
