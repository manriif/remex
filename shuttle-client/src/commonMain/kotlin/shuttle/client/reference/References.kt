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

internal class InputReference<Input, T>(
    val property: KProperty1<Input, T>,
    val encoder: Encoder<T>,
    dataType: DataType
) : Reference.Input<Input, T>,
    VariableReference<T>(dataType)

/**
 * Casts this input reference into its implementation type.
 */
internal val <Input, T> Reference.Input<Input, T>.impl: InputReference<Input, T>
    get() = this as InputReference

internal class FunctionInputReference<Input, T>(val property: KProperty1<Input, T>) :
    Reference.FunctionInput<Input, T>

/**
 * Casts this function input reference into its implementation type.
 */
internal val <Input, T> Reference.FunctionInput<Input, T>.impl: FunctionInputReference<Input, T>
    get() = this as FunctionInputReference

///////////////////////////////////////////////////////////////////////////
// Output
///////////////////////////////////////////////////////////////////////////

internal class OutputReference<Output, T>(
    val property: KMutableProperty1<Output, T>,
    val decoder: Decoder<T>,
    dataType: DataType
) : Reference.Output<Output, T>,
    VariableReference<T>(dataType)

/**
 * Casts this output reference into its implementation type.
 */
internal val <Output, T> Reference.Output<Output, T>.impl: OutputReference<Output, T>
    get() = this as OutputReference

internal class FunctionOutputReference<Output, T>(val property: KMutableProperty1<Output, T>) :
    Reference.FunctionOutput<Output, T>

/**
 * Casts this function output reference into its implementation type.
 */
internal val <Output, T> Reference.FunctionOutput<Output, T>.impl: FunctionOutputReference<Output, T>
    get() = this as FunctionOutputReference