package shuttle.client.dsl

import shuttle.adapter.Mapper
import shuttle.adapter.SealedObjectMapper
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.client.compiler.literal.LiteralOperand
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.capability.numeric
import shuttle.client.compiler.reference.equalsOf
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.transfer
import shuttle.internal.value.Value
import shuttle.reference.BooleanReference
import shuttle.reference.CompositeReference
import shuttle.reference.IntReference
import shuttle.reference.SealedObjectReference

// Whether it is one of the objects the value stands for, like Kotlin's is: the object itself, or
// any object of the class of a companion. Its generated Is passes the objects.
@ShuttleGeneratedApi
public fun <M : Any> sealedObjectIs(
    reference: SealedObjectReference<M>,
    objects: SealedObjectMapper<M>,
    value: M
): BooleanReference {
    val positions = objects.positions(value)
    val position = reference.position.numeric

    val from = position.GreaterThanOrEqual(positionLiteral(positions.first))
    val to = position.LessThanOrEqual(positionLiteral(positions.last))

    return from.impl.And(to)
}

// Whether it is one of the objects the value stands for, like Kotlin's is, for a hierarchy a
// composite maps: compared through what the composite maps each object to, so the wire keeps the
// transfer. Its generated Is passes the objects and the literal of the type.
@ShuttleGeneratedApi
public fun <M : Any, P : Mapper<M, *>> mappedObjectIs(
    reference: CompositeReference<M, P>,
    objects: SealedObjectMapper<M>,
    value: M,
    literal: (M) -> CompositeReference<M, P>
): BooleanReference = objects.positions(value)
    .map { equalsOf(reference.transfer, literal(objects.objects[it]).transfer) }
    .reduce { any, next -> any.impl.Or(next) }

private fun positionLiteral(position: Int): IntReference =
    BuiltinType.Int(LiteralOperand(Value.OfInt(position)))

internal val <M : Any> SealedObjectReference<M>.position: IntReference
    get() = when (val transfer = transfer) {
        is IntReference -> transfer
        else -> error("An object of a sealed hierarchy is held as its position")
    }
