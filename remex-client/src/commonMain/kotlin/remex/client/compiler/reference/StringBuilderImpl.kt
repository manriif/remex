package remex.client.compiler.reference

import remex.client.compiler.variable.LocalVariable
import remex.client.dsl.reference.StringBuilderReference

/**
 * The text of a BuildString builder, a local each Append replaces.
 */
internal class StringBuilderImpl(val text: LocalVariable<String>) : StringBuilderReference

internal val StringBuilderReference.impl: StringBuilderImpl
    get() = this as? StringBuilderImpl
        ?: error("${this::class.simpleName} is not a builder of the Remex client")
