@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.client.dsl.reference.capability.Orderable
import shuttle.primitive.StringPrimitive

public abstract class StringReference internal constructor() :
    BuiltinReferenceInternal<StringReference>,
    StringPrimitive,
    Orderable<StringReference> {

    public abstract val Length: IntReference

    public abstract fun Get(index: IntReference): CharReference

    public operator fun get(index: IntReference): CharReference = Get(index)

    public abstract fun Get(index: Int): CharReference

    public operator fun get(index: Int): CharReference = Get(index)

    public abstract fun IsEmpty(): BooleanReference

    public abstract fun IsNotEmpty(): BooleanReference

    public abstract fun Contains(
        other: StringReference,
        ignoreCase: Boolean = false
    ): BooleanReference

    public abstract fun Contains(other: String, ignoreCase: Boolean = false): BooleanReference

    public abstract fun StartsWith(
        other: StringReference,
        ignoreCase: Boolean = false
    ): BooleanReference

    public abstract fun StartsWith(other: String, ignoreCase: Boolean = false): BooleanReference

    public abstract fun EndsWith(
        other: StringReference,
        ignoreCase: Boolean = false
    ): BooleanReference

    public abstract fun EndsWith(other: String, ignoreCase: Boolean = false): BooleanReference

    public abstract fun Plus(other: OptionalReference<*>): StringReference

    public operator fun plus(other: OptionalReference<*>): StringReference = Plus(other)

    public abstract fun Plus(other: String): StringReference

    public operator fun plus(other: String): StringReference = Plus(other)

    final override fun toString(): String = referenceToString()
}
