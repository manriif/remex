@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.internal.instruction.SubArithmeticOperationInstruction
import shuttle.reference.CollectionReference
import shuttle.client.compiler.reference.containsAll
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.elementAt
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.size
import shuttle.reference.ArrayReference
import shuttle.reference.BooleanReference
import shuttle.reference.IntReference
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.capability.arithmetic

// An array, which programs create and change in a block, like a Kotlin array. Like Kotlin, ToList
// copies it.
public interface ArrayOperations {

    public val <E> ArrayReference<E>.Size: IntReference
        get() = impl.size

    public val <E> ArrayReference<E>.LastIndex: IntReference
        get() = impl.size.arithmetic(
            LiteralScopeImpl.Literal(1),
            SubArithmeticOperationInstruction,
            BuiltinType.Int
        )

    public fun <E> ArrayReference<E>.Get(index: IntReference): E = impl.elementAt(index)

    public operator fun <E> ArrayReference<E>.get(index: IntReference): E = Get(index)

    public fun <E> ArrayReference<E>.Get(index: Int): E =
        impl.elementAt(LiteralScopeImpl.Literal(index))

    public operator fun <E> ArrayReference<E>.get(index: Int): E = Get(index)

    public infix fun <E> ArrayReference<E>.ContainsAll(
        elements: CollectionReference<E>
    ): BooleanReference = impl.containsAll(elements.impl)

    ///////////////////////////////////////////////////////////////////////////
    // Conversions
    ///////////////////////////////////////////////////////////////////////////

}
