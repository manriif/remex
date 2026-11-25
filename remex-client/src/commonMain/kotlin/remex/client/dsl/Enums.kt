@file:Suppress("FunctionName")

package remex.client.dsl

import remex.client.compiler.literal.LiteralOperand
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.CompositeReferenceImpl
import remex.client.dsl.literal.LiteralScope
import remex.internal.value.Value
import remex.reference.EnumReference
import remex.reference.StringReference
import kotlin.enums.enumEntries

// The entry of an enum no composite maps. A composite mapping the enum gives its own Literal,
// which Kotlin prefers when both are imported.
context(_: LiteralScope)
public inline fun <reified E : Enum<E>> Literal(value: E): EnumReference<E> =
    enumLiteral(value, enumEntries<E>().map { it.name })

// The name of its entry, like Kotlin's name, read from the names of the entries by position.
context(scope: LiteralScope)
public inline val <reified E : Enum<E>> EnumReference<E>.Name: StringReference
    get() = with(scope) {
        val names = enumEntries<E>().map { Literal(it.name) }
        check(names.isNotEmpty()) { "An enum without entries has no value" }

        ListOf(names.first(), *names.drop(1).toTypedArray())[Ordinal]
    }

@PublishedApi
internal fun <E : Enum<E>> enumLiteral(value: E, names: List<String>? = null): EnumReference<E> {
    val ordinal = BuiltinType.Int(LiteralOperand(Value.OfInt(value.ordinal)))
    return CompositeReferenceImpl(ordinal, mapper = null, names = names)
}
