package remex.client.dsl

import remex.adapter.Mapper
import remex.adapter.SealedObjectMapper
import remex.annotation.RemexGeneratedApi
import remex.client.compiler.literal.LiteralOperand
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.capability.numeric
import remex.client.compiler.reference.equalsOf
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.transfer
import remex.internal.value.Value
import remex.reference.BooleanReference
import remex.reference.CompositeReference
import remex.reference.IntReference
import remex.reference.SealedObjectReference

// Whether it is one of the objects the value stands for, like Kotlin's is: the object itself, or
// any object of the class of a companion. Its generated Is passes the objects.
@RemexGeneratedApi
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
@RemexGeneratedApi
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
