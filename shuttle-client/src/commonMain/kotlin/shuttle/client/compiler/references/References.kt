package shuttle.client.compiler.references

import shuttle.client.import.ImportMapper
import kotlin.jvm.JvmInline

internal sealed interface ResolvableReference<Import, T>: Reference.Resolvable<Import, T> {

    fun toMapper(): ImportMapper<Import, T>
}

/**
 * Resolvable with no variables.
 */
internal object UnitResolvable : ResolvableReference<Nothing, Unit> {

    private val Self = ImportMapper<Nothing, Unit> {}

    override fun toMapper(): ImportMapper<Nothing, Unit> = Self
}

@JvmInline
internal value class MapperReference<Imports, T>(
    val mapper: ImportMapper<Imports, T>
) : ResolvableReference<Imports, T> {

    override fun toMapper(): ImportMapper<Imports, T> = mapper
}

@JvmInline
internal value class VariableGroup<Imports, T>(
    val variables: List<UninitializedVariable<Imports, *>>
) : ResolvableReference<Imports, T>,
    Reference.Exportable<Imports, T> {

    override fun toMapper(): ImportMapper<Imports, T> = { imports ->

    }
}