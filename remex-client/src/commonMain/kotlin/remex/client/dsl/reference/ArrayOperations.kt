@file:Suppress("FunctionName", "PropertyName")

package remex.client.dsl.reference

import remex.client.compiler.literal.Literals
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.capability.arithmetic
import remex.client.compiler.reference.containsAll
import remex.client.compiler.reference.elementAt
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.size
import remex.internal.instruction.SubArithmeticOperationInstruction
import remex.reference.ArrayReference
import remex.reference.BooleanReference
import remex.reference.CollectionReference
import remex.reference.IntReference

/**
 * The operations of arrays, like Kotlin's `Array`, which a program creates with `ArrayOf` or
 * `Array(size) { ... }` and changes in place.
 *
 * Like in Kotlin, `ToList` copies the array.
 */
public interface ArrayOperations {

    /**
     * The number of elements, like Kotlin's `size`.
     */
    public val <E> ArrayReference<E>.Size: IntReference
        get() = impl.size

    /**
     * The index of the last element, or -1 if the array is empty, like Kotlin's `lastIndex`.
     */
    public val <E> ArrayReference<E>.LastIndex: IntReference
        get() = impl.size.arithmetic(
            Literals.Literal(1),
            SubArithmeticOperationInstruction,
            BuiltinType.Int
        )

    /**
     * Returns the element at [index], like Kotlin's `get`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public fun <E> ArrayReference<E>.Get(index: IntReference): E = impl.elementAt(index)

    /**
     * Returns the element at [index], as in `array[index]`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public operator fun <E> ArrayReference<E>.get(index: IntReference): E = Get(index)

    /**
     * Returns the element at [index], like Kotlin's `get`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public fun <E> ArrayReference<E>.Get(index: Int): E =
        impl.elementAt(Literals.Literal(index))

    /**
     * Returns the element at [index], as in `array[0]`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public operator fun <E> ArrayReference<E>.get(index: Int): E = Get(index)

    /**
     * Tells whether every element of [elements] is in the array.
     */
    public infix fun <E> ArrayReference<E>.ContainsAll(
        elements: CollectionReference<E>
    ): BooleanReference = impl.containsAll(elements.impl)
}
