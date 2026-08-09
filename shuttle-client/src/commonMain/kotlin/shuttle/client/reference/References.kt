package shuttle.client.reference

import shuttle.codec.Decoder
import shuttle.codec.Encoder
import shuttle.instruction.DataType
import kotlin.reflect.KMutableProperty1
import kotlin.reflect.KProperty1

///////////////////////////////////////////////////////////////////////////
// Raw
///////////////////////////////////////////////////////////////////////////

/**
 * Reference to an arbitrary object.
 */
internal class RawReference<Input, T>(private val property: KProperty1<Input, T>) : Reference<T> {

}

///////////////////////////////////////////////////////////////////////////
// Input
///////////////////////////////////////////////////////////////////////////

internal class InputReference<Input, T>(
    val property: KProperty1<Input, T>,
    val encoder: Encoder<T>,
    val dataType: DataType
) : Reference.Input<Input, T>

/**
 * Casts this input reference into its implementation type.
 */
internal val <Input, T> Reference.Input<Input, T>.impl: InputReference<Input, T>
    get() = this as InputReference

///////////////////////////////////////////////////////////////////////////
// Output
///////////////////////////////////////////////////////////////////////////

internal class OutputReference<Output, T>(
    val property: KMutableProperty1<Output, T>,
    val decoder: Decoder<T>,
    val dataType: DataType
) : Reference.Output<Output, T> {

    fun Decoder.Scope.decode(output: Output) {
        property.set(output, with(decoder) {
            decode()
        })
    }
}

/**
 * Casts this output reference into its implementation type.
 */
internal val <Output, T> Reference.Output<Output, T>.impl: OutputReference<Output, T>
    get() = this as OutputReference