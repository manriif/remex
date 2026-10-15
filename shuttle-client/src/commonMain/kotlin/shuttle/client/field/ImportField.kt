package shuttle.client.field

import shuttle.client.compiler.variable.LocalVariable

internal data class ImportField<Input, T>(
    val variable: LocalVariable<T>,
    private val getter: FieldGetter<Input, T>
) {

    fun toEncoder(): FieldEncoder<Input, T> = FieldEncoder(getter, variable.type)
}