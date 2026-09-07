package shuttle.client.imports

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.references.ReadableVariable
import shuttle.descriptor.TypedProperty
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal sealed interface ImportBase<T> : Import<T> {

    fun getOrCreateVariable(
        compilation: Compilation,
        name: String
    ): ReadableVariable<T>
}

internal class PullImport<Parent, Input, T>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val property: TypedProperty<Input, T>
) : ImportBase<T> {

    override fun getOrCreateVariable(
        compilation: Compilation,
        name: String
    ): ReadableVariable<T> = pullMap.createVariable(
        compilation = compilation,
        name = name,
        type = property.type,
        resolver = resolver[property.property]
    )
}

internal class VariableImport<T>(private val variable: ReadableVariable<T>) : ImportBase<T> {

    override fun getOrCreateVariable(
        compilation: Compilation,
        name: String
    ): ReadableVariable<T> = variable

    companion object {

        fun <T> from(
            type: ValueType<*>,
            variable: ReadableVariable<out Any?>
        ): VariableImport<T> {
            check(type == variable.type) {
                "Import type differs from variable type ($type vs ${variable.type})"
            }

            @Suppress("UNCHECKED_CAST")
            return VariableImport(variable as ReadableVariable<T>)
        }
    }
}