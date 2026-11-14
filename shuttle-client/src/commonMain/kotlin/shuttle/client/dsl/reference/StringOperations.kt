@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.reference.ListReference
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.chars
import shuttle.client.compiler.reference.lines
import shuttle.client.compiler.reference.split
import shuttle.client.compiler.reference.impl
import shuttle.reference.BooleanReference
import shuttle.reference.CharReference
import shuttle.reference.IntReference
import shuttle.reference.OptionalReference
import shuttle.reference.StringReference

public interface StringOperations {

    public val StringReference.Length: IntReference
        get() = impl.Length

    public fun StringReference.Get(index: IntReference): CharReference = impl.Get(index)

    public operator fun StringReference.get(index: IntReference): CharReference = Get(index)

    public fun StringReference.Get(index: Int): CharReference = impl.Get(index)

    public operator fun StringReference.get(index: Int): CharReference = Get(index)

    public fun StringReference.Plus(other: OptionalReference<*>): StringReference = impl.Plus(other)

    public operator fun StringReference.plus(other: OptionalReference<*>): StringReference =
        Plus(other)

    public fun StringReference.Plus(other: String): StringReference = impl.Plus(other)

    public operator fun StringReference.plus(other: String): StringReference = Plus(other)

    public infix fun StringReference.LessThan(other: StringReference): BooleanReference =
        impl.LessThan(other)

    public infix fun StringReference.LessThanOrEqual(other: StringReference): BooleanReference =
        impl.LessThanOrEqual(other)

    public infix fun StringReference.GreaterThan(other: StringReference): BooleanReference =
        impl.GreaterThan(other)

    public infix fun StringReference.GreaterThanOrEqual(other: StringReference): BooleanReference =
        impl.GreaterThanOrEqual(other)

    ///////////////////////////////////////////////////////////////////////////
    // Lists
    ///////////////////////////////////////////////////////////////////////////

}
