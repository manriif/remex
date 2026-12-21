package remex.client.field

import remex.client.compiler.variable.LocalVariable

internal data class ImportField(
    val variable: LocalVariable<*>,
    val layout: FieldLayout
)
