package shuttle.client.compiler.reference

import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.OptionalModelReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.primitive.OptionalModelPrimitive

// The presence, true or null, and the twin of the model, absent for a null model literal.
internal class OptionalModelReferenceImpl<M>(
    val presence: OptionalReference<BooleanReference>,
    val model: M?
) : OptionalModelReference<M>() {

    override fun IsNull(): BooleanReference = presence.IsNull()

    override fun IsNotNull(): BooleanReference = presence.IsNotNull()
}

// Every nullable model of a program is created by the client.
internal val OptionalModelPrimitive<*>.impl: OptionalModelReferenceImpl<*>
    get() = this as OptionalModelReferenceImpl<*>

// Null below an absent nullable model, which has no twin.
internal fun presenceOf(value: OptionalModelPrimitive<*>?): OptionalReference<BooleanReference>? =
    value?.impl?.presence

internal fun modelOf(value: OptionalModelPrimitive<*>?): Any? = value?.impl?.model
