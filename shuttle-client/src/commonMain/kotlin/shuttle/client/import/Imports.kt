package shuttle.client.import

import shuttle.client.compiler.references.ReadableVariable
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal sealed interface ImportBase<Input, T> : Import<T>

///////////////////////////////////////////////////////////////////////////
// Resolvable
///////////////////////////////////////////////////////////////////////////

internal sealed interface ResolvableImport<Input, T> :
    ImportBase<Input, T>,
    Import.Resolvable<T> {


}

internal class ProducingResolvableImport<Input, T>(
    private val property: KProperty1<Input, T>
) : ResolvableImport<Input, T>

internal class ConsumingResolvableImport<Input, T>(
    private val property: KProperty1<Input, T>
) : ResolvableImport<Input, T>

///////////////////////////////////////////////////////////////////////////
// Resolved
///////////////////////////////////////////////////////////////////////////

internal sealed interface ResolvedImport<Input, T> :
    ImportBase<Input, T>,
    Import.Resolved<T> {

    fun getOrCreateVariable(name: String): ReadableVariable<T>
}

internal class ProducingImport<Input, T>(
    private val pullMap: PullMap<Input>,
    private val property: KProperty1<Input, T>,
    private val type: ValueType<T>
) : ResolvedImport<Input, T> {

    override fun getOrCreateVariable(name: String): ReadableVariable<T> =
        pullMap.createVariable(name, type, property)
}

internal class ConsumingImport<Input, T>(
    private val pullMap: PullMap<Input>,
    private val property: KProperty1<Input, T>,
    private val type: ValueType<T>
) : ResolvedImport<Input, T> {

    override fun getOrCreateVariable(name: String): ReadableVariable<T> {
        TODO("Not yet implemented")
    }
}