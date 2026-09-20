package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.character.CharacterImpl
import shuttle.client.compiler.character.CharacterInternal
import shuttle.client.compiler.evaluation.BooleanInternal
import shuttle.client.compiler.evaluation.BooleanInternalImpl
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.number.Float32Internal
import shuttle.client.compiler.number.Float32InternalImpl
import shuttle.client.compiler.number.Float64Internal
import shuttle.client.compiler.number.Float64InternalImpl
import shuttle.client.compiler.number.Int16Internal
import shuttle.client.compiler.number.Int16InternalImpl
import shuttle.client.compiler.number.Int32Internal
import shuttle.client.compiler.number.Int32InternalImpl
import shuttle.client.compiler.number.Int64Internal
import shuttle.client.compiler.number.Int64InternalImpl
import shuttle.client.compiler.number.Int8
import shuttle.client.compiler.number.Int8Internal
import shuttle.client.compiler.number.Int8InternalImpl
import shuttle.client.exports.Export
import shuttle.client.exports.Exporter
import shuttle.client.imports.Importer
import shuttle.client.imports.PrimitiveImporter

internal sealed interface PrimitiveReference<T, S> :
    ArgumentReference<T>,
    EvaluatedReference<T>,
    Reference.Primitive<T, S> {

    val variable: ReadableVariable<T>

    companion object {

        val <T, S> Reference.Primitive<T, S>.impl: PrimitiveReference<T, S>
            get() = when (this) {
                is PrimitiveReference -> this
            }
    }
}

internal class PrimitiveReferenceImpl<T, S>(override val variable: ReadableVariable<T>) :
    PrimitiveReference<T, S> {

    override fun createImporter(): Importer<T> = PrimitiveImporter(variable)

    override fun createExport(
        exporter: Exporter,
        block: Block
    ): Export<T> = exporter.export(variable.name, variable.type, block, variable)

    override fun Equals(): Evaluation {
        TODO("Not yet implemented")
    }
}

///////////////////////////////////////////////////////////////////////////
// Boolean
///////////////////////////////////////////////////////////////////////////

internal class BooleanPrimitive internal constructor(variable: ReadableVariable<Boolean>) :
    BooleanReference(),
    PrimitiveReference<Boolean, Evaluation> by PrimitiveReferenceImpl(variable),
    BooleanInternal by BooleanInternalImpl(variable)

internal class BytePrimitive internal constructor(variable: ReadableVariable<Byte>) :
    ByteReference(),
    PrimitiveReference<Byte, Int8> by PrimitiveReferenceImpl(variable),
    Int8Internal by Int8InternalImpl(variable)

internal class ShortPrimitive internal constructor(variable: ReadableVariable<Short>) :
    ShortReference(),
    PrimitiveReference<Short> by PrimitiveReferenceImpl(variable),
    Int16Internal by Int16InternalImpl(variable)

internal class IntPrimitive internal constructor(variable: ReadableVariable<Int>) :
    IntReference(),
    PrimitiveReference<Int> by PrimitiveReferenceImpl(variable),
    Int32Internal by Int32InternalImpl(variable)

internal class LongPrimitive internal constructor(variable: ReadableVariable<Long>) :
    LongReference(),
    PrimitiveReference<Long> by PrimitiveReferenceImpl(variable),
    Int64Internal by Int64InternalImpl(variable)

internal class FloatPrimitive internal constructor(variable: ReadableVariable<Float>) :
    FloatReference(),
    PrimitiveReference<Float> by PrimitiveReferenceImpl(variable),
    Float32Internal by Float32InternalImpl(variable)

internal class DoublePrimitive internal constructor(variable: ReadableVariable<Double>) :
    DoubleReference(),
    PrimitiveReference<Double> by PrimitiveReferenceImpl(variable),
    Float64Internal by Float64InternalImpl(variable)

internal class CharPrimitive internal constructor(variable: ReadableVariable<Char>) :
    CharReference(),
    PrimitiveReference<Char> by PrimitiveReferenceImpl(variable),
    CharacterInternal by CharacterImpl(variable)

internal class StringPrimitive internal constructor(variable: ReadableVariable<String>) :
    StringReference(),
    PrimitiveReference<String> by PrimitiveReferenceImpl(variable)

internal class NullableStringPrimitive internal constructor(variable: ReadableVariable<String?>) :
    NullableStringReference(),
    PrimitiveReference<String?> by PrimitiveReferenceImpl(variable)

internal class ByteArrayPrimitive internal constructor(variable: ReadableVariable<ByteArray>) :
    ByteArrayReference(),
    PrimitiveReference<ByteArray> by PrimitiveReferenceImpl(variable)