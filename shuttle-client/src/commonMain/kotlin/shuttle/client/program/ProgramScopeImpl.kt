package shuttle.client.program

import shuttle.client.program.ProgramScope.ReadableVariable
import shuttle.client.program.ProgramScope.WritableVariable
import shuttle.client.program.compile.Frame
import shuttle.client.program.compile.ProcedureInstructionResolver
import shuttle.client.program.compile.VariableInstructionResolver
import shuttle.client.program.variable.ExportVariable
import shuttle.client.program.variable.ImportVariable
import shuttle.client.program.variable.LocalVariable
import shuttle.client.program.variable.Variable
import shuttle.client.program.variable.VariableRegistry
import shuttle.client.program.variable.impl
import shuttle.closeable.UnsafeCloseableScope
import shuttle.instruction.ProcedureScope
import shuttle.value.DataType
import shuttle.value.Value
import kotlin.reflect.KMutableProperty1
import kotlin.reflect.KProperty1

internal class ProgramScopeImpl<Imports, Exports>(
    private val frame: Frame,
    private val registry: VariableRegistry<Imports, Exports>
) : ProgramScope<Imports, Exports>,
    UnsafeCloseableScope() {

    private fun branched(block: ProgramScopeImpl<Imports, Exports>.() -> Unit) {
        val childFrame = Frame()
        ProgramScopeImpl(childFrame, registry).use(block)
        childFrame.close()
        frame.add(childFrame)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Local variables
    ///////////////////////////////////////////////////////////////////////////

    private fun <T> createLocalVariable(initialValue: Value<T>): WritableVariable<T> = notClosed {
        LocalVariable.Property(frame, registry, initialValue)
    }

    override fun declare(initialValue: Boolean): WritableVariable<Boolean> =
        createLocalVariable(Value.OfBoolean(initialValue))

    override fun declare(initialValue: Byte): WritableVariable<Byte> =
        createLocalVariable(Value.OfByte(initialValue))

    override fun declare(initialValue: Short): WritableVariable<Short> =
        createLocalVariable(Value.OfShort(initialValue))

    override fun declare(initialValue: Int): WritableVariable<Int> =
        createLocalVariable(Value.OfInt(initialValue))

    override fun declare(initialValue: Long): WritableVariable<Long> =
        createLocalVariable(Value.OfLong(initialValue))

    override fun declare(initialValue: Float): WritableVariable<Float> =
        createLocalVariable(Value.OfFloat(initialValue))

    override fun declare(initialValue: Double): WritableVariable<Double> =
        createLocalVariable(Value.OfDouble(initialValue))

    override fun declare(initialValue: ByteArray): WritableVariable<ByteArray> =
        createLocalVariable(Value.OfByteArray(initialValue))

    override fun declare(initialValue: String): WritableVariable<String> =
        createLocalVariable(Value.OfString(initialValue))

    override fun declare(initialValue: String?): WritableVariable<String?> =
        createLocalVariable(Value.OfNullableString(initialValue))

    ///////////////////////////////////////////////////////////////////////////
    // Import variables
    ///////////////////////////////////////////////////////////////////////////

    private fun <T> createImportVariable(
        property: KProperty1<Imports, T>,
        dataType: DataType<T>
    ): ReadableVariable<T> = notClosed {
        ImportVariable.Property(frame, registry, dataType, property)
    }

    override fun declare(property: KProperty1<Imports, Boolean>): ReadableVariable<Boolean> =
        createImportVariable(property, DataType.OfBoolean)

    override fun declare(property: KProperty1<Imports, Byte>): ReadableVariable<Byte> =
        createImportVariable(property, DataType.OfByte)

    override fun declare(property: KProperty1<Imports, Short>): ReadableVariable<Short> =
        createImportVariable(property, DataType.OfShort)

    override fun declare(property: KProperty1<Imports, Int>): ReadableVariable<Int> =
        createImportVariable(property, DataType.OfInt)

    override fun declare(property: KProperty1<Imports, Long>): ReadableVariable<Long> =
        createImportVariable(property, DataType.OfLong)

    override fun declare(property: KProperty1<Imports, Float>): ReadableVariable<Float> =
        createImportVariable(property, DataType.OfFloat)

    override fun declare(property: KProperty1<Imports, Double>): ReadableVariable<Double> =
        createImportVariable(property, DataType.OfDouble)

    override fun declare(property: KProperty1<Imports, ByteArray>): ReadableVariable<ByteArray> =
        createImportVariable(property, DataType.OfByteArray)

    override fun declare(property: KProperty1<Imports, String>): ReadableVariable<String> =
        createImportVariable(property, DataType.OfString)

    override fun declare(property: KProperty1<Imports, String?>): ReadableVariable<String?> =
        createImportVariable(property, DataType.OfNullableString)

    override fun <T> declare(import: KProperty1<Imports, T>): ReadableVariable<T> {
        TODO("Not yet implemented")
    }

    ///////////////////////////////////////////////////////////////////////////
    // Export variables
    ///////////////////////////////////////////////////////////////////////////

    private fun <T> createExportVariable(
        property: KMutableProperty1<Exports, T>,
        dataType: DataType<T>,
    ): WritableVariable<T> = notClosed {
        ExportVariable.Property(frame, registry, dataType, property)
    }

    override fun declare(property: KMutableProperty1<Exports, Boolean>): WritableVariable<Boolean> =
        createExportVariable(property, DataType.OfBoolean)

    override fun declare(property: KMutableProperty1<Exports, Byte>): WritableVariable<Byte> =
        createExportVariable(property, DataType.OfByte)

    override fun declare(property: KMutableProperty1<Exports, Short>): WritableVariable<Short> =
        createExportVariable(property, DataType.OfShort)

    override fun declare(property: KMutableProperty1<Exports, Int>): WritableVariable<Int> =
        createExportVariable(property, DataType.OfInt)

    override fun declare(property: KMutableProperty1<Exports, Long>): WritableVariable<Long> =
        createExportVariable(property, DataType.OfLong)

    override fun declare(property: KMutableProperty1<Exports, Float>): WritableVariable<Float> =
        createExportVariable(property, DataType.OfFloat)

    override fun declare(property: KMutableProperty1<Exports, Double>): WritableVariable<Double> =
        createExportVariable(property, DataType.OfDouble)

    override fun declare(property: KMutableProperty1<Exports, ByteArray>): WritableVariable<ByteArray> =
        createExportVariable(property, DataType.OfByteArray)

    override fun declare(property: KMutableProperty1<Exports, String>): WritableVariable<String> =
        createExportVariable(property, DataType.OfString)

    override fun declare(property: KMutableProperty1<Exports, String?>): WritableVariable<String?> =
        createExportVariable(property, DataType.OfNullableString)

    override fun <T> declare(export: KMutableProperty1<Exports, T>): WritableVariable<T> {
        TODO("Not yet implemented")
    }

    ///////////////////////////////////////////////////////////////////////////
    // Procedure
    ///////////////////////////////////////////////////////////////////////////

    fun callProcedure(
        scope: ProcedureScope,
        identifier: Short,
        inputVariables: Collection<Variable<*>>,
        outputVariables: Collection<Variable<*>>
    ) {
        inputVariables.reversed().forEach { variable ->
            frame.add(VariableInstructionResolver.Load(variable.impl))
        }

        frame.add(ProcedureInstructionResolver.Call(scope, identifier))

        outputVariables.reversed().forEach { variable ->
            frame.add(VariableInstructionResolver.Store(variable.impl))
        }
    }
}