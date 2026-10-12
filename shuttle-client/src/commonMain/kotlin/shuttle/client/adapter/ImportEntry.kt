package shuttle.client.adapter

import shuttle.client.compiler.variable.UninitializedVariable
import kotlin.reflect.KProperty1

internal data class ImportEntry<Input, T>(
    val property: KProperty1<Input, T>,
    val variable: UninitializedVariable<T>
)