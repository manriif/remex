package shuttle.client.compiler.references

import shuttle.client.external.ImportResolver
import shuttle.value.Value

internal interface VariableContainer<Imports> {

    fun <T> create(
        name: String,
        initialValue: Value<T>
    ): InitializedVariable<Imports, T>

    fun <T> create(
        name: String,
        resolver: ImportResolver<Imports, T>
    ): ImportedVariable<Imports, T>

    fun <T> create(
        name: String,
        ref: Reference.Exportable<Imports, T>
    ): Variable.Storable<Imports, T>
}