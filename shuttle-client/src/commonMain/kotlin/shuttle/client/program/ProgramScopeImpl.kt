package shuttle.client.program

import shuttle.Value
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
import shuttle.codec.BooleanDecoder
import shuttle.codec.BooleanEncoder
import shuttle.codec.ByteArrayDecoder
import shuttle.codec.ByteArrayEncoder
import shuttle.codec.ByteDecoder
import shuttle.codec.ByteEncoder
import shuttle.codec.Decoder
import shuttle.codec.DoubleDecoder
import shuttle.codec.DoubleEncoder
import shuttle.codec.Encoder
import shuttle.codec.FloatDecoder
import shuttle.codec.FloatEncoder
import shuttle.codec.IntDecoder
import shuttle.codec.IntEncoder
import shuttle.codec.LongDecoder
import shuttle.codec.LongEncoder
import shuttle.codec.NullableStringDecoder
import shuttle.codec.NullableStringEncoder
import shuttle.codec.ShortDecoder
import shuttle.codec.ShortEncoder
import shuttle.codec.StringDecoder
import shuttle.codec.StringEncoder
import shuttle.instruction.DataType
import shuttle.instruction.ProcedureScope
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
        dataType: DataType,
        property: KProperty1<Imports, T>,
        encoder: Encoder<T>
    ): ReadableVariable<T> = notClosed {
        ImportVariable.Property(frame, registry, dataType, property, encoder)
    }

    override fun declare(property: KProperty1<Imports, Boolean>): ReadableVariable<Boolean> =
        createImportVariable(DataType.Boolean, property, BooleanEncoder)

    override fun declare(property: KProperty1<Imports, Byte>): ReadableVariable<Byte> =
        createImportVariable(DataType.Byte, property, ByteEncoder)

    override fun declare(property: KProperty1<Imports, Short>): ReadableVariable<Short> =
        createImportVariable(DataType.Short, property, ShortEncoder)

    override fun declare(property: KProperty1<Imports, Int>): ReadableVariable<Int> =
        createImportVariable(DataType.Int, property, IntEncoder)

    override fun declare(property: KProperty1<Imports, Long>): ReadableVariable<Long> =
        createImportVariable(DataType.Long, property, LongEncoder)

    override fun declare(property: KProperty1<Imports, Float>): ReadableVariable<Float> =
        createImportVariable(DataType.Float, property, FloatEncoder)

    override fun declare(property: KProperty1<Imports, Double>): ReadableVariable<Double> =
        createImportVariable(DataType.Double, property, DoubleEncoder)

    override fun declare(property: KProperty1<Imports, ByteArray>): ReadableVariable<ByteArray> =
        createImportVariable(DataType.ByteArray, property, ByteArrayEncoder)

    override fun declare(property: KProperty1<Imports, String>): ReadableVariable<String> =
        createImportVariable(DataType.String, property, StringEncoder)

    override fun declare(property: KProperty1<Imports, String?>): ReadableVariable<String?> =
        createImportVariable(DataType.NullableString, property, NullableStringEncoder)

    override fun <T> declare(import: KProperty1<Imports, T>): ReadableVariable<T> {
        TODO("Not yet implemented")
    }

    ///////////////////////////////////////////////////////////////////////////
    // Export variables
    ///////////////////////////////////////////////////////////////////////////

    private fun <T> createExportVariable(
        dataType: DataType,
        property: KMutableProperty1<Exports, T>,
        decoder: Decoder<T>
    ): WritableVariable<T> = notClosed {
        ExportVariable.Property(frame, registry, dataType, property, decoder)
    }

    override fun declare(property: KMutableProperty1<Exports, Boolean>): WritableVariable<Boolean> =
        createExportVariable(DataType.Boolean, property, BooleanDecoder)

    override fun declare(property: KMutableProperty1<Exports, Byte>): WritableVariable<Byte> =
        createExportVariable(DataType.Byte, property, ByteDecoder)

    override fun declare(property: KMutableProperty1<Exports, Short>): WritableVariable<Short> =
        createExportVariable(DataType.Short, property, ShortDecoder)

    override fun declare(property: KMutableProperty1<Exports, Int>): WritableVariable<Int> =
        createExportVariable(DataType.Int, property, IntDecoder)

    override fun declare(property: KMutableProperty1<Exports, Long>): WritableVariable<Long> =
        createExportVariable(DataType.Long, property, LongDecoder)

    override fun declare(property: KMutableProperty1<Exports, Float>): WritableVariable<Float> =
        createExportVariable(DataType.Float, property, FloatDecoder)

    override fun declare(property: KMutableProperty1<Exports, Double>): WritableVariable<Double> =
        createExportVariable(DataType.Double, property, DoubleDecoder)

    override fun declare(property: KMutableProperty1<Exports, ByteArray>): WritableVariable<ByteArray> =
        createExportVariable(DataType.ByteArray, property, ByteArrayDecoder)

    override fun declare(property: KMutableProperty1<Exports, String>): WritableVariable<String> =
        createExportVariable(DataType.String, property, StringDecoder)

    override fun declare(property: KMutableProperty1<Exports, String?>): WritableVariable<String?> =
        createExportVariable(DataType.NullableString, property, NullableStringDecoder)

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