package shuttle.client.compiler.variables

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.NamedSymbol
import shuttle.client.compiler.instructions.InstructionResolver
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.export.ExportMarker
import shuttle.client.import.Importer
import shuttle.instruction.ConstantLoad
import shuttle.instruction.ExportStore
import shuttle.instruction.ImportLoad
import shuttle.instruction.InitializedLoad
import shuttle.instruction.InitializedStore
import shuttle.instruction.Instruction
import shuttle.instruction.UninitializedLoad
import shuttle.instruction.UninitializedStore
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.reflect.KProperty

/**
 * Base for all [VariableBase] implementations.
 */
internal sealed interface VariableBase<T> : Variable<T> {

    val name: String

    val type: ValueType<T>

}

internal sealed interface LoadableVariable<T> :
    VariableBase<T>,
    Variable.Loadable<T> {

    fun loadInstruction(index: Short): Instruction
}

internal sealed interface StorableVariable<T> :
    VariableBase<T>,
    Variable.Storable<T> {

    fun storeInstruction(index: Short): Instruction
}

///////////////////////////////////////////////////////////////////////////
// Property
///////////////////////////////////////////////////////////////////////////

/**
 * Base for all [ReadOnlyVariableProperty] implementations.
 */
internal abstract class VariableProperty<T, V : VariableBase<T>>(
    private val compilation: Compilation,
    holder: NamedSymbol.Holder<V>
) {

    protected val instance = NamedSymbol(holder)

    protected fun addInstruction(resolver: InstructionResolver) {
        compilation.currentBlock.addInstruction(resolver)
    }
}

///////////////////////////////////////////////////////////////////////////
// Locals
///////////////////////////////////////////////////////////////////////////

internal class ConstantVariable<T>(
    override val name: String,
    val value: Value<T>,
) : LoadableVariable<T> {

    override val type: ValueType<T>
        get() = value.type

    override fun loadInstruction(index: Short): Instruction = ConstantLoad(index)

    class Property<T>(
        compilation: Compilation,
        value: Value<T>,
    ) : VariableProperty<T, ConstantVariable<T>>(compilation, { name ->
        compilation.createConstantVariable(name, value)
    }), ReadOnlyVariableProperty<T> {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): Variable.Loadable<T> = instance.getOrCreate(property)
    }
}

internal class InitializedVariable<T>(
    override val name: String,
    val initialValue: Value<T>,
) : LoadableVariable<T>,
    StorableVariable<T> {

    override val type: ValueType<T>
        get() = initialValue.type

    override fun loadInstruction(index: Short): Instruction = InitializedLoad(index)

    override fun storeInstruction(index: Short): Instruction = InitializedStore(index)

    class Property<T>(
        compilation: Compilation,
        initialValue: Value<T>,
    ) : VariableProperty<T, InitializedVariable<T>>(compilation, { name ->
        compilation.createInitializedVariable(name, initialValue)
    }), ReadWriteVariableProperty<T> {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): Variable.Storable<T> = instance.getOrCreate(property)

        override fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: Variable.Resolved<T>
        ) {
            val loadable = when (value) {
                is LoadableVariable -> value
            }

            val local = instance.getOrCreate(property)

            addInstruction(VariableInstructionResolver.Load(loadable))
            addInstruction(VariableInstructionResolver.Store(local))
        }
    }
}

internal class UninitializedVariable<T>(
    override val name: String,
    override val type: ValueType<T>,
    override val marker: ExportMarker
) : VariableBase.Exported<T>,
    VariableBase.Loadable<T>,
    VariableBase.StorableVariable<T> {

    override fun loadInstruction(index: Short): Instruction = UninitializedLoad(index)

    override fun storeInstruction(index: Short): Instruction = UninitializedStore(index)
}

///////////////////////////////////////////////////////////////////////////
// Externals
///////////////////////////////////////////////////////////////////////////

internal class ImportedVariable<T>(
    override val name: String,
    override val type: ValueType<T>
) : LoadableVariable<T> {

    override fun loadInstruction(index: Short): Instruction = ImportLoad(index)
}

internal class ExportedVariable<T>(
    override val name: String,
    override val type: ValueType<T>,
    val marker: ExportMarker
) : StorableVariable<T> {

    override fun storeInstruction(index: Short): Instruction = ExportStore(index)
}

///////////////////////////////////////////////////////////////////////////
// Resolvable
///////////////////////////////////////////////////////////////////////////

internal class InvocationVariable<Input>():
    Variable.Resolvable<Input>,
        Importer.Scope<Input>

///////////////////////////////////////////////////////////////////////////
// Unit
///////////////////////////////////////////////////////////////////////////

internal val UnitVariable: Variable.Resolvable<Unit> = InvocationVariable()