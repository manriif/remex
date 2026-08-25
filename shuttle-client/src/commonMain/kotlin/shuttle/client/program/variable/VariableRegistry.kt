@file:OptIn(ExperimentalTypeInference::class)

package shuttle.client.program.variable

import shuttle.closeable.UnsafeCloseableScope
import shuttle.getAndIncrementChecking
import kotlin.experimental.ExperimentalTypeInference
import kotlin.jvm.JvmInline
import kotlin.reflect.KMutableProperty0

internal class VariableRegistry<Imports, Exports>(
    private val localVariables: MutableList<LocalVariable<*>>,
    private val importVariables: MutableList<ImportVariable<Imports, *>>,
    private val exportVariables: MutableList<ExportVariable<Exports, *>>,
) : UnsafeCloseableScope() {

    private var localVariableCount: Short = 0
    private var externalVariableCount: Short = 0

    private fun <V : VariableImpl<*>> addVariable(
        counter: KMutableProperty0<Short>,
        block: () -> V,
        lazyMessage: () -> String,
        add: (V) -> Boolean
    ): Registration<V> {
        val _ = getAndIncrementChecking(counter, lazyMessage)
        val variable = block()
        val _ = add(variable)
        return Registration(variable)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Local
    ///////////////////////////////////////////////////////////////////////////

    @OverloadResolutionByLambdaReturnType
    fun <V : LocalVariable<*>> add(block: () -> V): Registration<V> = addVariable(
        counter = ::localVariableCount,
        block = block,
        lazyMessage = { "Reached the maximum number of local variables" },
        add = localVariables::add
    )

    ///////////////////////////////////////////////////////////////////////////
    // External
    ///////////////////////////////////////////////////////////////////////////

    private fun <V : ExternalVariable<*>> addExternalVariable(
        block: () -> V,
        add: (V) -> Boolean
    ): Registration<V> = addVariable(
        counter = ::externalVariableCount,
        block = block,
        lazyMessage = { "Reached the maximum number of external variables" },
        add = add
    )

    @OverloadResolutionByLambdaReturnType
    @IgnorableReturnValue
    fun <V : ImportVariable<Imports, *>> add(block: () -> V): Registration<V> =
        addExternalVariable(block, importVariables::add)

    @OverloadResolutionByLambdaReturnType
    @IgnorableReturnValue
    fun <V : ExportVariable<Exports, *>> add(block: () -> V): Registration<V> =
        addExternalVariable(block, exportVariables::add)

    ///////////////////////////////////////////////////////////////////////////
    // Registration
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Wrapper for a registered variable.
     */
    @JvmInline
    value class Registration<V: VariableImpl<*>> (val variable: V)
}