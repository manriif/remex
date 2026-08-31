package shuttle.client.program

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.references.ExportedVariable
import shuttle.client.compiler.references.ImportedVariable
import shuttle.client.compiler.references.InitializedVariable
import shuttle.client.compiler.references.MapperReference
import shuttle.client.compiler.references.Reference.Exportable
import shuttle.client.compiler.references.Reference.Resolvable
import shuttle.client.compiler.references.UninitializedVariable
import shuttle.client.compiler.references.UnitResolvable
import shuttle.client.compiler.references.Variable
import shuttle.client.compiler.references.VariableGroup
import shuttle.client.export.Export
import shuttle.client.export.ExportImpl
import shuttle.client.import.ImportMapper
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.InvocableImpl.Companion.impl
import shuttle.client.program.ProgramBuilder.ImportedProp
import shuttle.client.program.ProgramBuilder.LocalProp
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ProgramBuilderImpl<Functions, Imports>(
    override val functions: Functions,
    private val compilation: Compilation<Imports>,
    private val reference: ImportMapper<Imports, Imports>
) : ProgramBuilder<Functions, Imports>,
    UnsafeCloseableScope() {

    ///////////////////////////////////////////////////////////////////////////
    // Local references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T> createLocalProperty(initialValue: Value<T>): LocalProp<Imports, T> = notClosed {
        InitializedVariable.Property(compilation, initialValue)
    }

    override fun declare(initialValue: Boolean): LocalProp<Imports, Boolean> =
        createLocalProperty(Value.OfBoolean(initialValue))

    override fun declare(initialValue: Byte): LocalProp<Imports, Byte> =
        createLocalProperty(Value.OfByte(initialValue))

    override fun declare(initialValue: Short): LocalProp<Imports, Short> =
        createLocalProperty(Value.OfShort(initialValue))

    override fun declare(initialValue: Int): LocalProp<Imports, Int> =
        createLocalProperty(Value.OfInt(initialValue))

    override fun declare(initialValue: Long): LocalProp<Imports, Long> =
        createLocalProperty(Value.OfLong(initialValue))

    override fun declare(initialValue: Float): LocalProp<Imports, Float> =
        createLocalProperty(Value.OfFloat(initialValue))

    override fun declare(initialValue: Double): LocalProp<Imports, Double> =
        createLocalProperty(Value.OfDouble(initialValue))

    override fun declare(initialValue: ByteArray): LocalProp<Imports, ByteArray> =
        createLocalProperty(Value.OfByteArray(initialValue))

    override fun declare(initialValue: String): LocalProp<Imports, String> =
        createLocalProperty(Value.OfString(initialValue))

    override fun declare(initialValue: String?): LocalProp<Imports, String?> =
        createLocalProperty(Value.OfNullableString(initialValue))

    ///////////////////////////////////////////////////////////////////////////
    // Import references
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> declare(property: KProperty1<Imports, T>): Resolvable<Imports, T> = notClosed {
        MapperReference(reference[property])
    }

    private fun <T> createImportedProperty(
        property: KProperty1<Imports, T>,
        type: ValueType<T>
    ): ImportedProp<Imports, T> = notClosed {
        ImportedVariable.Property(compilation, type, reference[property])
    }

    override fun declare(property: KProperty1<Imports, Boolean>): ImportedProp<Imports, Boolean> =
        createImportedProperty(property, ValueType.OfBoolean)

    override fun declare(property: KProperty1<Imports, Byte>): ImportedProp<Imports, Byte> =
        createImportedProperty(property, ValueType.OfByte)

    override fun declare(property: KProperty1<Imports, Short>): ImportedProp<Imports, Short> =
        createImportedProperty(property, ValueType.OfShort)

    override fun declare(property: KProperty1<Imports, Int>): ImportedProp<Imports, Int> =
        createImportedProperty(property, ValueType.OfInt)

    override fun declare(property: KProperty1<Imports, Long>): ImportedProp<Imports, Long> =
        createImportedProperty(property, ValueType.OfLong)

    override fun declare(property: KProperty1<Imports, Float>): ImportedProp<Imports, Float> =
        createImportedProperty(property, ValueType.OfFloat)

    override fun declare(property: KProperty1<Imports, Double>): ImportedProp<Imports, Double> =
        createImportedProperty(property, ValueType.OfDouble)

    override fun declare(property: KProperty1<Imports, ByteArray>): ImportedProp<Imports, ByteArray> =
        createImportedProperty(property, ValueType.OfByteArray)

    override fun declare(property: KProperty1<Imports, String>): ImportedProp<Imports, String> =
        createImportedProperty(property, ValueType.OfString)

    override fun declare(property: KProperty1<Imports, String?>): ImportedProp<Imports, String?> =
        createImportedProperty(property, ValueType.OfNullableString)

    ///////////////////////////////////////////////////////////////////////////
    // Exports
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> Exportable<Imports, T>.export(): Export<T> {
        val type = when (this) {
            is Variable.Exportable -> type
            is VariableGroup -> TODO()
        }

        val variable = compilation.createExportedVariable(name, type)

        if (variable is ExportedVariable) {
            compilation.currentBlock.addInstruction(
                VariableInstructionResolver.Push(variable)
            )
        }

        return ExportImpl(variable.marker)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    private fun <ChildImports, ChildExports, ChildOutputs> invoke(
        invocable: InvocableImpl<ChildImports, ChildExports, ChildOutputs>,
        reference: Resolvable<out Imports, ChildImports>
    ): Exportable<Imports, ChildOutputs> = notClosed {
        val exports = mutableListOf<UninitializedVariable<Imports, *>>()

        val export = compilation.child(
            name = invocable.name,
            exports = exports
        ) {
            invocable.contribute(this, reference)
        }

        // TODO markers, group exports
        VariableGroup(exports.toList())
    }

    override fun <I, E> Invocable<I, E>.invoke(reference: Resolvable<Imports, I>): Exportable<Imports, E> =
        invoke(impl, reference)

    override fun <E> Invocable<Unit, E>.invoke(): Exportable<Imports, E> =
        invoke(
            impl,
            UnitResolvable
        )

    override fun <I> Invocable<I, Unit>.invoke(reference: Resolvable<Imports, I>) {
        val _ = invoke(impl, reference)
    }

    override fun Invocable<Unit, Unit>.invoke() {
        val _ = invoke(impl, UnitResolvable)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////

    override fun exit(): Nothing {
        TODO("Not yet implemented")
    }
}