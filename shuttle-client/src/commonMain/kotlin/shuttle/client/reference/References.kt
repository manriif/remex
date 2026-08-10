package shuttle.client.reference

import shuttle.codec.Decoder
import shuttle.codec.Encoder
import shuttle.instruction.DataType
import kotlin.reflect.KMutableProperty1
import kotlin.reflect.KProperty1

/**
 * Base for reference that can be mapped to a variable
 */
internal abstract class VariableReference<T>(val dataType: DataType) : Reference<T>

///////////////////////////////////////////////////////////////////////////
// Input
///////////////////////////////////////////////////////////////////////////

internal class ImportReference<Input, T>(
    val property: KProperty1<Input, T>,
    val encoder: Encoder<T>,
    dataType: DataType
) : Reference.Import<Input, T>,
    VariableReference<T>(dataType)

/**
 * Casts this input reference into its implementation type.
 */
internal val <Input, T> Reference.Import<Input, T>.impl: ImportReference<Input, T>
    get() = this as ImportReference

internal class FunctionImportReference<Input, T>(val property: KProperty1<Input, T>) :
    Reference.FunctionImport<Input, T>

/**
 * Casts this function input reference into its implementation type.
 */
internal val <Input, T> Reference.FunctionImport<Input, T>.impl: FunctionImportReference<Input, T>
    get() = this as FunctionImportReference

///////////////////////////////////////////////////////////////////////////
// Output
///////////////////////////////////////////////////////////////////////////

internal class ExportReference<Output, T>(
    val property: KMutableProperty1<Output, T>,
    val decoder: Decoder<T>,
    dataType: DataType
) : Reference.Export<Output, T>,
    VariableReference<T>(dataType)

/**
 * Casts this output reference into its implementation type.
 */
internal val <Output, T> Reference.Export<Output, T>.impl: ExportReference<Output, T>
    get() = this as ExportReference

internal class FunctionExportReference<Output, T>(val property: KMutableProperty1<Output, T>) :
    Reference.FunctionExport<Output, T>

/**
 * Casts this function output reference into its implementation type.
 */
internal val <Output, T> Reference.FunctionExport<Output, T>.impl: FunctionExportReference<Output, T>
    get() = this as FunctionExportReference