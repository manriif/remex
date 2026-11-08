package shuttle.client.field

import shuttle.client.compiler.variable.LocalVariable
import shuttle.reference.Reference

internal data class ExportField<Root>(
    val getter: FieldGetter<Root, Reference?>,
    val variable: LocalVariable<*>
)
