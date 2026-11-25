package remex.client.field

import remex.client.compiler.variable.LocalVariable

internal data class ImportField<Input>(
    val variable: LocalVariable<*>,
    val encoder: FieldEncoder<Input>
)
