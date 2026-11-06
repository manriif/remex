package shuttle.client.field

import shuttle.client.compiler.variable.LocalVariable
import shuttle.primitive.Primitive

internal data class ExportField<Root>(
    val getter: FieldGetter<Root, Primitive?>,
    val variable: LocalVariable<*>
)
