package shuttle.client.field

import shuttle.client.compiler.variable.LocalVariable

internal data class ImportField<Input>(
    val variable: LocalVariable<*>,
    val encoder: FieldEncoder<Input>
)
