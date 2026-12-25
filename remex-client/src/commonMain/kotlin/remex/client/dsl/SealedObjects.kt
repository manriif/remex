/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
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

/**
 * Tells whether [reference] is one of the objects that [value] stands for, like Kotlin's `is`.
 *
 * A plain object stands for itself, and the companion of a class for every object of that class.
 * The generated `Is` of the hierarchy calls it with its [objects].
 */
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

/**
 * Tells whether [reference] is one of the objects that [value] stands for, like [sealedObjectIs],
 * for a hierarchy that a composite maps.
 *
 * It compares what the composite maps each object to. The generated `Is` of the hierarchy calls it
 * with its [objects] and [literal].
 */
@RemexGeneratedApi
public fun <M : Any, P : Mapper<M, *>> mappedObjectIs(
    reference: CompositeReference<M, P>,
    objects: SealedObjectMapper<M>,
    value: M,
    literal: (M) -> CompositeReference<M, P>
): BooleanReference = objects.positions(value)
    .map { equalsOf(reference.transfer, literal(objects.objects[it]).transfer) }
    .reduce { any, next ->
        any.impl.Or(next)
    }

/**
 * Tells whether [reference] is the object [value] itself, like Kotlin's `==`.
 */
internal fun <M : Any> sealedObjectEquals(
    reference: SealedObjectReference<M>,
    objects: SealedObjectMapper<M>,
    value: M
): BooleanReference = equalsOf(reference.position, positionLiteral(objects.map(value)))

private fun positionLiteral(position: Int): IntReference =
    BuiltinType.Int(LiteralOperand(Value.OfInt(position)))

internal val <M : Any> SealedObjectReference<M>.position: IntReference
    get() = when (val transfer = transfer) {
        is IntReference -> transfer
        else -> error("An object of a sealed hierarchy is held as its position")
    }
