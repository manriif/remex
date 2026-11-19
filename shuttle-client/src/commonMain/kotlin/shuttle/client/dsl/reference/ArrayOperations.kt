@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.internal.instruction.SubArithmeticOperationInstruction
import shuttle.reference.CollectionReference
import shuttle.client.compiler.reference.shuffled
import shuttle.client.compiler.reference.dropLast
import shuttle.client.compiler.reference.drop
import shuttle.client.compiler.reference.takeLast
import shuttle.client.compiler.reference.take
import shuttle.client.compiler.reference.windowed
import shuttle.client.compiler.reference.chunked
import shuttle.client.compiler.reference.zip
import shuttle.client.compiler.reference.subtract
import shuttle.client.compiler.reference.unionOf
import shuttle.client.compiler.reference.intersect
import shuttle.client.compiler.reference.distinct
import shuttle.client.compiler.reference.random
import shuttle.client.compiler.reference.bestOrNull
import shuttle.client.compiler.reference.containsAll
import shuttle.client.compiler.reference.sorted
import shuttle.client.compiler.reference.reversed
import shuttle.client.compiler.reference.view
import shuttle.client.compiler.reference.lastOrNull
import shuttle.client.compiler.reference.firstOrNull
import shuttle.client.compiler.reference.last
import shuttle.client.compiler.reference.first
import shuttle.client.compiler.reference.getOrNull
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.contains
import shuttle.client.compiler.reference.copy
import shuttle.client.compiler.reference.elementAt
import shuttle.client.compiler.reference.equalTo
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.indexOf
import shuttle.client.compiler.reference.lastIndexOf
import shuttle.client.compiler.reference.size
import shuttle.client.compiler.reference.text
import shuttle.client.compiler.reference.toSet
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
