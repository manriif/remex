package shuttle.client.program

import shuttle.codec.Decoder
import shuttle.codec.Encoder
import shuttle.instruction.DataType
import kotlin.reflect.KMutableProperty1
import kotlin.reflect.KProperty1

/**
 * Base for all [Variable] implementations.
 */
internal sealed class VariableBase<T>(
    val index: Short,
    val dataType: DataType
) : Variable<T> {

    var isAccessed: Boolean = false
}

///////////////////////////////////////////////////////////////////////////
// Local
///////////////////////////////////////////////////////////////////////////

/**
 * Base for all local variable implementations.
 */
internal class LocalVariable<T>(
    index: Short,
    dataType: DataType,
    private val initialValue: T,
    private val encoder: Encoder<T>,
) : Variable<T>,
    VariableBase<T>(index, dataType) {

    var writeCount = 0

    fun Encoder.Scope.encode() {
        with(encoder) {
            encode(initialValue)
        }
    }
}
/*
internal class NumberVariable<T : Number>(
    index: Short,
    dataType: DataType,
    initialValue: T,
    encoder: Encoder<T>,
) : LocalVariable<T>(index, dataType, initialValue, encoder) {

}

internal class StringVariable(
    index: Short,
    dataType: DataType,
    initialValue: String?
) : LocalVariable<String?>(index, dataType, initialValue, NullableStringEncoder)*/

///////////////////////////////////////////////////////////////////////////
// Externals
///////////////////////////////////////////////////////////////////////////

/**
 * Base for all external variables implementations.
 */
internal sealed class ExternalVariable<Exports, T>(
    index: Short,
    dataType: DataType,
) : VariableBase<T>(index, dataType)

internal class ImportVariable<Imports, T>(
    index: Short,
    dataType: DataType,
    private val property: KProperty1<Imports, T>,
    private val encoder: Encoder<T>,
) : ExternalVariable<Imports, T>(index, dataType) {

    fun Encoder.Scope.encode(imports: Imports) {
        with(encoder) {
            encode(property.get(imports))
        }
    }
}

internal class ExportVariable<Exports, T>(
    index: Short,
    dataType: DataType,
    private val property: KMutableProperty1<Exports, T>,
    private val decoder: Decoder<T>,
) : ExternalVariable<Exports, T>(index, dataType) {

    fun Decoder.Scope.decode(exports: Exports) {
        property.set(exports, with(decoder) {
            decode()
        })
    }
}