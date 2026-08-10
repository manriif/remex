package shuttle.client.reference

import shuttle.codec.Decoder
import shuttle.codec.Encoder
import shuttle.instruction.VariablePath

/**
 * Base for all [Variable] implementations.
 */
internal sealed class VariableBase<T>(
    val identifier: Short,
    val path: VariablePath
) : Variable<T> {

    var isAccessed: Boolean = false
}

///////////////////////////////////////////////////////////////////////////
// Pullable
///////////////////////////////////////////////////////////////////////////

/**
 * Base for all [Variable] implementations that the remote may pull.
 */
internal abstract class PullableVariable<Input, T>(
    identifier: Short,
    path: VariablePath
) : VariableBase<T>(
    identifier = identifier,
    path = path
) {

    abstract fun Encoder.Scope.encode(input: Input)
}

internal class ImportVariable<Input, T>(
    private val reference: ImportReference<Input, T>,
    identifier: Short,
    path: VariablePath
) : Variable.Import<T>,
    PullableVariable<Input, T>(identifier, path) {

    override fun Encoder.Scope.encode(input: Input) {
        with(reference.encoder) {
            encode(reference.property.get(input))
        }
    }
}

internal class FunctionInputVariable<Input, T>(
    identifier: Short,
    path: VariablePath
) : Variable.FunctionInput<T>,
    PullableVariable<Input, T>(identifier, path)

///////////////////////////////////////////////////////////////////////////
// Pushable
///////////////////////////////////////////////////////////////////////////

/**
 * Base for all [Variable] implementations that the remote may push.
 */
internal abstract class PushableVariable<Output, T>(
    identifier: Short,
    path: VariablePath
) : VariableBase<T>(identifier, path) {

    abstract fun Decoder.Scope.decode(output: Output)
}

internal class ExportVariable<Output, T>(
    private val reference: ExportReference<Output, T>,
    identifier: Short,
    path: VariablePath
) : Variable.Export<T>,
    PushableVariable<Output, T>(identifier, path) {

    override fun Decoder.Scope.decode(output: Output) {
        reference.property.set(output, with(reference.decoder) {
            decode()
        })
    }
}

internal class FunctionOutputVariable<Output, T>(
    identifier: Short,
    path: VariablePath
) : Variable.FunctionOutput<T>,
    PullableVariable<Output, T>(identifier, path)