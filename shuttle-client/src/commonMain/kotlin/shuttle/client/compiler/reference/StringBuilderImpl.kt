package shuttle.client.compiler.reference

import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.dsl.reference.StringBuilderReference

// The text of a BuildString builder, a local each Append replaces.
internal class StringBuilderImpl(val text: LocalVariable<String>) : StringBuilderReference

internal val StringBuilderReference.impl: StringBuilderImpl
    get() = this as? StringBuilderImpl
        ?: error("${this::class.simpleName} is not a builder of the Shuttle client")
