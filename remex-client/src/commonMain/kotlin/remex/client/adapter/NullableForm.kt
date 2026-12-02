package remex.client.adapter

import remex.adapter.BuiltinAdapter
import remex.adapter.ExportAdapter
import remex.adapter.ImportAdapter
import remex.adapter.NullableSealedAdapter
import remex.adapter.SealedType
import remex.client.compiler.reference.describesOptional

/**
 * How a nullable value of what an adapter describes is laid out, like Kotlin types it. A generic
 * model or function gives the adapter of a type argument, which may take the null itself.
 */
internal sealed interface NullableForm {

    /**
     * A builtin: its one leaf takes the null, through the adapter of its nullable form, like
     * `BuiltinAdapters.NullableInt` for the [adapter] of an `Int`.
     */
    class Builtin(val adapter: BuiltinAdapter<*, *>) : NullableForm

    /**
     * A sealed value or a nullable value, which takes the null in its own leaves, through the
     * [adapter] of its nullable form. Its optional is its own check.
     */
    class Itself(val adapter: Any) : NullableForm

    /**
     * Any other value, behind its presence.
     */
    data object Presence : NullableForm
}

/**
 * The form of a nullable value of what the [adapter] describes. Whether an adapter describes a
 * nullable value itself takes a sample of its twin, which [describesNullable] may give from a
 * cache.
 */
@Suppress("UNCHECKED_CAST")
internal fun nullableFormOf(
    adapter: Any,
    describesNullable: (Any) -> Boolean = ::describesOptional
): NullableForm {
    val sampled = adapter is ExportAdapter<*, *> || adapter is ImportAdapter<*, *> ||
        adapter is ReferenceImportAdapter<*, *>

    return when {
        adapter is BuiltinAdapter<*, *> -> NullableForm.Builtin(adapter)
        adapter is SealedType<*> -> NullableForm.Itself(nullableSealed(adapter as SealedType<Any>))
        sampled && describesNullable(adapter) -> NullableForm.Itself(adapter)
        else -> NullableForm.Presence
    }
}

// The adapter of a nullable sealed value, its one leaf null when absent.
private fun nullableSealed(type: SealedType<Any>): Any = NullableSealedAdapter(type)
