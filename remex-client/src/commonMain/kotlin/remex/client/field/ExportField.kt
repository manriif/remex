package remex.client.field

import remex.client.compiler.variable.LocalVariable
import remex.reference.Reference

internal data class ExportField<Root>(
    val getter: FieldGetter<Root, Reference?>,
    val variable: LocalVariable<*>
)
