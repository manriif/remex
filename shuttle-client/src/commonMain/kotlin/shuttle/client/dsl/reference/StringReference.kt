@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

public abstract class StringReference internal constructor() :
    PrimitiveReferenceInternal<StringReference> {

    public abstract val Length: IntReference

    public abstract fun Plus(other: StringReference): StringReference

    public operator fun plus(other: StringReference): StringReference = Plus(other)

    public abstract fun Plus(other: String): StringReference

    public operator fun plus(other: String): StringReference = Plus(other)

    final override fun toString(): String = referenceToString()
}
