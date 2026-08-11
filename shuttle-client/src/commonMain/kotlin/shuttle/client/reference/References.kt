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

internal class ImportReference<Imports, T>(
    val property: KProperty1<Imports, T>,
    val encoder: Encoder<T>,
    dataType: DataType
) : Reference.Import<Imports, T>,
    VariableReference<T>(dataType)

/**
 * Casts this input reference into its implementation type.
 */
internal val <Imports, T> Reference.Import<Imports, T>.impl: ImportReference<Imports, T>
    get() = this as ImportReference

internal class FunctionImportReference<Imports, T>(val property: KProperty1<Imports, T>) :
    Reference.FunctionImport<Imports, T>

/**
 * Casts this function input reference into its implementation type.
 */
internal val <Imports, T> Reference.FunctionImport<Imports, T>.impl: FunctionImportReference<Imports, T>
    get() = this as FunctionImportReference

///////////////////////////////////////////////////////////////////////////
// Output
///////////////////////////////////////////////////////////////////////////

internal class ExportReference<Exports, T>(
    val property: KMutableProperty1<Exports, T>,
    val decoder: Decoder<T>,
    dataType: DataType
) : Reference.Export<Exports, T>,
    VariableReference<T>(dataType)

/**
 * Casts this output reference into its implementation type.
 */
internal val <Exports, T> Reference.Export<Exports, T>.impl: ExportReference<Exports, T>
    get() = this as ExportReference

internal class FunctionExportReference<Exports, T>(val property: KMutableProperty1<Exports, T>) :
    Reference.FunctionExport<Exports, T>

/**
 * Casts this function output reference into its implementation type.
 */
internal val <Exports, T> Reference.FunctionExport<Exports, T>.impl: FunctionExportReference<Exports, T>
    get() = this as FunctionExportReference